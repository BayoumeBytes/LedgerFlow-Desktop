package org.bayoumebytes.ledgerflow.core.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.bayoumebytes.ledgerflow.core.preferences.LocalSqliteStore

internal actual fun createCacheStore(namespace: String): SessionStore = object : SessionStore {
    private val key = "cache:$namespace"
    private val legacy = createSessionStore(key)

    override suspend fun read(): String? = withContext(Dispatchers.IO) {
        LocalSqliteStore.read(key)?.let { decryptLocalCache(key, it) } ?: legacy.read()?.also {
            LocalSqliteStore.write(key, encryptLocalCache(key, it))
            legacy.clear()
        }
    }

    override suspend fun write(value: String): Unit = withContext(Dispatchers.IO) {
        LocalSqliteStore.write(key, encryptLocalCache(key, value))
    }

    override suspend fun clear(): Unit = withContext(Dispatchers.IO) {
        LocalSqliteStore.delete(key)
        legacy.clear()
    }
}
