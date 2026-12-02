package org.bayoumebytes.ledgerflow.core.network

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import android.util.Base64
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private lateinit var sessionContext: Context

fun initializeSessionStorage(context: Context) {
    sessionContext = context.applicationContext
}

private fun sessionAlias(namespace: String): String {
    val suffix = java.security.MessageDigest.getInstance("SHA-256")
        .digest(namespace.toByteArray()).joinToString("") { "%02x".format(it) }
    return "ledgerdesk.session.$suffix"
}

private fun keyForAlias(alias: String): SecretKey {
    val keys = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    (keys.getKey(alias, null) as? SecretKey)?.let { return it }
    return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
        init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .build())
    }.generateKey()
}

internal fun encryptLocalCache(namespace: String, value: String): String {
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.ENCRYPT_MODE, keyForAlias(sessionAlias(namespace)))
    return Base64.encodeToString(cipher.iv + cipher.doFinal(value.encodeToByteArray()), Base64.NO_WRAP)
}

internal fun decryptLocalCache(namespace: String, value: String): String {
    val bytes = Base64.decode(value, Base64.NO_WRAP)
    require(bytes.size > 12) { "Invalid encrypted local data" }
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.DECRYPT_MODE, keyForAlias(sessionAlias(namespace)), GCMParameterSpec(128, bytes.copyOfRange(0, 12)))
    return cipher.doFinal(bytes.copyOfRange(12, bytes.size)).decodeToString()
}

internal actual fun createSessionStore(namespace: String): SessionStore = object : SessionStore {
    private val alias = sessionAlias(namespace)
    // Ciphertext is deliberately excluded from Android backup; the key is device-bound.
    private val file by lazy { AtomicFile(File(sessionContext.noBackupFilesDir, "$alias.bin")) }

    override suspend fun read(): String? = withContext(Dispatchers.IO) {
        if (!file.baseFile.exists()) return@withContext null
        val bytes = file.readFully()
        require(bytes.size > 12) { "Invalid encrypted session storage" }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, keyForAlias(alias), GCMParameterSpec(128, bytes.copyOfRange(0, 12)))
        cipher.doFinal(bytes.copyOfRange(12, bytes.size)).decodeToString()
    }

    override suspend fun write(value: String): Unit = withContext(Dispatchers.IO) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, keyForAlias(alias))
        val bytes = cipher.iv + cipher.doFinal(value.encodeToByteArray())
        val stream = file.startWrite()
        try {
            stream.write(bytes)
            file.finishWrite(stream)
        } catch (e: Exception) {
            file.failWrite(stream)
            throw e
        }
    }

    override suspend fun clear(): Unit = withContext(Dispatchers.IO) { file.delete() }
}
