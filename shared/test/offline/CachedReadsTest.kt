package org.bayoumebytes.ledgerflow.core.offline

import io.ktor.http.Url
import kotlinx.serialization.json.*
import kotlin.test.*

class CachedReadsTest {
    @Test fun invoiceCreditHistoryComesFromCachedDetailsWithoutCountingDraftsAsIssued() {
        val issued = buildJsonObject {
            put("id", "note-a"); put("invoiceId", "invoice-a"); put("status", "ISSUED"); put("restock", true)
            put("totals", buildJsonObject { put("total", "50.00") })
        }
        val draft = buildJsonObject { put("id", "note-b"); put("invoiceId", "invoice-a"); put("status", "DRAFT"); put("totals", JsonNull) }
        val cache = CachePartition(bootstrapped = true, records = mapOf("credit-notes" to mapOf("note-a" to CachedRecord(issued), "note-b" to CachedRecord(draft))))
        val body = Json.parseToJsonElement(cache.cachedRead(Url("https://example.test/api/v1/invoices/invoice-a/credit-notes?status=ISSUED&pageSize=25"), "/api/v1/")!!).jsonObject
        val rows = body.getValue("data").jsonArray
        assertEquals(1, rows.size)
        assertEquals("50.00", rows.single().jsonObject["amount"]?.jsonPrimitive?.content)
        assertEquals(JsonPrimitive(true), rows.single().jsonObject["hasReturn"])
    }
    @Test fun archivedRecordsStayInHistoricalDetailButNotActiveListsAndTombstonesStayDeleted() {
        val product = buildJsonObject { put("id", "a"); put("name", "Archived keyboard") }
        val cache = CachePartition(bootstrapped = true, records = mapOf("products" to mapOf("a" to CachedRecord(product, archived = true), "b" to CachedRecord(tombstone = true))))
        assertNotNull(cache.cachedRead(Url("https://example.test/api/v1/products/a"), "/api/v1/"))
        assertNull(cache.cachedRead(Url("https://example.test/api/v1/products/b"), "/api/v1/"))
        val rows = Json.parseToJsonElement(cache.cachedRead(Url("https://example.test/api/v1/products"), "/api/v1/")!!).jsonObject["data"]!!.jsonArray
        assertTrue(rows.isEmpty())
    }
    @Test fun uncachedStatementsAndReportsNeverInventFinancialTotals() {
        val cache = CachePartition(bootstrapped = true)
        assertNull(cache.cachedRead(Url("https://example.test/api/v1/reports?from=2026-01-01&to=2026-12-31"), "/api/v1/"))
        assertNull(cache.cachedRead(Url("https://example.test/api/v1/customers/a/statement?from=2026-01-01&to=2026-12-31"), "/api/v1/"))
    }
}
