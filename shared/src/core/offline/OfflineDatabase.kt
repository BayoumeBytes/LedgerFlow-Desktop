package org.bayoumebytes.ledgerflow.core.offline

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.bayoumebytes.ledgerflow.core.network.SessionStore

/** One atomic encrypted/protected snapshot. Commit to disk before publishing a new in-memory revision. */
class OfflineDatabase(private val storage: SessionStore) {
    private val mutex = Mutex()
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private var snapshot: OfflineSnapshot? = null
    private val changes = MutableStateFlow(0L)
    val revision = changes.asStateFlow()
    private suspend fun read(): OfflineSnapshot {
        snapshot?.let { return it }
        return (storage.read()?.let { json.decodeFromString<OfflineSnapshot>(it) } ?: OfflineSnapshot()).also {
            require(it.formatVersion == 1) { "Unsupported offline cache format. Saved records were not changed." }
            snapshot = it
        }
    }
    suspend fun snapshot(): OfflineSnapshot = withContext(Dispatchers.Default) { mutex.withLock { read() } }
    suspend fun update(change: (OfflineSnapshot) -> OfflineSnapshot): Unit = withContext(Dispatchers.Default) {
        mutex.withLock {
            val previous = read()
            val next = change(previous)
            if (next == previous) return@withLock
            storage.write(json.encodeToString(next))
            snapshot = next
            changes.value++
        }
    }
    suspend fun partition(scope: CacheScope, staged: Boolean = false): CachePartition = withContext(Dispatchers.Default) {
        mutex.withLock { (if (staged) read().stages else read().partitions)[scope.key] ?: CachePartition() }
    }
    suspend fun commit(scope: CacheScope, partition: CachePartition, staged: Boolean = false) = update {
        if (staged) it.copy(stages = it.stages + (scope.key to partition))
        else it.copy(partitions = it.partitions + (scope.key to partition))
    }
    suspend fun activate(scope: CacheScope) = update {
        val stage = requireNotNull(it.stages[scope.key])
        it.copy(partitions = it.partitions + (scope.key to stage.copy(bootstrapped = true)), stages = it.stages - scope.key)
    }
    suspend fun quarantine(scope: CacheScope) = update {
        // Preserve drafts and pending operations for explicit review; never show the affected cached records.
        it.copy(partitions = it.partitions - scope.key, stages = it.stages - scope.key)
    }
    suspend fun cacheResponse(scope: CacheScope, path: String, body: String, allowed: () -> Boolean = { true }, expectedCursor: String? = null) = update {
        if (!allowed()) return@update it
        val partition = it.partitions[scope.key] ?: CachePartition()
        if (expectedCursor != null && partition.cursor != expectedCursor) return@update it
        it.copy(partitions = it.partitions + (scope.key to partition.copy(responses = partition.responses + (path to body))))
    }
    suspend fun saveDraft(scope: CacheScope, draft: LocalInvoiceDraft) = update {
        val drafts = it.drafts[scope.key].orEmpty().filterNot { old -> old.id == draft.id } + draft
        it.copy(drafts = it.drafts + (scope.key to drafts))
    }
    suspend fun deleteDraft(scope: CacheScope, id: String) = update {
        it.copy(drafts = it.drafts + (scope.key to it.drafts[scope.key].orEmpty().filterNot { draft -> draft.id == id }))
    }
}
