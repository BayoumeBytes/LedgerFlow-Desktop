package org.bayoumebytes.ledgerflow.features.products.presentation.variants

import kotlin.test.*

class VariantsFormTest {
    @Test
    fun rowNeedsAColorAndValidNumbers() {
        assertNotNull(VariantFormRow().validationError())
        assertNull(VariantFormRow(colorCode = "LM 204").validationError())
        assertNull(VariantFormRow(colorId = "c1", unitPrice = "10.50").validationError())
        assertNotNull(VariantFormRow(colorId = "c1", unitPrice = "-1").validationError())
    }

    @Test
    fun rowSendsEitherLibraryIdOrTypedCodeAndOmitsBlanks() {
        val picked = VariantFormRow(colorId = "c1", colorCode = "LM-204", colorName = "Walnut").toRow()
        assertEquals("c1", picked.colorId)
        assertNull(picked.colorCode)
        assertNull(picked.colorName)
        val typed = VariantFormRow(colorCode = " lm 204 ", colorName = "").toRow()
        assertEquals("lm 204", typed.colorCode)
        assertNull(typed.colorName)
        assertNull(typed.unitPrice)
    }
}
