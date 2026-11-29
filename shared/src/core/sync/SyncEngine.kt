package org.bayoumebytes.ledgerflow.core.sync

import io.ktor.http.encodeURLPathPart
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.*
import org.bayoumebytes.ledgerflow.core.network.ApiHttpException
import org.bayoumebytes.ledgerflow.core.offline.*

/** Server-authoritative pull only. A replay page and its cursor are committed together. */
class SyncEngine(
    private val gateway: SyncGateway, private val database: OfflineDatabase,
    private val stillAuthorized: (CacheScope) -> Boolean,
    private val revalidate: suspend () -> CacheScope?,
    private val authorizationVersion: () -> Long = { 0L },
) {
    private var expectedAuthorization = 0L
    private val mutex = Mutex()
    suspend fun catchUp(scope: CacheScope) = mutex.withLock {
        check(stillAuthorized(scope))
        expectedAuthorization = authorizationVersion()
        val status = gateway.status()
        verify(scope, status.companyId); require(status.schemaVersion == 1) { "Unsupported synchronization schema" }
        require(status.capabilities.replay && status.capabilities.bootstrap) { "Server does not support pull synchronization" }
        val partition = database.partition(scope)
        if (!partition.bootstrapped || partition.schemaVersion != status.schemaVersion || compareCursors(partition.cursor, status.minimumAvailableCursor) < 0 || compareCursors(partition.cursor, status.latestCursor) > 0) {
            bootstrap(scope)
        } else try { replay(scope, staged = false) } catch (e: ApiHttpException) {
            if ((e.statusCode == 410 && e.problem?.code == "SYNC_CURSOR_EXPIRED") ||
                (e.statusCode == 409 && e.problem?.code == "SYNC_CURSOR_AHEAD")) bootstrap(scope) else throw e
        }
    }
    private fun verify(scope: CacheScope, company: String) {
        check(stillAuthorized(scope) && authorizationVersion() == expectedAuthorization && scope.companyId == company) { "Session/company changed during synchronization" }
    }
    private suspend fun bootstrap(scope: CacheScope) {
        val manifest = gateway.bootstrap()
        verify(scope, manifest.companyId); require(manifest.schemaVersion == 1)
        // Never start replay at latestCursor: tables can change while downloading the feeds.
        val original = manifest.checkpoint.cursor
        compareCursors(original, "0")
        database.commit(scope, CachePartition(cursor = original, schemaVersion = manifest.schemaVersion), staged = true)
        val resources = mapOf("customers" to "customers", "products" to "products", "invoices" to "invoices", "payments" to "payments", "creditNotes" to "credit-notes", "refunds" to "refunds", "expenses" to "expenses")
        for ((feedName, resource) in resources) {
            val feed = requireNotNull(manifest.resources.feeds[feedName]) { "Missing bootstrap feed: $feedName" }
            var after: String? = null
            do {
                val page = gateway.feed(feed.endpoint, after)
                verify(scope, page.companyId)
                val previous = database.partition(scope, staged = true)
                val rows = previous.records[resource].orEmpty().toMutableMap()
                for (record in page.data) {
                    val detail = gateway.detail(feed.detail.replace("{id}", record.id.encodeURLPathPart()))
                    verify(scope, page.companyId)
                    verifyDetail(scope, record.id, detail)
                    rows[record.id] = CachedRecord(detail, archived = detail?.get("isActive") == JsonPrimitive(false), tombstone = detail == null)
                }
                require(!page.hasMore || page.nextCursor != after && page.data.isNotEmpty()) { "Bootstrap feed made no progress" }
                database.commit(scope, previous.copy(records = previous.records + (resource to rows), feedCursors = previous.feedCursors + (feedName to page.nextCursor)), staged = true)
                after = page.nextCursor
            } while (page.hasMore)
        }
        // Warm immutable company/catalogue projections. Lists can be reconstructed from downloaded details.
        val stage = database.partition(scope, staged = true)
        val projections = stage.responses.toMutableMap()
        for ((_, value) in manifest.resources.projections) {
            val template = (value as? JsonPrimitive)?.contentOrNull ?: continue
            if ("{productId}" in template) {
                for (id in stage.records["products"].orEmpty().keys) {
                    val path = template.replace("{productId}", id.encodeURLPathPart()).replace("{companyId}", scope.companyId.encodeURLPathPart())
                    projection(scope, path)?.let { projections[path] = it.toString() }
                }
            } else {
                val path = template.replace("{companyId}", scope.companyId.encodeURLPathPart())
                if ('{' !in path) projection(scope, path)?.let { projections[path] = it.toString() }
            }
        }
        for (id in stage.records["customers"].orEmpty().filterValues { !it.tombstone }.keys) {
            val path = "${apiPath(scope)}/customers/${id.encodeURLPathPart()}/balance"
            projection(scope, path)?.let { projections[path] = it.toString() }
        }
        verify(scope, manifest.companyId)
        database.commit(scope, stage.copy(responses = projections), staged = true)
        replay(scope, staged = true)
        verify(scope, manifest.companyId)
        database.activate(scope)
    }
    private suspend fun replay(scope: CacheScope, staged: Boolean) {
        do {
            val previous = database.partition(scope, staged)
            val page = gateway.events(previous.cursor)
            verify(scope, page.companyId)
            require(compareCursors(page.nextCursor, previous.cursor) >= 0)
            var records = previous.records
            var cursor = previous.cursor
            var changed = false
            val refreshedProjections = mutableMapOf<String, String>()
            for (event in page.data) {
                require(event.schemaVersion == 1)
                if (compareCursors(event.sequence, cursor) <= 0) continue
                if (event.type.contains("membership", true) || event.resourceType.contains("membership", true)) {
                    check(revalidate() == scope && stillAuthorized(scope)) { "Membership changed during sync" }
                }
                if (event.type.startsWith("inventory.")) {
                    val path = "${apiPath(scope)}/inventory/products/${event.resourceId.encodeURLPathPart()}"
                    projection(scope, path)?.let { refreshedProjections[path] = it.toString() }
                }
                val resource = resourceFor(event)
                if (resource != null) {
                    val oldRows = records[resource].orEmpty()
                    val old = oldRows[event.resourceId]
                    val record = when (event.operation) {
                        "DELETE" -> CachedRecord(tombstone = true)
                        "ARCHIVE" -> {
                            val detail = gateway.detail("${apiPath(scope)}/$resource/${event.resourceId.encodeURLPathPart()}")
                            CachedRecord(detail ?: old?.body, archived = true, tombstone = detail == null && old?.body == null)
                        }
                        "UPSERT", "INVALIDATE" -> {
                            val detail = gateway.detail("${apiPath(scope)}/$resource/${event.resourceId.encodeURLPathPart()}")
                            CachedRecord(detail, archived = detail?.get("isActive") == JsonPrimitive(false), tombstone = detail == null)
                        }
                        else -> error("Unsupported synchronization operation")
                    }
                    verifyDetail(scope, event.resourceId, record.body, (event.resourceVersion ?: event.version)?.contentOrNull)
                    records = records + (resource to oldRows + (event.resourceId to record))
                }
                // Balance/statement/projection invalidations remove cached query responses without inventing entries.
                cursor = event.sequence; changed = true
            }
            require(compareCursors(page.nextCursor, cursor) >= 0)
            require(!page.hasMore || compareCursors(page.nextCursor, previous.cursor) > 0) { "Replay made no progress" }
            verify(scope, page.companyId)
            database.commit(scope, previous.copy(records = records, cursor = page.nextCursor,
                responses = if (changed) refreshedProjections else previous.responses), staged)
        } while (page.hasMore)
    }
    private fun resourceFor(event: SyncEvent): String? {
        if (event.type.startsWith("inventory.")) return "products"
        if (event.type == "salesReturn.posted") return "credit-notes"
        if (event.type.contains("balance", true) || event.type.contains("statement", true)) return null
        return when (event.resourceType.lowercase().replace("_", "").replace("-", "")) {
            "customer", "customers", "client" -> "customers"
            "product", "products" -> "products"
            "invoice", "invoices" -> "invoices"
            "payment", "payments" -> "payments"
            "creditnote", "creditnotes" -> "credit-notes"
            "refund", "refunds" -> "refunds"
            "expense", "expenses" -> "expenses"
            else -> null
        }
    }
    private suspend fun projection(scope: CacheScope, path: String): JsonElement? {
        val value = gateway.projection(path)
        verify(scope, scope.companyId)
        val company = ((value as? JsonObject)?.get("companyId") as? JsonPrimitive)?.contentOrNull
        require(company == null || company == scope.companyId) { "Projection belongs to a different company" }
        return value
    }
    private fun verifyDetail(scope: CacheScope, id: String, body: JsonObject?, minimumVersion: String? = null) {
        val company = (body?.get("companyId") as? JsonPrimitive)?.contentOrNull
        val actualId = (body?.get("id") as? JsonPrimitive)?.contentOrNull
        require(company == null || company == scope.companyId) { "Detail belongs to a different company" }
        require(actualId == null || actualId == id) { "Detail ID did not match the requested resource" }
        val version = (body?.get("version") as? JsonPrimitive)?.contentOrNull
        if (version != null && minimumVersion != null && version.all { it in '0'..'9' } && minimumVersion.all { it in '0'..'9' }) {
            require(compareCursors(version, minimumVersion) >= 0) { "Detail version has not caught up with the sync event" }
        }
    }
    private fun apiPath(scope: CacheScope) = io.ktor.http.Url(scope.environment).encodedPath.trimEnd('/')
}
