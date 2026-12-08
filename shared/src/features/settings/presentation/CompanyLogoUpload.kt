package org.bayoumebytes.ledgerflow.features.settings.presentation

import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

private const val MAX_COMPANY_LOGO_BYTES = 2 * 1024 * 1024
private const val MAX_COMPANY_LOGO_DATA_URI_LENGTH = 2_796_224

@OptIn(ExperimentalEncodingApi::class)
internal fun companyLogoDataUri(fileName: String, bytes: ByteArray): String {
    require(bytes.isNotEmpty()) { "Choose a non-empty image." }
    require(bytes.size <= MAX_COMPANY_LOGO_BYTES) { "Logo image must be 2 MB or smaller." }
    val (mediaType, signatureMatches) = when (fileName.substringAfterLast('.', "").lowercase()) {
        "png" -> "image/png" to bytes.startsWith(byteArrayOf(0x89.toByte(), 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a))
        "jpg", "jpeg" -> "image/jpeg" to bytes.startsWith(byteArrayOf(0xff.toByte(), 0xd8.toByte(), 0xff.toByte()))
        "webp" -> "image/webp" to (
            bytes.size >= 12 &&
                bytes.copyOfRange(0, 4).contentEquals("RIFF".encodeToByteArray()) &&
                bytes.copyOfRange(8, 12).contentEquals("WEBP".encodeToByteArray())
            )
        else -> throw IllegalArgumentException("Choose a PNG, JPEG, or WebP image.")
    }
    require(signatureMatches) { "The selected file does not match its image format." }
    val dataUri = "data:$mediaType;base64,${Base64.encode(bytes)}"
    require(dataUri.length <= MAX_COMPANY_LOGO_DATA_URI_LENGTH) { "Logo image must be 2 MB or smaller." }
    return dataUri
}

private fun ByteArray.startsWith(prefix: ByteArray): Boolean =
    size >= prefix.size && prefix.indices.all { this[it] == prefix[it] }
