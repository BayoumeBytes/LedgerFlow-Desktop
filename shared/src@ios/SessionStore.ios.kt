@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package org.bayoumebytes.ledgerflow.core.network

import kotlinx.cinterop.*
import platform.CoreFoundation.*
import platform.Foundation.*
import platform.Security.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal actual fun createSessionStore(namespace: String): SessionStore = object : SessionStore {
    private fun query(): Map<Any?, Any?> = mapOf(
        kSecClass to kSecClassGenericPassword,
        kSecAttrService to "org.example.ktckmp.session",
        kSecAttrAccount to namespace,
    )

    override suspend fun read(): String? = withContext(Dispatchers.Default) {
        memScoped {
            val result = alloc<CFTypeRefVar>()
            val attributes = query() + mapOf(kSecReturnData to true, kSecMatchLimit to kSecMatchLimitOne)
            val status = withDictionary(attributes) { SecItemCopyMatching(it, result.ptr) }
            if (status == errSecItemNotFound) return@memScoped null
            check(status == errSecSuccess) { "Could not read session from Keychain ($status)" }
            val reference = result.value ?: return@memScoped null
            try {
                val data = CFBridgingRelease(CFRetain(reference)) as NSData
                NSString.create(data = data, encoding = NSUTF8StringEncoding)?.toString()
            } finally {
                CFRelease(reference)
            }
        }
    }

    override suspend fun write(value: String): Unit = withContext(Dispatchers.Default) {
        val data = (value as NSString).dataUsingEncoding(NSUTF8StringEncoding)!!
        val updates = mapOf<Any?, Any?>(kSecValueData to data)
        var status = withDictionary(query()) { q ->
            withDictionary(updates) { SecItemUpdate(q, it) }
        }
        if (status == errSecItemNotFound) {
            status = withDictionary(query() + updates + mapOf(
                kSecAttrAccessible to kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly,
            )) { SecItemAdd(it, null) }
        }
        check(status == errSecSuccess) { "Could not save session in Keychain ($status)" }
    }

    override suspend fun clear(): Unit = withContext(Dispatchers.Default) {
        val status = withDictionary(query()) { SecItemDelete(it) }
        check(status == errSecSuccess || status == errSecItemNotFound) {
            "Could not delete session from Keychain ($status)"
        }
    }

    private fun <T> withDictionary(values: Map<Any?, Any?>, block: (CFDictionaryRef?) -> T): T {
        val dictionary = CFDictionaryCreateMutable(
            kCFAllocatorDefault,
            values.size.toLong(),
            kCFTypeDictionaryKeyCallBacks.ptr,
            kCFTypeDictionaryValueCallBacks.ptr,
        ) ?: error("Could not create Keychain query dictionary")
        val retainedValues = mutableListOf<CFTypeRef>()
        return try {
            values.forEach { (key, value) ->
                val keyReference = key as CFTypeRef?
                    ?: error("Keychain query contains a null key")
                val valueReference = when (value) {
                    is String -> (CFBridgingRetain(value as NSString) as CFTypeRef?).also {
                        retainedValues += it ?: error("Could not bridge Keychain query string")
                    }
                    is NSData -> (CFBridgingRetain(value) as CFTypeRef?).also {
                        retainedValues += it ?: error("Could not bridge Keychain query data")
                    }
                    is Boolean -> (if (value) kCFBooleanTrue else kCFBooleanFalse) as CFTypeRef?
                    else -> value as CFTypeRef?
                } ?: error("Keychain query contains a null value")
                CFDictionarySetValue(dictionary, keyReference, valueReference)
            }
            block(dictionary)
        } finally {
            retainedValues.forEach { CFRelease(it) }
            CFRelease(dictionary)
        }
    }
}
