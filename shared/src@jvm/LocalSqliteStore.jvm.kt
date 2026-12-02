package org.bayoumebytes.ledgerflow.core.preferences

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.PosixFilePermissions
import java.sql.Connection
import java.sql.DriverManager

actual object LocalSqliteStore {
    private val lock = Any()
    private val file = Path.of(System.getProperty("user.home"), ".local", "share", "ledgerdesk", "ledgerflow.sqlite")
    private val url get() = "jdbc:sqlite:$file"

    private fun <T> query(block: (Connection) -> T): T = synchronized(lock) {
        Files.createDirectories(file.parent)
        runCatching { Files.setPosixFilePermissions(file.parent, PosixFilePermissions.fromString("rwx------")) }
        DriverManager.getConnection(url).use { connection ->
            connection.createStatement().use { it.executeUpdate("CREATE TABLE IF NOT EXISTS local_values (key TEXT PRIMARY KEY NOT NULL, value TEXT NOT NULL)") }
            connection.createStatement().use { it.execute("PRAGMA busy_timeout=5000") }
            block(connection)
        }.also {
            if (Files.exists(file)) runCatching { Files.setPosixFilePermissions(file, PosixFilePermissions.fromString("rw-------")) }
        }
    }

    actual fun read(key: String): String? = query { connection ->
        connection.prepareStatement("SELECT value FROM local_values WHERE key = ?").use { statement ->
            statement.setString(1, key)
            statement.executeQuery().use { rows -> if (rows.next()) rows.getString(1) else null }
        }
    }

    actual fun write(key: String, value: String): Unit = query { connection ->
        connection.prepareStatement("INSERT INTO local_values(key, value) VALUES(?, ?) ON CONFLICT(key) DO UPDATE SET value = excluded.value").use {
            it.setString(1, key); it.setString(2, value); it.executeUpdate()
        }
    }

    actual fun delete(key: String): Unit = query { connection ->
        connection.prepareStatement("DELETE FROM local_values WHERE key = ?").use { it.setString(1, key); it.executeUpdate() }
    }
}
