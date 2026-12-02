@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package org.bayoumebytes.ledgerflow.core.network

import kotlinx.cinterop.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.bayoumebytes.ledgerflow.core.preferences.LocalSqliteStore
import platform.Foundation.*

internal actual fun createCacheStore(namespace: String): SessionStore = object : SessionStore {
    private val key = "cache:$namespace"
    private val directory = NSSearchPathForDirectoriesInDomains(NSApplicationSupportDirectory, NSUserDomainMask, true).first() as String
    private val legacyFile = "$directory/ledgerdesk-offline.json"

    override suspend fun read(): String? = withContext(Dispatchers.Default) {
        LocalSqliteStore.read(key) ?: if (NSFileManager.defaultManager.fileExistsAtPath(legacyFile)) {
            val data = NSData.dataWithContentsOfFile(legacyFile) ?: error("Could not read legacy offline cache")
            val value = NSString.create(data = data, encoding = NSUTF8StringEncoding)?.toString()
                ?: error("Could not decode legacy offline cache")
            LocalSqliteStore.write(key, value)
            check(NSFileManager.defaultManager.removeItemAtPath(legacyFile, null))
            value
        } else null
    }

    override suspend fun write(value: String): Unit = withContext(Dispatchers.Default) { LocalSqliteStore.write(key, value) }
    override suspend fun clear(): Unit = withContext(Dispatchers.Default) {
        LocalSqliteStore.delete(key)
        if (NSFileManager.defaultManager.fileExistsAtPath(legacyFile)) check(NSFileManager.defaultManager.removeItemAtPath(legacyFile, null))
    }
}
