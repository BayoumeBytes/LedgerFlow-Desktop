@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)
package org.bayoumebytes.ledgerflow.core.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import platform.Foundation.*

internal actual fun createCacheStore(namespace: String): SessionStore = object : SessionStore {
    private val directory = NSSearchPathForDirectoriesInDomains(NSApplicationSupportDirectory, NSUserDomainMask, true).first() as String
    // Namespacing is also enforced inside every cache key; this file belongs to one application sandbox.
    private val file = "$directory/ledgerdesk-offline.json"
    override suspend fun read(): String? = withContext(Dispatchers.Default) {
        if (!NSFileManager.defaultManager.fileExistsAtPath(file)) return@withContext null
        val bytes = NSData.dataWithContentsOfFile(file) ?: error("Could not read protected offline cache")
        NSString.create(data = bytes, encoding = NSUTF8StringEncoding)?.toString()
            ?: error("Could not decode protected offline cache")
    }
    override suspend fun write(value: String): Unit = withContext(Dispatchers.Default) {
        check(NSFileManager.defaultManager.createDirectoryAtPath(directory, true,
            mapOf(NSFileProtectionKey to NSFileProtectionCompleteUntilFirstUserAuthentication), null))
        check((value as NSString).writeToFile(file, true, NSUTF8StringEncoding, null))
        check(NSFileManager.defaultManager.setAttributes(mapOf(NSFileProtectionKey to NSFileProtectionCompleteUntilFirstUserAuthentication), file, null))
        // Application Support is local cache; do not copy financial records into device backups.
        check(NSURL.fileURLWithPath(file).setResourceValue(true, NSURLIsExcludedFromBackupKey, null))
    }
    override suspend fun clear(): Unit = withContext(Dispatchers.Default) {
        if (NSFileManager.defaultManager.fileExistsAtPath(file)) check(NSFileManager.defaultManager.removeItemAtPath(file, null))
    }
}
