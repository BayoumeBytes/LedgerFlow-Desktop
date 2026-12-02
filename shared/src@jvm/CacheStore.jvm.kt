package org.bayoumebytes.ledgerflow.core.network

import java.nio.file.Path
import java.nio.file.Files
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.bayoumebytes.ledgerflow.core.preferences.LocalSqliteStore

actual fun createCacheStore(namespace: String): SessionStore = object : SessionStore {
    private val key = "cache:$namespace"
    private val name = MessageDigest.getInstance("SHA-256").digest(namespace.toByteArray()).joinToString("") { "%02x".format(it) }
    private val legacyFile = Path.of(System.getProperty("user.home"), ".local", "share", "ledgerdesk", "$name.json")

    override suspend fun read(): String? = withContext(Dispatchers.IO) {
        LocalSqliteStore.read(key) ?: if (Files.exists(legacyFile)) {
            Files.readString(legacyFile).also {
                LocalSqliteStore.write(key, it)
                Files.deleteIfExists(legacyFile)
            }
        } else null
    }

    override suspend fun write(value: String): Unit = withContext(Dispatchers.IO) { LocalSqliteStore.write(key, value) }
    override suspend fun clear(): Unit = withContext(Dispatchers.IO) {
        LocalSqliteStore.delete(key)
        Files.deleteIfExists(legacyFile)
    }
}
