package org.bayoumebytes.ledgerflow.features.customers.data

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import org.bayoumebytes.ledgerflow.core.network.ApiHttpException
import org.bayoumebytes.ledgerflow.core.network.userMessage

/**
 * Emitted after any successful archive or restore, wherever it was triggered (list, detail or an invoice/payment form),
 * so the active and archived customer lists both refetch instead of keeping stale rows.
 */
object CustomerArchiveEvents {
    private val mutable = MutableSharedFlow<Unit>(extraBufferCapacity = 8, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val events: SharedFlow<Unit> = mutable.asSharedFlow()
    internal fun changed() { mutable.tryEmit(Unit) }
}

const val CUSTOMER_ARCHIVED_MESSAGE = "This customer is archived. Restore it to continue."

/**
 * The backend's 409 "Customer is archived; restore it first". Other 409s (draft version conflicts, payment funds, ...)
 * do not match, so they keep their existing handling. Matches on the problem's code or message, never the status alone.
 */
fun Throwable.isCustomerArchivedConflict(): Boolean {
    if (this !is ApiHttpException || statusCode != 409) return false
    val problem = problem ?: return false
    if (problem.code.contains("CUSTOMER_ARCHIVED", ignoreCase = true)) return true
    val text = listOfNotNull(problem.userMessage(), problem.detail, problem.title).joinToString(" ")
    return text.contains("customer", ignoreCase = true) && text.contains("archived", ignoreCase = true)
}
