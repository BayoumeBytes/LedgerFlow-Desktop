package org.bayoumebytes.ledgerflow.core.sync

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

@Serializable
data class SyncCapabilities(val replay: Boolean, val bootstrap: Boolean, val push: Boolean = false, val offlineFinancialPosting: Boolean = false)
@Serializable
data class SyncStatusDto(val schemaVersion: Int, val companyId: String, val latestCursor: String, val minimumAvailableCursor: String, val serverTime: String, val capabilities: SyncCapabilities)
@Serializable
data class SyncCheckpoint(val cursor: String, val generatedAt: String, val minimumAvailableCursor: String)
@Serializable
data class FeedDto(val endpoint: String, val detail: String)
@Serializable
data class BootstrapResources(val feeds: Map<String, FeedDto>, val projections: JsonObject = JsonObject(emptyMap()))
@Serializable
data class BootstrapDto(val companyId: String, val schemaVersion: Int, val checkpoint: SyncCheckpoint, val resources: BootstrapResources)
@Serializable
data class FeedId(val id: String)
@Serializable
data class FeedPage(val companyId: String, val data: List<FeedId>, val nextCursor: String, val hasMore: Boolean)
@Serializable
data class SyncEvent(
    val eventId: String, val sequence: String, val schemaVersion: Int, val type: String,
    val resourceType: String, val resourceId: String, val operation: String, val occurredAt: String,
    val resourceVersion: JsonPrimitive? = null, val version: JsonPrimitive? = null,
)
@Serializable
data class EventPage(val companyId: String, val data: List<SyncEvent>, val nextCursor: String, val hasMore: Boolean)

/** Compare unbounded decimal cursors without narrowing to Long or floating point. */
internal fun compareCursors(first: String, second: String): Int {
    require(first.matches(Regex("[0-9]+")) && second.matches(Regex("[0-9]+"))) { "Invalid event cursor" }
    val a = first.trimStart('0').ifEmpty { "0" }; val b = second.trimStart('0').ifEmpty { "0" }
    return if (a.length != b.length) a.length.compareTo(b.length) else a.compareTo(b)
}
