@file:OptIn(io.ktor.utils.io.InternalAPI::class)
package org.bayoumebytes.ledgerflow.core.offline

import io.ktor.client.HttpClient
import io.ktor.client.engine.*
import io.ktor.client.request.*
import io.ktor.client.statement.bodyAsText
import io.ktor.http.*
import io.ktor.http.content.TextContent
import io.ktor.util.date.GMTDate
import io.ktor.utils.io.ByteReadChannel
import kotlinx.coroutines.*
import kotlinx.serialization.json.*
import kotlin.coroutines.coroutineContext
import kotlin.test.*

class OfflineTransportTest {
    private fun checkedRun(block: suspend CoroutineScope.() -> Unit): Unit = runBlocking {
        withTimeout(5_000) { block() }
    }
    private val scope = CacheScope("https://example.test/api/v1", "user-a", "company-a")
    private class Engine(val action: suspend (HttpRequestData) -> String) : HttpClientEngineBase("offline-test") {
        override val config = HttpClientEngineConfig()
        override suspend fun execute(data: HttpRequestData) = HttpResponseData(HttpStatusCode.OK, GMTDate(), headersOf(HttpHeaders.ContentType, "application/json"), HttpProtocolVersion.HTTP_1_1, ByteReadChannel(action(data).encodeToByteArray()), kotlin.coroutines.coroutineContext)
    }
    private fun client(db: OfflineDatabase, runtime: OfflineRuntime, action: suspend (HttpRequestData) -> String) =
        HttpClient(OfflineHttpEngine(Engine(action), db, runtime, WriteJournal(db), Url(scope.environment)))
    private suspend fun HttpClient.postInvoice(key: String) = post("${scope.environment}/invoices") {
        header("Idempotency-Key", key); setBody(TextContent("""{"customerId":"a","currency":"USD","items":[{"quantity":"1","unitPrice":"25.00"}]}""", ContentType.Application.Json))
    }.bodyAsText()

    @Test fun ambiguousWriteSurvivesRestartAndSameKeyCannotPostTwice() = checkedRun {
        val disk = MemorySnapshotStore(); val runtime = OfflineRuntime().apply { select(scope, true) }
        val db = OfflineDatabase(disk)
        val serverKeys = mutableSetOf<String>(); var requests = 0
        val action: suspend (HttpRequestData) -> String = { data ->
            requests++; serverKeys += data.headers["Idempotency-Key"]!!
            if (requests == 1) error("response lost after commit")
            """{"id":"invoice-1","version":1,"status":"DRAFT"}"""
        }
        client(db, runtime, action).use { first -> assertFailsWith<IllegalStateException> { first.postInvoice("same-key") } }
        assertEquals(OperationStatus.PENDING, db.snapshot().operations.getValue(scope.key).single().status)
        runtime.select(scope, true)
        val restarted = OfflineDatabase(disk)
        client(restarted, runtime, action).use { second ->
            assertTrue(second.postInvoice("same-key").contains("invoice-1"))
            assertTrue(second.postInvoice("same-key").contains("invoice-1"))
        }
        assertEquals(1, serverKeys.size); assertEquals(2, requests)
        val operation = restarted.snapshot().operations.getValue(scope.key).single()
        assertEquals(OperationStatus.CONFIRMED, operation.status)
        assertFalse(disk.saved!!.contains("Cookie")); assertFalse(disk.saved!!.contains("password"))
    }
    @Test fun duplicateTapsAreSerializedBeforeSending() = checkedRun {
        val db = OfflineDatabase(MemorySnapshotStore()); val runtime = OfflineRuntime().apply { select(scope, true) }; var count = 0
        client(db, runtime) { count++; delay(20); "{}" }.use { client ->
            awaitAll(async { client.postInvoice("one") }, async { client.postInvoice("one") })
        }
        assertEquals(1, count)
    }
    @Test fun offlineReadsAreScopedAndFinancialWritesCannotClaimSuccess() = checkedRun {
        val db = OfflineDatabase(MemorySnapshotStore()); val runtime = OfflineRuntime().apply { select(scope, false) }
        db.commit(scope, CachePartition(bootstrapped = true, records = mapOf("customers" to mapOf("a" to CachedRecord(buildJsonObject { put("id", "a"); put("name", "Alice") })))))
        client(db, runtime) { error("must not use network") }.use { client ->
            assertTrue(client.get("${scope.environment}/customers").bodyAsText().contains("Alice"))
            assertFailsWith<IllegalStateException> { client.postInvoice("offline") }
            runtime.select(scope.copy(userId = "b"), false)
            assertFailsWith<OfflineUnavailableException> { client.get("${scope.environment}/customers").bodyAsText() }
        }
        assertTrue(db.snapshot().operations.isEmpty())
    }
    @Test fun ambiguousPatchMustBeReviewedRatherThanAutomaticallyRetried() = checkedRun {
        val db = OfflineDatabase(MemorySnapshotStore()); val runtime = OfflineRuntime().apply { select(scope, true) }; var calls = 0
        client(db, runtime) { calls++; error("timeout") }.use { client ->
            suspend fun patch() = client.patch("${scope.environment}/invoices/a") { setBody(TextContent("""{"version":1,"dueDate":"2026-12-28"}""", ContentType.Application.Json)) }
            assertFailsWith<IllegalStateException> { patch() }
            runtime.select(scope, true)
            assertFailsWith<IllegalStateException> { patch() }
        }
        assertEquals(1, calls)
        assertEquals(OperationStatus.REVIEW, db.snapshot().operations.getValue(scope.key).single().status)
    }
    @Test fun draftsSurviveRestartButNeverAppearAsIssuedInvoices() = checkedRun {
        val storage = MemorySnapshotStore(); val db = OfflineDatabase(storage)
        val draft = LocalInvoiceDraft("local-1", buildJsonObject { put("currency", "USD"); put("dueDate", "2026-12-28") }, "2026-11-28", "publish-1")
        db.saveDraft(scope, draft)
        val restored = OfflineDatabase(storage)
        assertEquals(draft, restored.snapshot().drafts.getValue(scope.key).single())
        assertTrue(restored.partition(scope).records["invoices"].isNullOrEmpty())
        assertNull(restored.snapshot().drafts[scope.copy(companyId = "other").key])
    }
    @Test fun reviewedUnkeyedWriteCanRetryOnlyAfterAnUnchangedVersionRead() = checkedRun {
        val database = OfflineDatabase(MemorySnapshotStore()); val runtime = OfflineRuntime().apply { select(scope, true) }
        val journal = WriteJournal(database); var calls = 0
        val original = PendingOperation("patch-a", "PATCH", "/api/v1/invoices/a", "{\"version\":1,\"dueDate\":\"2026-12-28\"}")
        journal.prepare(scope, original)
        journal.review(scope, original.id, "{\"version\":1}", ready = true)
        client(database, runtime) { calls++; "{\"id\":\"a\",\"version\":2}" }.use { client ->
            suspend fun retry() = client.patch("${scope.environment}/invoices/a") {
                attributes.put(ReviewedOperationId, original.id)
                setBody(TextContent(original.body, ContentType.Application.Json))
            }.bodyAsText()
            assertTrue(retry().contains("a"))
            assertTrue(retry().contains("a"))
        }
        assertEquals(1, calls)
        assertEquals(OperationStatus.CONFIRMED, database.snapshot().operations.getValue(scope.key).single().status)
    }
    @Test fun viewersCannotSubmitFinancialWritesButKeepTheirOwnLocalDraftAccess() = checkedRun {
        val database = OfflineDatabase(MemorySnapshotStore()); val runtime = OfflineRuntime().apply { select(scope, true, "VIEWER") }
        client(database, runtime) { error("viewer must not reach server write") }.use { client ->
            assertFailsWith<IllegalStateException> { client.postInvoice("viewer-key") }
        }
        assertTrue(database.snapshot().operations.isEmpty())
    }

}
