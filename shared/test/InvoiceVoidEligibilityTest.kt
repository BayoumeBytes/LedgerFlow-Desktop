package org.bayoumebytes.ledgerflow.features.invoices.presentation.detail

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import kotlin.test.*
import org.bayoumebytes.ledgerflow.features.invoices.data.dto.*

class InvoiceVoidEligibilityTest {
    private val eligible = InvoiceDetailDto(
        id = "invoice-1", currency = "USD", items = emptyList(),
        totals = InvoiceTotalsDto(paid = "0.00", credited = "0.00"), version = 2,
        status = "ISSUED", paymentStatus = "UNPAID", corrections = InvoiceCorrectionsDto(), canVoid = true,
    )

    @Test
    fun requiresExplicitServerEligibilityBecauseStockDeductionsAreHistorical() {
        assertTrue(eligible.isVoidEligible())
        assertFalse(eligible.copy(canVoid = null).isVoidEligible())
        assertFalse(eligible.copy(canVoid = false).isVoidEligible())
    }

    @Test
    fun hidesActionForPaidCorrectedOrUnpostedInvoicesEvenIfFlagIsInconsistent() {
        assertFalse(eligible.copy(status = "DRAFT").isVoidEligible())
        assertFalse(eligible.copy(status = "VOIDED").isVoidEligible())
        assertFalse(eligible.copy(paymentStatus = "PARTIALLY_PAID", totals = eligible.totals.copy(paid = "25.00")).isVoidEligible())
        assertFalse(eligible.copy(totals = eligible.totals.copy(paid = "0.01")).isVoidEligible())
        assertFalse(eligible.copy(totals = eligible.totals.copy(credited = "0.01")).isVoidEligible())
        assertFalse(eligible.copy(corrections = InvoiceCorrectionsDto(creditNoteCount = 1)).isVoidEligible())
        assertFalse(eligible.copy(corrections = InvoiceCorrectionsDto(hasReturns = true)).isVoidEligible())
        assertFalse(eligible.copy(version = 0).isVoidEligible())
        assertFalse(InvoiceDetailState(invoice = eligible, voidBlocked = true).canVoid)
    }

    @Test
    fun backendEligibilityDoesNotDependOnOptionalPaymentLabels() {
        assertTrue(eligible.copy(paymentStatus = null, corrections = null, totals = InvoiceTotalsDto()).isVoidEligible())
        // A zero-total invoice can be labelled PAID without an active payment settlement.
        assertTrue(eligible.copy(paymentStatus = "PAID", totals = eligible.totals.copy(total = "0.00")).isVoidEligible())
        assertFalse(eligible.copy(status = "DRAFT", canVoid = true).isVoidEligible())
    }

    @Test
    fun sendsOnlyVersionAndReasonAndDecodesVoidReceipt() {
        val body = Json.parseToJsonElement(Json.encodeToString(VoidInvoiceRequest(2, "Order cancelled"))).jsonObject
        assertEquals(setOf("version", "reason"), body.keys)
        assertEquals(2, body.getValue("version").jsonPrimitive.int)
        assertEquals("Order cancelled", body.getValue("reason").jsonPrimitive.content)
        val receipt = Json.decodeFromString<VoidInvoiceReceipt>("""
            {"id":"invoice-1","status":"VOIDED","invoiceNumber":"INV-1","correctionId":"correction-1","version":3}
        """.trimIndent())
        assertEquals("VOIDED", receipt.status)
        assertEquals(3, receipt.version)
    }
}
