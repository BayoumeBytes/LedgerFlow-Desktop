package org.bayoumebytes.ledgerflow.core.network

import com.github.javakeyring.Keyring
import com.github.javakeyring.PasswordAccessException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal actual fun createSessionStore(namespace: String): SessionStore = object : SessionStore {
    private val service = "org.example.ktckmp.session"

    override suspend fun read(): String? = withContext(Dispatchers.IO) {
        Keyring.create().use { keyring ->
            try {
                keyring.getPassword(service, namespace)
            } catch (_: PasswordAccessException) {
                // This library also uses PasswordAccessException for a missing item.
                // Writes still report failures; never fall back to a plaintext file.
                null
            }
        }
    }

    override suspend fun write(value: String): Unit = withContext(Dispatchers.IO) {
        Keyring.create().use { it.setPassword(service, namespace, value) }
    }

    override suspend fun clear(): Unit = withContext(Dispatchers.IO) {
        // An empty jar also handles backends that throw when deleting an absent item.
        Keyring.create().use { it.setPassword(service, namespace, "[]") }
    }
}
