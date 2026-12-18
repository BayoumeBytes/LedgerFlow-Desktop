package org.bayoumebytes.ledgerflow.features.products.presentation.variants

import org.bayoumebytes.ledgerflow.core.model.DecimalNumber
import kotlin.test.*

class VariantsFormTest {
    @Test
    fun rowNeedsAColorAndValidNumbers() {
        assertNotNull(VariantFormRow().validationError())
        assertNull(VariantFormRow(colorCode = "LM 204").validationError())
        assertNull(VariantFormRow(colorId = "c1", unitPrice = "10.50", openingQuantity = "0.000001").validationError())
        assertNotNull(VariantFormRow(colorId = "c1", unitPrice = "-1").validationError())
        assertNotNull(VariantFormRow(colorId = "c1", openingQuantity = "-1").validationError())
        assertNotNull(VariantFormRow(colorId = "c1", openingQuantity = "1.0000001").validationError())
    }

    @Test
    fun rowSendsEitherLibraryIdOrTypedCodeAndOmitsBlanks() {
        val picked = VariantFormRow(colorId = "c1", colorCode = "LM-204", colorName = "Walnut", openingQuantity = "0").toRow()
        assertEquals("c1", picked.colorId)
        assertNull(picked.colorCode)
        assertNull(picked.colorName)
        assertNull(picked.openingQuantity)
        val typed = VariantFormRow(colorCode = " lm 204 ", colorName = "", openingQuantity = "2.5").toRow()
        assertEquals("lm 204", typed.colorCode)
        assertNull(typed.colorName)
        assertNull(typed.unitPrice)
        assertEquals(DecimalNumber.of("2.5"), typed.openingQuantity)
    }
}
