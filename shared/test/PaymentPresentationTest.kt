package org.bayoumebytes.ledgerflow.features.payments.presentation

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import kotlin.test.*
import org.bayoumebytes.ledgerflow.features.payments.data.dto.*
import org.bayoumebytes.ledgerflow.features.payments.presentation.record.*
import org.bayoumebytes.ledgerflow.features.invoices.data.dto.InvoiceListItemDto

class PaymentPresentationTest {
    private fun invoice(id: String, due: String = "61.00") = InvoiceListItemDto(
        id, "111.00", "ISSUED", "2026-12-20", "0.00", "USD", "111.00", due, false,
        "2026-11-25", false, "Ahmad", "INV-$id", "PARTIALLY_PAID", 0,
    )

    @Test
    fun receiptBodyUsesExactStringsAndOnlyAllowedFields() {
        val body = CreatePaymentRequest("customer-1", "USD", "50.00", "CASH", allocations = listOf(PaymentAllocationInput("invoice-1", "25.00")))
        val json = Json.parseToJsonElement(Json.encodeToString(body)).jsonObject
        assertEquals(setOf("customerId", "currency", "amount", "paymentMethod", "allocations"), json.keys)
        assertEquals("50.00", json.getValue("amount").jsonPrimitive.content)
        assertTrue(json.getValue("amount").jsonPrimitive.isString)
        val allocation = json.getValue("allocations").jsonArray.single().jsonObject
        assertEquals(setOf("invoiceId", "paymentAmount"), allocation.keys)
        assertEquals("25.00", allocation.getValue("paymentAmount").jsonPrimitive.content)
    }

    @Test
    fun allowsCustomerCreditAndValidatesCombinedAllocationsAgainstPaymentAndInvoices() {
        val form = PaymentRecordState(amount = "50.00")
        assertNull(form.validationError(true, false))
        assertNotNull(form.validationError(false, false))
        assertNotNull(form.validationError(true, true))
        assertNull(form.copy(allocations = listOf(PaymentAllocationDraft(invoice("1"), "50.00"))).validationError(true, false))
        assertNotNull(form.copy(allocations = listOf(PaymentAllocationDraft(invoice("1", "10.00"), "11.00"))).validationError(true, false))
        assertNull(form.copy(allocations = listOf(PaymentAllocationDraft(invoice("1", "80000000000000.00"), "50.00"))).validationError(true, false))
        assertNotNull(form.copy(allocations = listOf(PaymentAllocationDraft(invoice("1"), "30.00"), PaymentAllocationDraft(invoice("2"), "30.00"))).validationError(true, false))
    }

    @Test
    fun decimalValidationDoesNotUseFloatingPointOrMixCurrencies() {
        assertEquals(1L, paymentUnits("0.01", "USD"))
        assertNull(paymentUnits("0.001", "USD"))
        assertEquals(3000000L, paymentUnits("3000000", "LBP"))
        assertNull(paymentUnits("3000000.50", "LBP"))
        assertNull(paymentUnits("99999999999999999999999", "USD"))
        assertNotNull(PaymentRecordState(currency = "LBP", amount = "500", allocations = listOf(PaymentAllocationDraft(invoice("1"), "5"))).validationError(true, false))
    }

    @Test
    fun detailReadsAllocationsAndAvailableCreditAndReversalBodiesRemainDistinct() {
        val receipt = Json.decodeFromString<PaymentDetailDto>("""
            {"id":"payment-1","customerId":"customer-1","currency":"USD","amount":"50.00","version":2,
             "status":"POSTED","unallocatedAmount":"25.00","allocatedAmount":"25.00",
             "allocations":[{"id":"allocation-1","invoiceId":"invoice-1","invoiceNumber":"INV-1","paymentAmount":"25.00","invoiceCurrency":"USD","invoiceAmount":"25.00"}],
             "accounting":{"currency":"USD","amount":"50.00","exchangeRate":null}}
        """.trimIndent())
        assertEquals("25.00", receipt.unallocatedAmount)
        assertEquals("25.00", receipt.allocations.single().paymentAmount)
        val allocation = Json.parseToJsonElement(Json.encodeToString(ReverseAllocationRequest(2, "Wrong invoice"))).jsonObject
        val payment = Json.parseToJsonElement(Json.encodeToString(ReversePaymentRequest(2, "Duplicate receipt", "DUPLICATE_RECEIPT"))).jsonObject
        assertEquals(setOf("version", "reason"), allocation.keys)
        assertEquals("DUPLICATE_RECEIPT", payment.getValue("reasonCode").jsonPrimitive.content)
    }
}
