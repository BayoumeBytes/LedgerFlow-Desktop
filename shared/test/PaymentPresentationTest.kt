package org.bayoumebytes.ledgerflow.features.payments.presentation

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import kotlin.test.*
import org.bayoumebytes.ledgerflow.core.network.PaginationDto
import org.bayoumebytes.ledgerflow.features.payments.data.dto.*
import org.bayoumebytes.ledgerflow.features.payments.presentation.record.*

class PaymentPresentationTest {
    private fun invoice(due: String = "61.00", currency: String = "USD") =
        PayableInvoice("invoice-1", "INV-1", currency, due)

    @Test
    fun receiptBodyUsesExactStringsAndOnlyAllowedFields() {
        val body = CreatePaymentRequest("customer-1", "USD", "50.00", "CASH", allocations = listOf(PaymentAllocationInput("invoice-1", "50.00")))
        val json = Json.parseToJsonElement(Json.encodeToString(body)).jsonObject
        assertEquals(setOf("customerId", "currency", "amount", "paymentMethod", "allocations"), json.keys)
        assertEquals("50.00", json.getValue("amount").jsonPrimitive.content)
        assertTrue(json.getValue("amount").jsonPrimitive.isString)
        val allocation = json.getValue("allocations").jsonArray.single().jsonObject
        assertEquals(setOf("invoiceId", "paymentAmount"), allocation.keys)
        assertEquals("50.00", allocation.getValue("paymentAmount").jsonPrimitive.content)
    }

    @Test
    fun requiresOneInvoiceAndAllowsASingleTenderAboveItsBalance() {
        val form = PaymentRecordState(amount = "50.00", invoice = invoice())
        assertNull(form.validationError())
        assertNotNull(form.copy(invoice = null).validationError())
        assertNull(form.copy(invoice = invoice(due = "49.99")).validationError())
        assertEquals("0.01", form.copy(invoice = invoice(due = "49.99")).excessAmount)
        assertNull(form.copy(invoice = invoice(due = "50.00")).excessAmount)
        assertNull(form.copy(invoice = invoice(due = "49.99"), secondAmount = "1000").validationError())
    }

    @Test
    fun advanceReceiptMayRemainUnallocatedWithoutAnInvoice() {
        val form = PaymentRecordState(amount = "40.00", unallocatedOnly = true)
        assertNull(form.validationError())
        assertNull(form.copy(tenderCurrency = "LBP", amount = "4000000").validationError())
        assertNotNull(form.copy(amount = "0").validationError())
        assertNotNull(form.copy(tenderCurrency = "LBP", amount = "4000000.50").validationError())
        assertNotNull(PaymentRecordState(amount = "40.00").validationError())
        assertNull(form.copy(invoice = invoice(due = "80000000000000.00")).validationError())
    }

    @Test
    fun decimalValidationDoesNotUseFloatingPointOrMixCurrencies() {
        assertEquals(1L, paymentUnits("0.01", "USD"))
        assertNull(paymentUnits("0.001", "USD"))
        assertEquals(3000000L, paymentUnits("3000000", "LBP"))
        assertNull(paymentUnits("3000000.50", "LBP"))
        assertNull(paymentUnits("99999999999999999999999", "USD"))
        assertNotNull(PaymentRecordState(amount = "500.5", invoice = invoice("500", "LBP")).validationError())
        assertNull(PaymentRecordState(amount = "500", invoice = invoice("500.00", "LBP")).validationError())
    }

    @Test
    fun invoicePaymentSendsDistinctTendersInTheirOriginalCurrencies() {
        val form = PaymentRecordState(amount = "40.00", secondAmount = "5376000", invoice = invoice("100.00"))
        assertNull(form.validationError())
        val json = Json.parseToJsonElement(Json.encodeToString(form.toRequest())).jsonObject
        assertEquals(setOf("tenders"), json.keys)
        val tenders = json.getValue("tenders").jsonArray.map { it.jsonObject }
        assertEquals(listOf("USD", "LBP"), tenders.map { it.getValue("currency").jsonPrimitive.content })
        assertEquals(listOf("40.00", "5376000"), tenders.map { it.getValue("amount").jsonPrimitive.content })
        assertNotNull(form.copy(secondAmount = "5376000.01").validationError())
        assertNull(form.copy(tenderCurrency = "LBP", amount = "5376000", secondAmount = "100.01").validationError())
        assertEquals("LBP", form.copy(tenderCurrency = "LBP", amount = "5376000", secondAmount = null)
            .toRequest().tenders.single().currency)
    }

    @Test
    fun singleLbpPaymentUsesOneFullAllocationOnTheExistingReceiptRoute() {
        val request = InvoicePaymentTender("LBP", "9000000", "CASH", "test", "test")
            .forInvoice("customer-1", "invoice-1")
        assertEquals("LBP", request.currency)
        assertEquals("9000000", request.amount)
        assertEquals("test", request.reference)
        assertEquals("test", request.notes)
        assertEquals(listOf(PaymentAllocationInput("invoice-1", "9000000")), request.allocations)
    }

    @Test
    fun overpaymentAllocatesOnlyTheInvoiceBalance() {
        val tender = InvoicePaymentTender("USD", "75.00", "CASH")
        val request = tender.forInvoice("customer-1", "invoice-1", "61.00")
        assertEquals("75.00", request.amount)
        assertEquals("61.00", request.allocations.single().paymentAmount)
        assertEquals("75.00", tender.forInvoice("customer-1", "invoice-1", "80.00").allocations.single().paymentAmount)
    }

    @Test
    fun invoicePaymentHistoryReadsOriginalTenderAndAppliedInvoiceAmount() {
        val payment = Json.decodeFromString<PaymentListItemDto>(
            """{"id":"p","currency":"LBP","amount":"6000000","allocations":[{"id":"a","invoiceId":"invoice-1","paymentAmount":"5376000","invoiceCurrency":"USD","invoiceAmount":"60.00"}]}"""
        )
        assertEquals("LBP", payment.currency)
        assertEquals("5376000", payment.allocations.single().paymentAmount)
        assertEquals("60.00", payment.allocations.single().invoiceAmount)
    }

    @Test
    fun pageTotalsCountOnlyPostedReceiptsInTheirOwnCurrency() {
        val page = PaymentPageDto(
            listOf(
                PaymentListItemDto("1", amount = "50.00", currency = "USD", status = "REVERSED"),
                PaymentListItemDto("2", amount = "10.01", currency = "USD", status = "POSTED"),
                PaymentListItemDto("3", amount = "20.09", currency = "USD", status = "POSTED"),
                PaymentListItemDto("4", amount = "4480000.00", currency = "LBP", status = "POSTED"),
            ),
            PaginationDto(1, 25, 4, 1, false),
        )
        assertEquals("30.10", page.receivedOnPage("USD"))
        assertEquals("4480000", page.receivedOnPage("LBP"))
        assertEquals("0.00", page.copy(data = page.data.take(1)).receivedOnPage("USD"))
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
