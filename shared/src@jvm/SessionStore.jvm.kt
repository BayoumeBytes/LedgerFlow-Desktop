package org.bayoumebytes.ledgerflow.core.network

import com.github.javakeyring.BackendNotSupportedException
import com.github.javakeyring.Keyring
import com.github.javakeyring.KeyringStorageType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private fun createKeyring(): Keyring {
    if (!System.getProperty("os.name").startsWith("Linux", ignoreCase = true)) {
        return Keyring.create()
    }

    val failures = mutableListOf<BackendNotSupportedException>()
    for (backend in listOf(KeyringStorageType.GNOME_KEYRING, KeyringStorageType.KWALLET)) {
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
    throw BackendNotSupportedException("No available Linux keyring backend found: $details", failures.first())
        .also { error -> failures.drop(1).forEach(error::addSuppressed) }
}

internal actual fun createSessionStore(namespace: String): SessionStore =
    object : SessionStore {

        private val service = "org.bayoumebytes.ledgerflow.session"

        override suspend fun read(): String? = withContext(Dispatchers.IO) {
            createKeyring().use { keyring ->
                try {
                    keyring.getPassword(service, namespace)
                } catch (e: Exception) {
                    throw SessionStorageException(e)
                }
            }
        }

        override suspend fun write(value: String) = withContext(Dispatchers.IO) {
            createKeyring().use { keyring ->
                keyring.setPassword(service, namespace, value)
            }
        }

        override suspend fun clear() = withContext(Dispatchers.IO) {
            createKeyring().use { keyring ->
                keyring.setPassword(service, namespace, "[]")
            }
        }
    }
