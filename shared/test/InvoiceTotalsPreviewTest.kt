package org.bayoumebytes.ledgerflow.features.invoices.presentation.edit

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class InvoiceTotalsPreviewTest {
    @Test
    fun previewsPerItemDiscountAndTaxWithoutChangingRequest() {
        val line = ServerInvoiceLine("product-1", "Keyboard", "50.00", "USD", "2", "10", "10")
        val before = line.toRequest()
        assertEquals(InvoiceTotalsPreview(10000, 1000, 900, 9900), invoiceTotalsPreview(listOf(line), "USD"))
        assertEquals(before, line.toRequest())
    }

    @Test
    fun roundsFractionalQuantityHalfUpToMinorUnits() {
        val line = ServerInvoiceLine("product-1", "Item", "0.01", "USD", "0.5")
        assertEquals(InvoiceTotalsPreview(1, 0, 0, 1), invoiceTotalsPreview(listOf(line), "USD"))
    }

    @Test
    fun invalidInputMixedCurrencyAndOverflowStayUnknown() {
        val line = ServerInvoiceLine("product-1", "Item", "50.00", "USD")
        assertNull(invoiceTotalsPreview(listOf(line.copy(quantity = "")), "USD"))
        assertNull(invoiceTotalsPreview(listOf(line), "LBP"))
        assertNull(invoiceTotalsPreview(listOf(line.copy(unitPrice = "92233720368547758.07", quantity = "2")), "USD"))
        assertEquals(InvoiceTotalsPreview(), invoiceTotalsPreview(emptyList(), "USD"))
    }
}
