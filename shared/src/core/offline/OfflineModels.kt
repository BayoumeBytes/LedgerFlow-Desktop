package org.bayoumebytes.ledgerflow.core.offline

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
data class CacheScope(val environment: String, val userId: String, val companyId: String) {
    val key: String get() = "${environment.length}:$environment${userId.length}:$userId${companyId.length}:$companyId"
}
@Serializable
data class CachedRecord(val body: JsonObject? = null, val archived: Boolean = false, val tombstone: Boolean = false)
@Serializable
data class CachePartition(
    val cursor: String = "0", val schemaVersion: Int = 1,
    val records: Map<String, Map<String, CachedRecord>> = emptyMap(),
    val responses: Map<String, String> = emptyMap(),
    val feedCursors: Map<String, String> = emptyMap(),
    val bootstrapped: Boolean = false,
)
@Serializable
data class LocalInvoiceDraft(val id: String, val body: JsonObject, val updatedAt: String, val publicationKey: String)
@Serializable
enum class OperationStatus { PENDING, READY, CONFIRMED, REVIEW, REJECTED }
@Serializable
data class PendingOperation(
    val id: String, val method: String, val path: String, val body: String,
    val idempotencyKey: String? = null, val status: OperationStatus = OperationStatus.PENDING,
    val response: String? = null, val responseStatus: Int? = null,
    val review: String? = null, val retryAt: Long? = null,
)
@Serializable
data class OfflineSnapshot(
    val formatVersion: Int = 1,
    val partitions: Map<String, CachePartition> = emptyMap(),
    val stages: Map<String, CachePartition> = emptyMap(),
    val drafts: Map<String, List<LocalInvoiceDraft>> = emptyMap(),
    val operations: Map<String, List<PendingOperation>> = emptyMap(),
)
