package org.bayoumebytes.ledgerflow.core.preferences

/** Platform-backed SQLite rows for offline data and legacy app-preference migration. */
expect object LocalSqliteStore {
    fun read(key: String): String?
    fun write(key: String, value: String)
    fun delete(key: String)
}
