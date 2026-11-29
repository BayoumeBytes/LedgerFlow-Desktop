package org.bayoumebytes.ledgerflow.core.network

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal actual fun createCacheStore(namespace: String): SessionStore = object : SessionStore {
    private val name = java.security.MessageDigest.getInstance("SHA-256").digest(namespace.toByteArray()).joinToString("") { "%02x".format(it) }
    private val file = Path.of(System.getProperty("user.home"), ".local", "share", "ledgerdesk", "$name.json")
    override suspend fun read(): String? = withContext(Dispatchers.IO) { if (Files.exists(file)) Files.readString(file) else null }
    override suspend fun write(value: String): Unit = withContext(Dispatchers.IO) {
        Files.createDirectories(file.parent)
        runCatching { Files.setPosixFilePermissions(file.parent, java.nio.file.attribute.PosixFilePermissions.fromString("rwx------")) }
        val temporary = Files.createTempFile(file.parent, "cache-", ".tmp")
        try {
            runCatching { Files.setPosixFilePermissions(temporary, java.nio.file.attribute.PosixFilePermissions.fromString("rw-------")) }
            Files.writeString(temporary, value)
            Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        } finally { Files.deleteIfExists(temporary) }
    }
    override suspend fun clear(): Unit = withContext(Dispatchers.IO) { Files.deleteIfExists(file) }
}
