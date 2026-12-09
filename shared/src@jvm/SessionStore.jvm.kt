package org.bayoumebytes.ledgerflow.core.network

import com.github.javakeyring.BackendNotSupportedException
import com.github.javakeyring.Keyring
import com.github.javakeyring.KeyringStorageType
import com.github.javakeyring.PasswordAccessException
import com.russhwolf.settings.ExperimentalSettingsImplementation
import com.russhwolf.settings.PreferencesSettings
import de.swiesend.secretservice.simple.SimpleCollection
import java.security.MessageDigest
import java.util.Locale
import java.util.prefs.Preferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val sessionService = "org.bayoumebytes.ledgerflow.session"

private val legacySessionPreferences by lazy {
    Preferences.userRoot().node("org/bayoumebytes/ledgerflow/session")
}

@OptIn(ExperimentalSettingsImplementation::class)
private val legacySessionSettings by lazy { PreferencesSettings(legacySessionPreferences) }

private fun sessionPreferenceKey(namespace: String): String =
    MessageDigest.getInstance("SHA-256")
        .digest(namespace.toByteArray())
        .joinToString("") { "%02x".format(it) }

internal enum class JvmSessionBackend {
    LINUX_SECRET_SERVICE,
    WINDOWS_CREDENTIAL_STORE,
    MACOS_KEYCHAIN,
}

internal fun sessionBackendFor(osName: String): JvmSessionBackend? {
    val os = osName.lowercase(Locale.ROOT)
    return when {
        "linux" in os -> JvmSessionBackend.LINUX_SECRET_SERVICE
        "windows" in os -> JvmSessionBackend.WINDOWS_CREDENTIAL_STORE
        "mac" in os || "darwin" in os -> JvmSessionBackend.MACOS_KEYCHAIN
        else -> null
    }
}

private fun createKeyring(backend: JvmSessionBackend): Keyring {
    val backends = when (backend) {
        JvmSessionBackend.WINDOWS_CREDENTIAL_STORE ->
            listOf(KeyringStorageType.WINDOWS_CREDENTIAL_STORE)
        JvmSessionBackend.MACOS_KEYCHAIN ->
            listOf(KeyringStorageType.OSX_KEYCHAIN, KeyringStorageType.LEGACY_OSX_KEYCHAIN)
        JvmSessionBackend.LINUX_SECRET_SERVICE -> error("Linux uses the Secret Service client directly")
    }
    val failures = mutableListOf<BackendNotSupportedException>()
    for (backend in backends) {
        try {
            return Keyring.create(backend)
        } catch (e: BackendNotSupportedException) {
            failures += e
        }
    }

    val details = failures.joinToString("; ") { failure ->
        generateSequence<Throwable>(failure) { it.cause }
            .take(8)
            .joinToString(" <- ") { cause ->
                "${cause::class.simpleName}: ${cause.message.orEmpty()}"
            }
    }
    throw BackendNotSupportedException("No available secure keyring backend: $details", failures.first())
        .also { error -> failures.drop(1).forEach(error::addSuppressed) }
}

private fun withSecretCollection(block: (SimpleCollection) -> Unit) {
    val collection = SimpleCollection()
    try {
        block(collection)
    } finally {
        collection.close()
    }
}

private fun secretServiceItems(collection: SimpleCollection, namespace: String): List<String> =
    collection.getItems(mapOf("service" to sessionService, "account" to namespace)).orEmpty()

private fun readSecretService(namespace: String): String? {
    var value: String? = null
    withSecretCollection { collection ->
        val items = secretServiceItems(collection, namespace)
        check(items.size <= 1) { "Multiple session credentials match the requested account" }
        if (items.isNotEmpty()) {
            val secret = collection.getSecret(items.single())
            try {
                value = String(secret)
            } finally {
                secret.fill('\u0000')
            }
        }
    }
    return value
}

private fun writeSecretService(namespace: String, value: String) {
    withSecretCollection { collection ->
        val attributes = mapOf("service" to sessionService, "account" to namespace)
        val items = collection.getItems(attributes).orEmpty()
        check(items.size <= 1) { "Multiple session credentials match the requested account" }
        val label = "$sessionService|$namespace"
        if (items.isEmpty()) {
            collection.createItem(label, value, attributes)
        } else {
            collection.updateItem(items.single(), label, value, attributes)
        }
    }
}

private fun readSystemKeyring(backend: JvmSessionBackend, namespace: String): String? =
    createKeyring(backend).use { keyring ->
        try {
            keyring.getPassword(sessionService, namespace)
        } catch (e: PasswordAccessException) {
            val missing = when (backend) {
                JvmSessionBackend.WINDOWS_CREDENTIAL_STORE -> e.message == "Error code 1168"
                JvmSessionBackend.MACOS_KEYCHAIN ->
                    e.message == "No stored credentials match $sessionService account: $namespace"
                JvmSessionBackend.LINUX_SECRET_SERVICE -> false
            }
            if (missing) null else throw e
        }
    }

private fun writeSystemKeyring(backend: JvmSessionBackend, namespace: String, value: String) {
    createKeyring(backend).use { it.setPassword(sessionService, namespace, value) }
}

private fun removeLegacySession(key: String) {
    legacySessionSettings.remove(key)
    legacySessionPreferences.flush()
}

internal actual fun createSessionStore(namespace: String): SessionStore {
    val legacyKey = sessionPreferenceKey(namespace)
    val backend = sessionBackendFor(System.getProperty("os.name"))
        ?: throw BackendNotSupportedException("No secure keyring backend is configured for this operating system")

    return object : SessionStore {
        override suspend fun read(): String? = withContext(Dispatchers.IO) {
            try {
                val saved = when (backend) {
                    JvmSessionBackend.LINUX_SECRET_SERVICE -> readSecretService(namespace)
                    JvmSessionBackend.WINDOWS_CREDENTIAL_STORE,
                    JvmSessionBackend.MACOS_KEYCHAIN -> readSystemKeyring(backend, namespace)
                }
                if (saved != null) {
                    removeLegacySession(legacyKey)
                    saved
                } else {
                    legacySessionPreferences.sync()
                    legacySessionSettings.getStringOrNull(legacyKey)?.also { legacy ->
                        when (backend) {
                            JvmSessionBackend.LINUX_SECRET_SERVICE -> writeSecretService(namespace, legacy)
                            JvmSessionBackend.WINDOWS_CREDENTIAL_STORE,
                            JvmSessionBackend.MACOS_KEYCHAIN -> writeSystemKeyring(backend, namespace, legacy)
                        }
                        removeLegacySession(legacyKey)
                    }
                }
            } catch (e: Exception) {
                throw SessionStorageException(e)
            }
        }

        override suspend fun write(value: String) = withContext(Dispatchers.IO) {
            try {
                when (backend) {
                    JvmSessionBackend.LINUX_SECRET_SERVICE -> writeSecretService(namespace, value)
                    JvmSessionBackend.WINDOWS_CREDENTIAL_STORE,
                    JvmSessionBackend.MACOS_KEYCHAIN -> writeSystemKeyring(backend, namespace, value)
                }
                removeLegacySession(legacyKey)
            } catch (e: Exception) {
                throw SessionStorageException(e)
            }
        }

        override suspend fun clear() = withContext(Dispatchers.IO) {
            try {
                when (backend) {
                    JvmSessionBackend.LINUX_SECRET_SERVICE -> writeSecretService(namespace, "[]")
                    JvmSessionBackend.WINDOWS_CREDENTIAL_STORE,
                    JvmSessionBackend.MACOS_KEYCHAIN -> writeSystemKeyring(backend, namespace, "[]")
                }
                removeLegacySession(legacyKey)
            } catch (e: Exception) {
                runCatching { removeLegacySession(legacyKey) }.onFailure(e::addSuppressed)
                throw SessionStorageException(e)
            }
        }
    }
}
