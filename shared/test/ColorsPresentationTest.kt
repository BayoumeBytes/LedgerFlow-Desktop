package org.bayoumebytes.ledgerflow.features.colors.presentation

import org.bayoumebytes.ledgerflow.core.ui.swatchArgb
import kotlin.test.*

class ColorsPresentationTest {
    @Test
    fun onlyAdministratorsManageAndViewersCannotCreate() {
        listOf("OWNER", "ADMIN").forEach { assertEquals(ColorAccess(true, true), colorAccess(it)) }
        assertEquals(ColorAccess(canCreate = true, canManage = false), colorAccess("MEMBER"))
        listOf("VIEWER", null).forEach { assertEquals(ColorAccess(false, false), colorAccess(it)) }
    }

    @Test
    fun formRequiresCodeNameAndAWellFormedSwatch() {
        assertNull(colorFormError("lm 204", "Walnut", ""))
        assertNull(colorFormError("lm 204", "Walnut", "#aa00FF"))
        assertNotNull(colorFormError(" ", "Walnut", ""))
        assertNotNull(colorFormError("LM", "", ""))
        assertNotNull(colorFormError("LM", "Walnut", "red"))
        assertEquals(0xFFAA00FFL, swatchArgb("#aa00ff"))
        assertNull(swatchArgb("#abc"))
    }

    @Test
    fun importAcceptsJsonRowsOrCsvText() {
        val rows = parseColorImport("""[{"code":"LM-204","name":"Walnut"},{"code":"W","name":"White","hex":"#FFFFFF"}]""")
        assertEquals(listOf("LM-204", "W"), assertIs<ColorImport.Rows>(rows).request.colors.map { it.code })
        assertIs<ColorImport.Rows>(parseColorImport("""{"colors":[{"code":"A","name":"B"}]}"""))
        assertEquals("code,name\nA,B", assertIs<ColorImport.Csv>(parseColorImport(" code,name\nA,B\n")).request.csv)
        listOf("", "[]", "[{\"code\":\"A\"}]", "[1]", "{bad").forEach { assertEquals(ColorImport.Invalid, parseColorImport(it), it) }
    }
}
