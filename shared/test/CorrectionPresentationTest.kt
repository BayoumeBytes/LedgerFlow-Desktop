package org.bayoumebytes.ledgerflow.features.corrections.presentation

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import kotlin.test.*
import org.bayoumebytes.ledgerflow.features.corrections.data.dto.*
import org.bayoumebytes.ledgerflow.features.corrections.presentation.components.*
import org.bayoumebytes.ledgerflow.features.corrections.presentation.refund.*
import org.bayoumebytes.ledgerflow.features.corrections.presentation.creditnote.CreditNoteEditorState
import org.bayoumebytes.ledgerflow.features.invoices.data.dto.*
import org.bayoumebytes.ledgerflow.features.invoices.presentation.detail.InvoiceDetailState
import org.bayoumebytes.ledgerflow.features.payments.data.dto.PaymentDetailDto

class CorrectionPresentationTest {
    @Test
    fun creditRequestsUseOriginalInvoiceLineIdsAndOnlyUpdatesCarryVersion() {
        val lines = listOf(CreditNoteItemRequest("original-line-1", "0.000001"))
        val create = Json.parseToJsonElement(Json.encodeToString(CreateCreditNoteRequest("invoice-1", "PRODUCT_RETURN", "Damaged box", lines, true))).jsonObject
        assertEquals(setOf("invoiceId", "reasonCode", "reason", "items", "restock"), create.keys)
        val item = create.getValue("items").jsonArray.single().jsonObject
        assertEquals(setOf("invoiceItemId", "quantity"), item.keys)
        assertEquals("original-line-1", item.getValue("invoiceItemId").jsonPrimitive.content)
        assertEquals("0.000001", item.getValue("quantity").jsonPrimitive.content)
        val update = Json.parseToJsonElement(Json.encodeToString(UpdateCreditNoteRequest("invoice-1", "PRODUCT_RETURN", "Returned box", lines, false, 3))).jsonObject
        assertEquals(3, update.getValue("version").jsonPrimitive.int)
        val issue = Json.parseToJsonElement(Json.encodeToString(IssueCreditNoteRequest(4))).jsonObject
        assertEquals(setOf("version"), issue.keys)
        val invoiceIssue = Json.parseToJsonElement(Json.encodeToString(IssueInvoiceRequest(2))).jsonObject
        assertEquals(setOf("version"), invoiceIssue.keys)
        assertEquals(2, invoiceIssue.getValue("version").jsonPrimitive.int)
    }

    @Test
    fun refundAlwaysSendsItsRequiredReasonCodeAndKeepsAmountsExact() {
        val body = CreateRefundRequest("payment-1", "customer-1", "LBP", "3000000", "CASH", "Customer refund", reasonCode = "CUSTOMER_REFUND")
        val json = Json.parseToJsonElement(Json.encodeToString(body)).jsonObject
        assertEquals(setOf("paymentId", "customerId", "currency", "amount", "paymentMethod", "reason", "reasonCode"), json.keys)
        assertEquals("CUSTOMER_REFUND", json.getValue("reasonCode").jsonPrimitive.content)
        assertTrue(json.getValue("amount").jsonPrimitive.isString)
        assertEquals("3000000", json.getValue("amount").jsonPrimitive.content)
    }

    @Test
    fun draftAndIssuedCreditDetailsHaveDifferentTotalAvailability() {
        val draft = Json.decodeFromString<CreditNoteDetailDto>("""
            {"id":"note-1","invoiceId":"invoice-1","invoiceNumber":"INV-1","customerId":"customer-1",
             "currency":"USD","status":"DRAFT","reasonCode":"PRODUCT_RETURN","reason":"Returned item",
             "version":1,"restock":true,"totals":null,"items":[{"invoiceItemId":"line-1","quantity":"1","total":null}]}
        """.trimIndent())
        assertNull(draft.totals)
        assertNull(draft.items.single().total)
        assertEquals("line-1", draft.items.single().invoiceItemId)
        val issued = draft.copy(status = "ISSUED", totals = CreditNoteTotalsDto("50.00", "0.00", "5.50", "55.50"))
        assertEquals("55.50", issued.totals?.total)
    }

    @Test
    fun refundValidationUsesAvailableCreditAndKeepsCurrenciesSeparate() {
        val receipt = PaymentDetailDto("payment-1", "customer-1", "USD", "100.00", 2, status = "POSTED", unallocatedAmount = "25.00")
        val form = RefundEditorState(payment = receipt, amount = "25.00", reason = "Customer request")
        assertNull(form.validationError())
        assertNotNull(form.copy(amount = "25.01").validationError())
        assertNotNull(form.copy(amount = "0").validationError())
        assertNotNull(form.copy(amount = "1.001").validationError())
        assertNotNull(form.copy(reason = " ").validationError())
        val lbp = form.copy(payment = receipt.copy(currency = "LBP", unallocatedAmount = "3000000.00"), amount = "3000000")
        assertNull(lbp.validationError())
        assertNotNull(lbp.copy(amount = "3000000.50").validationError())
        assertEquals(3000000L, availableCreditUnits("3000000.00", "LBP"))
        assertNull(availableCreditUnits("3000000.50", "LBP"))
    }

    @Test
    fun quantitiesAreExactAndOnlyValidDraftsCanBeIssued() {
        assertEquals(1L, quantityUnits("0.000001"))
        assertEquals(1500000L, quantityUnits("1.5"))
        assertNull(quantityUnits("0.0000001"))
        assertNull(quantityUnits("-1"))
        val invoice = InvoiceDetailDto("invoice-1", "USD", emptyList(), InvoiceTotalsDto(), 2, status = "DRAFT")
        assertTrue(InvoiceDetailState(invoice = invoice).canIssue)
        assertFalse(InvoiceDetailState(invoice = invoice.copy(status = "ISSUED")).canIssue)
        assertFalse(InvoiceDetailState(invoice = invoice.copy(status = "VOIDED")).canIssue)
        assertFalse(InvoiceDetailState(invoice = invoice.copy(version = 0)).canIssue)
        assertFalse(InvoiceDetailState(invoice = invoice, issueBlocked = true).canIssue)
    }

    @Test
    fun invoiceCreditHistorySeparatesDraftAmountsFromIssuedCreditsAndReadsPagination() {
        val history = Json.decodeFromString<CorrectionPageDto>("""
            {"data":[
              {"id":"draft-1","kind":"CREDIT_NOTE","customerId":"customer-1","invoiceId":"invoice-1",
               "currency":"USD","status":"DRAFT","amount":null,"version":1,"creditNoteNumber":null,
               "reasonCode":"PRODUCT_RETURN","reason":"Returned item","hasReturn":false},
              {"id":"issued-1","kind":"CREDIT_NOTE","customerId":"customer-1","invoiceId":"invoice-1",
               "currency":"USD","status":"ISSUED","amount":"53.28","version":2,"creditNoteNumber":"CN-1",
               "reasonCode":"INCORRECT_QUANTITY","reason":"Quantity corrected","hasReturn":false}
            ],"pagination":{"page":1,"pageSize":25,"total":26,"totalPages":2,"hasNextPage":true}}
        """.trimIndent())
        assertNull(history.data.first().amount)
        assertNull(history.data.first().creditNoteNumber)
        assertEquals("53.28", history.data[1].amount)
        assertEquals("CN-1", history.data[1].creditNoteNumber)
        assertTrue(history.pagination.hasNextPage)
        assertEquals(2, history.pagination.totalPages)
    }


    @Test
    fun productReturnsAlwaysRequestRestockingAndQuantityMeansUnitsReturned() {
        assertTrue(CreditNoteEditorState(reasonCode = "PRODUCT_RETURN").restock)
        for (reason in creditReasonCodes.filter { it != "PRODUCT_RETURN" }) {
            assertFalse(CreditNoteEditorState(reasonCode = reason).restock)
        }
        assertEquals("3", remainingOriginalQuantity("5", "2"))
        assertEquals("0", remainingOriginalQuantity("5", "5"))
        assertEquals("5", remainingOriginalQuantity("5", ""))
        assertEquals("3.75", remainingOriginalQuantity("5.25", "1.5"))
        assertNull(remainingOriginalQuantity("5", "6"))
        assertNull(remainingOriginalQuantity("5", "-2"))
        assertNull(remainingOriginalQuantity(null, "2"))
    }

}
