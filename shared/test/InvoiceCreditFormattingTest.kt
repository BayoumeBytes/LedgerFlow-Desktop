package org.bayoumebytes.ledgerflow.features.invoices.presentation.detail

import kotlin.test.Test
import kotlin.test.assertEquals

class InvoiceCreditFormattingTest {
    @Test
    fun creditsShowTheirEffectOnTheInvoiceWithoutChangingServerAmounts() {
        val amount = "50.00"
        assertEquals("-$50.00", invoiceCreditChange(amount, "USD"))
        assertEquals("-$50.00", invoiceCreditChange("+50.00", "USD"))
        assertEquals("+$50.00", invoiceCreditChange("-50.00", "USD"))
        assertEquals("50.00", amount)
        assertEquals("-3,000,000LBP", invoiceCreditChange("3000000.00", "LBP"))
        assertEquals("+3,000LBP", invoiceCreditChange("-3000.00", "LBP"))
    }

    @Test
    fun zeroAndUnknownValuesDoNotInventADirection() {
        assertEquals("$0.00", invoiceCreditChange("0.00", "USD"))
        assertEquals("$0.00", invoiceCreditChange("-0.00", "USD"))
        assertEquals("—", invoiceCreditChange(null, "USD"))
        assertEquals("—", invoiceCreditChange("", "USD"))
        assertEquals("—", invoiceCreditChange("invalid", "USD"))
        assertEquals("-50.00", invoiceCreditChange("50.00", null))
    }
}
