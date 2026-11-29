package org.bayoumebytes.ledgerflow.features.invoices.presentation.detail

import kotlinx.serialization.json.Json
import kotlin.test.*
import org.bayoumebytes.ledgerflow.features.invoices.data.dto.InvoiceDetailDto
import org.bayoumebytes.ledgerflow.features.invoices.data.dto.InvoiceCustomerAccountDto

class InvoiceDetailDtoTest {
    private val response = """
{
  "id": "01a218d5-5086-7b33-8b2e-68c682697041",
  "invoiceNumber": "INV-20261126-0001",
  "description": "Versioned invoice",
  "notes": "testing add from the UI",
  "status": "ISSUED",
  "paymentStatus": "UNPAID",
  "currency": "USD",
  "exchangeRate": {
    "id": "rate-1",
    "base": "USD",
    "rate": "89600.000000",
    "quote": "LBP",
    "effectiveAt": "2026-11-26T12:48:47.551Z"
  },
  "financialSnapshot": {
    "policy": "TAX_EXCLUSIVE_PER_LINE_HALF_AWAY_FROM_ZERO_V1",
    "secondaryRate": {
      "id": "rate-1",
      "base": "USD",
      "rate": "89600.000000",
      "quote": "LBP",
      "effectiveAt": "2026-11-26T12:48:47.551Z"
    },
    "accountingRate": null,
    "accountingCurrency": "USD"
  },
  "dates": {
    "issueDate": "2026-11-26",
    "issuedAt": "2026-11-26T17:09:22.891Z",
    "dueDate": "2026-12-26"
  },
  "customer": {
    "id": "customer-1",
    "name": "abdallah alaaeddine",
    "phone": "961814491168"
  },
  "company": {
    "name": "3ayesh",
    "email": "3ayesh@gmail.com",
    "phone": "+96181000000",
    "address": null,
    "logoUrl": null,
    "invoiceFooter": null
  },
  "snapshotSource": "AT_ISSUE",
  "items": [
    {
      "id": "item-1",
      "unit": "piece",
      "total": "277.50",
      "position": 0,
      "quantity": "5",
      "subtotal": "250.00",
      "productId": "product-1",
      "taxAmount": "27.50",
      "unitPrice": "50.00",
      "taxPercent": "11.000000",
      "description": "Wireless keyboard",
      "discountAmount": "0.00",
      "discountPercent": "0.000000",
      "amount": "250.00"
    }
  ],
  "totals": {
    "subtotal": "250.00",
    "discount": "0.00",
    "tax": "27.50",
    "total": "277.50",
    "paid": "0.00",
    "amountDue": "277.50",
    "credited": "0.00",
    "netTotal": "277.50"
  },
  "corrections": {
    "creditNoteCount": 0,
    "hasReturns": false
  },
  "isOverdue": false,
  "version": 2,
  "createdAt": "2026-11-26T17:09:22.687Z",
  "updatedAt": "2026-11-26T17:09:22.916Z"
}
    """.trimIndent()

    @Test
    fun decodesUpdatedDetailContractIncludingNullableCompanyFields() {
        val invoice = Json.decodeFromString<InvoiceDetailDto>(response)
        assertEquals("3ayesh", invoice.company?.name)
        assertNull(invoice.company?.address)
        assertEquals("961814491168", invoice.customer?.phone)
        assertEquals("11.000000", invoice.items.single().taxPercent)
        assertEquals("250.00", invoice.items.single().amount)
        assertEquals("277.50", invoice.totals.total)
        assertEquals(2, invoice.version)
        assertEquals("AT_ISSUE", invoice.snapshotSource)
        assertFalse(invoice.isOverdue)
    }

    @Test
    fun fillsDocumentFromServerSnapshotAndExactTotals() {
        val document = Json.decodeFromString<InvoiceDetailDto>(response).toDocumentState()
        assertEquals("3ayesh", document.companyName)
        assertEquals("3ayesh@gmail.com", document.companyEmail)
        assertEquals("+96181000000", document.companyPhone)
        assertEquals("abdallah alaaeddine", document.customerName)
        assertEquals("961814491168", document.customerPhone)
        assertEquals("testing add from the UI", document.notes)
        assertEquals("Versioned invoice", document.description)
        assertEquals(listOf(listOf("Wireless keyboard", "5", "$50.00", "$250.00")), document.lines)
        assertEquals("$250.00", document.subtotal)
        assertEquals("$0.00", document.discount)
        assertEquals("$27.50", document.tax)
        assertEquals("$277.50", document.total)
        assertEquals("$0.00", document.paid)
        assertEquals("$277.50", document.remaining)
        assertEquals("—", document.companyAddress)
        assertEquals("—", document.footer)
        assertEquals("0", document.previousBalance)
        assertEquals("—", document.currentBalance)
        assertEquals("—", document.terms)
    }

    @Test
    fun absentDetailsRemainUnknownRatherThanUsingListOrDemoRecords() {
        val invoice = Json.decodeFromString<InvoiceDetailDto>(response)
        val document = invoice.copy(company = null, customer = null, items = emptyList(), dates = null, notes = null).toDocumentState()
        assertEquals("—", document.companyName)
        assertEquals("—", document.customerName)
        assertEquals("—", document.issueDate)
        assertEquals("—", document.notes)
        assertEquals(listOf(listOf("—", "—", "—", "—")), document.lines)
        assertEquals("$277.50", document.total)
    }

    @Test
    fun previousCustomerBalanceUsesZeroForNullAndAccountCurrencyForOtherAmounts() {
        val invoice = Json.decodeFromString<InvoiceDetailDto>(response)
        assertEquals("0", invoice.toDocumentState().previousBalance)
        for (amount in listOf(null, "0", "0.00", "-0.0000")) {
            val account = InvoiceCustomerAccountDto("USD", amount)
            assertEquals("0", invoice.copy(customerAccount = account).toDocumentState().previousBalance)
        }
        assertEquals("$200.00", invoice.copy(
            customerAccount = InvoiceCustomerAccountDto("USD", "200.00"),
        ).toDocumentState().previousBalance)
        assertEquals("8,960,000LBP", invoice.copy(
            customerAccount = InvoiceCustomerAccountDto("LBP", "8960000.00"),
        ).toDocumentState().previousBalance)
    }

    @Test
    fun mapsReturnedCustomerAccountWithoutInferringBalancesFromTheInvoice() {
        val invoice = Json.decodeFromString<InvoiceDetailDto>(response)
        val account = Json.decodeFromString<InvoiceCustomerAccountDto>("""
            {
              "accountingCurrency":"USD",
              "previousBalanceAtIssue":null,
              "balanceAfterIssue":null,
              "currentBalance":"338.50"
            }
        """.trimIndent())
        val document = invoice.copy(customerAccount = account).toDocumentState()
        assertEquals("0", document.previousBalance)
        assertEquals("$338.50", document.currentBalance)
        assertEquals("338LBP", invoice.copy(customerAccount = account.copy(
            accountingCurrency = "LBP",
        )).toDocumentState().currentBalance)
        assertEquals("—", invoice.copy(customerAccount = account.copy(
            currentBalance = null,
        )).toDocumentState().currentBalance)
    }

    @Test
    fun creditedInvoicePreservesAllServerTotalsWithoutCountingDraftCredits() {
        val invoice = Json.decodeFromString<InvoiceDetailDto>(response)
        val credited = invoice.copy(totals = invoice.totals.copy(
            total = "66.60", credited = "53.28", netTotal = "13.32", paid = "10.00", amountDue = "3.32",
        ))
        val document = credited.toDocumentState()
        assertEquals("$66.60", document.total)
        assertEquals("-$53.28", document.credited)
        assertEquals("$13.32", document.netTotal)
        assertEquals("$10.00", document.paid)
        assertEquals("$3.32", document.remaining)
        assertNull(invoice.toDocumentState().credited)
        assertNull(invoice.toDocumentState().netTotal)
        assertNull(invoice.copy(totals = invoice.totals.copy(credited = null)).toDocumentState().credited)
        val missing = invoice.copy(
            corrections = org.bayoumebytes.ledgerflow.features.invoices.data.dto.InvoiceCorrectionsDto(creditNoteCount = 1),
            totals = invoice.totals.copy(credited = null, netTotal = null),
        ).toDocumentState()
        assertEquals("—", missing.credited)
        assertEquals("—", missing.netTotal)
        assertEquals("-3,000LBP", credited.copy(currency = "LBP", totals = credited.totals.copy(
            credited = "3000.00",
        )).toDocumentState().credited)
    }

}
