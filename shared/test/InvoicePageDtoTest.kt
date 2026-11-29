package org.bayoumebytes.ledgerflow.features.invoices.data.dto

import kotlinx.serialization.json.Json
import org.bayoumebytes.ledgerflow.features.invoices.presentation.detail.toDocumentState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class InvoicePageDtoTest {
    private val response = """
        {
          "data": [{
            "id": "invoice-1",
            "total": "111.00",
            "status": "ISSUED",
            "dueDate": "2026-12-20",
            "credited": "0.00",
            "currency": "USD",
            "netTotal": "111.00",
            "amountDue": "61.00",
            "isOverdue": false,
            "issueDate": "2026-11-25",
            "hasReturns": false,
            "customerName": "abdallah alaaeddine",
            "invoiceNumber": "INV-20261125-0001",
            "paymentStatus": "PARTIALLY_PAID",
            "creditNoteCount": 0
          }],
          "pagination": {
            "page": 1, "pageSize": 5, "total": 1,
            "totalPages": 1, "hasNextPage": false
          }
        }
    """.trimIndent()

    @Test
    fun decodesOneInvoiceWithoutPaddingToPageSize() {
        val page = Json.decodeFromString<InvoicePageDto>(response)
        assertEquals(1, page.data.size)
        assertEquals(5, page.pagination.pageSize)
        assertEquals(1L, page.pagination.total)
        assertFalse(page.pagination.hasNextPage)
        assertEquals("111.00", page.data.single().total)
        assertEquals("61.00", page.data.single().amountDue)
        assertEquals("PARTIALLY_PAID", page.data.single().paymentStatus)
    }

    @Test
    fun acceptsUnnumberedDraftsAndMissingIssueDates() {
        val draft = response
            .replace("\"ISSUED\"", "\"DRAFT\"")
            .replace("\"2026-11-25\"", "null")
            .replace("\"INV-20261125-0001\"", "null")
        val invoice = Json.decodeFromString<InvoicePageDto>(draft).data.single()
        assertNull(invoice.invoiceNumber)
        assertNull(invoice.issueDate)
    }

    @Test
    fun acceptsEmptyPaginatedResults() {
        val page = Json.decodeFromString<InvoicePageDto>("""
            {"data": [], "pagination": {
              "page": 1, "pageSize": 5, "total": 0,
              "totalPages": 0, "hasNextPage": false
            }}
        """.trimIndent())
        assertTrue(page.data.isEmpty())
        assertEquals(0L, page.pagination.total)
    }

    @Test
    fun preservesTenRowPaginationMetadataForLaterPages() {
        val laterPage = response
            .replace("\"page\": 1", "\"page\": 2")
            .replace("\"pageSize\": 5", "\"pageSize\": 10")
            .replace("\"total\": 1", "\"total\": 21")
            .replace("\"totalPages\": 1", "\"totalPages\": 3")
            .replace("\"hasNextPage\": false", "\"hasNextPage\": true")
        val page = Json.decodeFromString<InvoicePageDto>(laterPage)
        assertEquals(2, page.pagination.page)
        assertEquals(10, page.pagination.pageSize)
        assertEquals(21L, page.pagination.total)
        assertEquals(3, page.pagination.totalPages)
        assertTrue(page.pagination.hasNextPage)
    }

    @Test
    fun documentShowsServerAmountsAndLeavesUnknownBalancesAsDashes() {
        val invoice = Json.decodeFromString<InvoicePageDto>(response).data.single()
        val document = invoice.toDocumentState("3ayesh")
        assertEquals("3ayesh", document.companyName)
        assertEquals("abdallah alaaeddine", document.customerName)
        assertEquals("$111.00", document.total)
        assertEquals("$61.00", document.remaining)
        assertEquals("—", document.paid)
        assertEquals("—", document.previousBalance)
        assertEquals("—", document.currentBalance)
        assertEquals("—", document.tax)
        assertEquals(listOf(listOf("—", "—", "—", "—")), document.lines)
    }
}
