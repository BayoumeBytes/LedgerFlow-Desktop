package org.bayoumebytes.ledgerflow.core.offline

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Serialize sends, including retries from multiple screens. Never persist cookies, headers or passwords. */
class WriteJournal(private val database: OfflineDatabase) {
    private val sending = Mutex()
    suspend fun <T> serialize(block: suspend () -> T): T = sending.withLock { block() }
    suspend fun prepare(scope: CacheScope, operation: PendingOperation): PendingOperation {
        var saved = operation
        database.update { snapshot ->
            val records = snapshot.operations[scope.key].orEmpty()
            val old = records.find { it.id == operation.id ||
                operation.idempotencyKey == null && it.idempotencyKey == null &&
                it.method == operation.method && it.path == operation.path && it.body == operation.body &&
                it.status in listOf(OperationStatus.PENDING, OperationStatus.REVIEW, OperationStatus.READY) }
            if (old != null) {
                require(old.method == operation.method && old.path == operation.path && old.body == operation.body) { "A pending key belongs to a different request. Review the saved operation." }
                check(operation.idempotencyKey != null || old.id == operation.id) { "An ambiguous write exists. Reconcile it before retrying." }
                saved = old
                snapshot
            } else snapshot.copy(operations = snapshot.operations + (scope.key to records + operation))
        }
        return saved
    }
    suspend fun finish(scope: CacheScope, id: String, status: OperationStatus, response: String?, code: Int?, retryAt: Long? = null) = database.update {
        it.copy(operations = it.operations + (scope.key to it.operations[scope.key].orEmpty().map { op ->
            if (op.id == id) op.copy(status = status, response = response, responseStatus = code, retryAt = retryAt) else op
        }))
    }
    suspend fun review(scope: CacheScope, id: String, response: String, ready: Boolean = false) = database.update {
        it.copy(operations = it.operations + (scope.key to it.operations[scope.key].orEmpty().map { op ->
            if (op.id == id) op.copy(status = if (ready) OperationStatus.READY else OperationStatus.REVIEW, review = response) else op
        }))
    }
}
