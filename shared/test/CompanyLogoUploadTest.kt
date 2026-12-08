package org.bayoumebytes.ledgerflow.features.settings.presentation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CompanyLogoUploadTest {
    @Test
    fun formatsSupportedImageFilesAsDataUris() {
        val pngHeader = byteArrayOf(0x89.toByte(), 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a)
        assertEquals(
            "data:image/png;base64,iVBORw0KGgo=",
            companyLogoDataUri("logo.PNG", pngHeader),
        )
        assertEquals(
            "data:image/jpeg;base64,/9j/",
            companyLogoDataUri("logo.jpeg", byteArrayOf(0xff.toByte(), 0xd8.toByte(), 0xff.toByte())),
        )
        assertEquals(
            "data:image/webp;base64,UklGRgAAAABXRUJQ",
            companyLogoDataUri(
                "logo.webp",
                byteArrayOf(0x52, 0x49, 0x46, 0x46, 0, 0, 0, 0, 0x57, 0x45, 0x42, 0x50),
            ),
        )
    }

    @Test
    fun rejectsUnsupportedOversizedOrMismatchedFiles() {
        assertFailsWith<IllegalArgumentException> { companyLogoDataUri("logo.gif", byteArrayOf(1)) }
        assertFailsWith<IllegalArgumentException> { companyLogoDataUri("logo.png", byteArrayOf(1, 2, 3)) }
        assertFailsWith<IllegalArgumentException> { companyLogoDataUri("logo.png", ByteArray(2 * 1024 * 1024 + 1)) }
    }
}
