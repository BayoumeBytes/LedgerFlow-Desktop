@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package org.bayoumebytes.ledgerflow.core.preferences

import cnames.structs.sqlite3
import cnames.structs.sqlite3_stmt
import kotlinx.cinterop.*
import platform.Foundation.*
import sqlite3.*

actual object LocalSqliteStore {
    private val directory: String by lazy {
        NSSearchPathForDirectoriesInDomains(NSApplicationSupportDirectory, NSUserDomainMask, true).first() as String
    }
    private val file get() = "$directory/ledgerflow.sqlite"

    private fun <T> withDatabase(block: (CPointer<sqlite3>) -> T): T = memScoped {
        check(NSFileManager.defaultManager.createDirectoryAtPath(directory, true,
            mapOf(NSFileProtectionKey to NSFileProtectionCompleteUntilFirstUserAuthentication), null))
        val databasePointer = alloc<CPointerVar<sqlite3>>()
        check(sqlite3_open(file.cstr.ptr, databasePointer.ptr) == SQLITE_OK) { "Could not open local SQLite database" }
        val database = requireNotNull(databasePointer.value)
        try {
            execute(database, "PRAGMA journal_mode=DELETE")
            execute(database, "PRAGMA synchronous=FULL")
            sqlite3_busy_timeout(database, 5000)
            execute(database, "CREATE TABLE IF NOT EXISTS local_values (key TEXT PRIMARY KEY NOT NULL, value TEXT NOT NULL)")
            block(database)
        } finally {
            sqlite3_close(database)
            protectDatabaseFile()
        }
    }

    private fun execute(database: CPointer<sqlite3>, sql: String) {
        val result = sqlite3_exec(database, sql.cstr.ptr, null, null, null)
        check(result == SQLITE_OK) { "Could not update local SQLite database ($result)" }
    }

    private fun quote(value: String) = "'${value.replace("'", "''").replace("\u0000", "")}'"

    private fun protectDatabaseFile() {
        if (!NSFileManager.defaultManager.fileExistsAtPath(file)) return
        NSFileManager.defaultManager.setAttributes(mapOf(
            NSFileProtectionKey to NSFileProtectionCompleteUntilFirstUserAuthentication,
        ), file, null)
        NSURL.fileURLWithPath(file).setResourceValue(true, NSURLIsExcludedFromBackupKey, null)
    }

    actual fun read(key: String): String? = withDatabase { database -> memScoped {
        val statementPointer = alloc<CPointerVar<sqlite3_stmt>>()
        val sql = "SELECT value FROM local_values WHERE key = ${quote(key)}"
        check(sqlite3_prepare_v2(database, sql.cstr.ptr, -1, statementPointer.ptr, null) == SQLITE_OK)
        val statement = requireNotNull(statementPointer.value)
        try {
            if (sqlite3_step(statement) != SQLITE_ROW) null
            else sqlite3_column_text(statement, 0)?.reinterpret<ByteVar>()?.toKString()
        } finally { sqlite3_finalize(statement) }
    } }

    actual fun write(key: String, value: String) = withDatabase { database ->
        execute(database, "BEGIN IMMEDIATE")
        try {
            execute(database, "INSERT INTO local_values(key, value) VALUES(${quote(key)}, ${quote(value)}) ON CONFLICT(key) DO UPDATE SET value = excluded.value")
            execute(database, "COMMIT")
            protectDatabaseFile()
        } catch (error: Throwable) {
            execute(database, "ROLLBACK")
            throw error
        }
    }

    actual fun delete(key: String) = withDatabase { database ->
        execute(database, "DELETE FROM local_values WHERE key = ${quote(key)}")
    }
}
