package org.bayoumebytes.ledgerflow.core.offline

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.*
import org.bayoumebytes.ledgerflow.core.sync.*
import org.bayoumebytes.ledgerflow.core.network.*
import kotlin.test.*

class SyncEngineTest {
    private val scope = CacheScope("https://example.test/api/v1", "user-a", "company-a")
    private class Server : SyncGateway {
        var latest = "11"; var minimum = "0"; var checkpoint = "10"
        var bootstrapCount = 0; var detailCount = 0; var failId: String? = null
        var failReplay: Exception? = null
        val requested = mutableListOf<String>()
        var events = listOf(event("11", "customer-a"))
        var name = "before"
        override suspend fun status() = SyncStatusDto(1, "company-a", latest, minimum, "2026-11-28T00:00:00Z", SyncCapabilities(true, true))
        override suspend fun bootstrap(): BootstrapDto {
            bootstrapCount++
            return BootstrapDto("company-a", 1, SyncCheckpoint(checkpoint, "2026-11-28T00:00:00Z", minimum), BootstrapResources(
                listOf("customers", "products", "invoices", "payments", "creditNotes", "refunds", "expenses").associateWith { FeedDto("/api/v1/sync/bootstrap/$it", "/api/v1/$it/{id}") }))
        }
        override suspend fun feed(endpoint: String, after: String?): FeedPage {
            assertNull(after)
            return FeedPage("company-a", if (endpoint.endsWith("customers")) listOf(FeedId("customer-a")) else emptyList(), "customer-a", false)
        }
        override suspend fun detail(path: String): JsonObject {
            detailCount++
            check(!path.endsWith(failId ?: "never")) { "transient fetch failure" }
            return buildJsonObject { put("id", path.substringAfterLast('/')); put("name", name) }
        }
        override suspend fun events(after: String): EventPage {
            requested += after
            failReplay?.let { failReplay = null; throw it }
            name = "after"
            return EventPage("company-a", events, latest, false)
        }
        companion object {
            fun event(sequence: String, id: String, operation: String = "UPSERT", resource: String = "customers", type: String = "customer.updated") =
                SyncEvent("event-$sequence-$id", sequence, 1, type, resource, id, operation, "2026-11-28T00:00:00Z")
        }
    }
    private fun engine(server: Server, db: OfflineDatabase, authorized: (CacheScope) -> Boolean = { true }) = SyncEngine(server, db, authorized, revalidate = { scope })

    @Test fun bootstrapReplaysOriginalCheckpointBeforeActivatingAndPersistsAcrossRestart() = runBlocking {
        val disk = MemorySnapshotStore(); val db = OfflineDatabase(disk); val server = Server()
        engine(server, db).catchUp(scope)
        assertEquals(listOf("10"), server.requested)
        val restored = OfflineDatabase(disk).partition(scope)
        assertTrue(restored.bootstrapped); assertEquals("11", restored.cursor)
        assertEquals("after", restored.records.getValue("customers").getValue("customer-a").body?.get("name")?.jsonPrimitive?.content)
        assertTrue(db.snapshot().stages.isEmpty())
    }
    @Test fun interruptedReplayLeavesCursorAndEveryRowUnchangedThenReconnectCatchesUp() = runBlocking {
        val db = OfflineDatabase(MemorySnapshotStore()); val server = Server()
        db.commit(scope, CachePartition(cursor = "10", bootstrapped = true))
        server.latest = "12"; server.events = listOf(Server.event("11", "a"), Server.event("12", "b")); server.failId = "b"
        assertFailsWith<IllegalStateException> { engine(server, db).catchUp(scope) }
        assertEquals("10", db.partition(scope).cursor); assertTrue(db.partition(scope).records.isEmpty())
        server.failId = null; engine(server, db).catchUp(scope)
        assertEquals("12", db.partition(scope).cursor); assertEquals(2, db.partition(scope).records.getValue("customers").size)
    }
    @Test fun duplicateEventsAreSkippedAndArchivesRetainDetailsWhileDeletesLeaveTombstones() = runBlocking {
        val db = OfflineDatabase(MemorySnapshotStore()); val server = Server()
        db.commit(scope, CachePartition(cursor = "10", bootstrapped = true))
        server.latest = "13"; server.events = listOf(Server.event("11", "a"), Server.event("11", "a"), Server.event("12", "a", "ARCHIVE"), Server.event("13", "b", "DELETE"))
        engine(server, db).catchUp(scope)
        val rows = db.partition(scope).records.getValue("customers")
        assertEquals(2, server.detailCount); assertTrue(rows.getValue("a").archived); assertNotNull(rows.getValue("a").body)
        assertTrue(rows.getValue("b").tombstone)
    }
    @Test fun cursorExpiryAndAheadErrorsBootstrapAgainWithoutExposingTheStage() = runBlocking {
        for ((status, code) in listOf(410 to "SYNC_CURSOR_EXPIRED", 409 to "SYNC_CURSOR_AHEAD")) {
            val db = OfflineDatabase(MemorySnapshotStore()); val server = Server()
            db.commit(scope, CachePartition(cursor = "10", bootstrapped = true))
            server.failReplay = ApiHttpException(status, code, ApiProblemDto(status = status, code = code, detail = code, instance = "/sync/events", traceId = "trace"))
            engine(server, db).catchUp(scope)
            assertEquals(1, server.bootstrapCount); assertEquals("11", db.partition(scope).cursor)
        }
    }
    @Test fun failureDuringBootstrapLeavesExistingActiveCacheIntact() = runBlocking {
        val db = OfflineDatabase(MemorySnapshotStore()); val server = Server()
        db.commit(scope, CachePartition(cursor = "1", bootstrapped = true))
        server.minimum = "9"; server.failId = "customer-a"
        assertFailsWith<IllegalStateException> { engine(server, db).catchUp(scope) }
        assertEquals("1", db.partition(scope).cursor)
    }
    @Test fun companySwitchCannotCommitAnOldCompanyResponse() = runBlocking {
        val db = OfflineDatabase(MemorySnapshotStore()); val server = Server(); var authorized = true
        db.commit(scope, CachePartition(cursor = "10", bootstrapped = true))
        val gateway = object : SyncGateway by server {
            override suspend fun events(after: String): EventPage { val result = server.events(after); authorized = false; return result }
        }
        assertFailsWith<IllegalStateException> { SyncEngine(gateway, db, { authorized }, revalidate = { scope }).catchUp(scope) }
        assertEquals("10", db.partition(scope).cursor)
        val other = scope.copy(userId = "user-b", companyId = "company-b")
        assertTrue(db.partition(other).records.isEmpty())
    }
    @Test fun decimalCursorsKeepPrecisionBeyondLongAndNeverUseFloatingPoint() {
        assertTrue(compareCursors("10000000000000000000000000000001", "9999999999999999999999999999999") > 0)
        assertEquals(0, compareCursors("00001", "1"))
        assertFailsWith<IllegalArgumentException> { compareCursors("1e9", "1") }
    }
    @Test fun diskFailureCannotPublishAPartiallyAppliedCursor() = runBlocking {
        val storage = MemorySnapshotStore(); val db = OfflineDatabase(storage)
        db.commit(scope, CachePartition(cursor = "10", bootstrapped = true)); storage.failWrite = true
        assertFailsWith<IllegalStateException> { engine(Server(), db).catchUp(scope) }
        assertEquals("10", db.partition(scope).cursor)
    }
    @Test fun changedPermissionGenerationCannotRestoreAQuarantinedCache() = runBlocking {
        val db = OfflineDatabase(MemorySnapshotStore()); val server = Server(); var generation = 1L
        db.commit(scope, CachePartition(cursor = "10", bootstrapped = true))
        server.events = listOf(Server.event("11", "membership-a", resource = "membership", type = "membership.updated"))
        val sync = SyncEngine(server, db, { true }, revalidate = {
            generation++
            db.quarantine(scope)
            scope
        }, authorizationVersion = { generation })
        assertFailsWith<IllegalStateException> { sync.catchUp(scope) }
        assertFalse(db.partition(scope).bootstrapped)
        assertTrue(db.partition(scope).records.isEmpty())
    }
    @Test fun salesReturnFetchesCreditNoteAndProjectionEventsInvalidateBalances() = runBlocking {
        val db = OfflineDatabase(MemorySnapshotStore()); val server = Server()
        db.commit(scope, CachePartition(cursor = "10", bootstrapped = true, responses = mapOf("/api/v1/customers/a/balance" to "{}")))
        server.latest = "12"
        server.events = listOf(Server.event("11", "note-a", resource = "salesReturn", type = "salesReturn.posted"),
            Server.event("12", "customer-a", operation = "INVALIDATE", resource = "customerBalance", type = "customer.balance.updated"))
        engine(server, db).catchUp(scope)
        assertNotNull(db.partition(scope).records["credit-notes"]?.get("note-a"))
        assertTrue(db.partition(scope).responses.isEmpty())
        assertEquals("12", db.partition(scope).cursor)
    }

}
