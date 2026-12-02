package org.bayoumebytes.ledgerflow.core.preferences

/** Platform-backed SQLite key/value rows used by app preferences and the offline snapshot. */
expect object LocalSqliteStore {
    fun read(key: String): String?
    fun write(key: String, value: String)
    fun delete(key: String)
}
