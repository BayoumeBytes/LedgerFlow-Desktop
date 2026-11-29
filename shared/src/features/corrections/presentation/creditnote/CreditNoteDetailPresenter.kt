package org.bayoumebytes.ledgerflow.features.corrections.presentation.creditnote

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.bayoumebytes.ledgerflow.core.network.newIdempotencyKey
import org.bayoumebytes.ledgerflow.features.corrections.data.CorrectionRepository
import org.bayoumebytes.ledgerflow.features.corrections.presentation.components.*

class CreditNoteDetailPresenter(private val repository: CorrectionRepository, private val id: String, private val scope: CoroutineScope) {
    private val mutableState = MutableStateFlow(CreditNoteDetailState())
    val state = mutableState.asStateFlow()
    private var request: Job? = null
    private var key = newIdempotencyKey()
    fun load() {
        if (state.value.submitting) return
        request?.cancel()
        mutableState.value = CreditNoteDetailState()
        request = scope.launch {
            try {
                val note = repository.creditNote(id)
                mutableState.value = CreditNoteDetailState(note = note, loading = false)
            } catch (e: CancellationException) { throw e } catch (e: Exception) {
                mutableState.value = CreditNoteDetailState(loading = false, error = e.correctionMessage())
            }
        }
    }
    fun confirm(action: String?) {
        val current = state.value
        val note = current.note ?: return
        if (current.submitting || current.locked || current.blocked || note.status != "DRAFT") return
        if (action != null && action !in listOf("issue", "delete")) return
        if (action == "issue" && note.reasonCode == "PRODUCT_RETURN" && !note.restock) {
            mutableState.value = current.copy(error = "Edit and save this draft to enable its stock return before issuing.")
            return
        }
        key = newIdempotencyKey()
        mutableState.value = current.copy(confirmation = action, error = null)
    }
    fun submit(onChanged: () -> Unit, onDeleted: () -> Unit) {
        val current = state.value
        val note = current.note ?: return
        val action = current.confirmation ?: return
        if (current.submitting || current.blocked || current.deleted || note.status != "DRAFT") return
        if (action == "issue" && note.reasonCode == "PRODUCT_RETURN" && !note.restock) return
        mutableState.value = current.copy(submitting = true, locked = true, error = null)
        request = scope.launch {
            try {
                if (action == "issue") repository.issue(id, note.version, key)
                else repository.deleteDraft(id, note.version)
            } catch (e: CancellationException) { throw e } catch (e: Exception) {
                val rejected = e.isDefiniteRejection()
                val blocked = e.isStaleCorrection() || (action == "delete" && !rejected)
                if (rejected) key = newIdempotencyKey()
                mutableState.value = state.value.copy(submitting = false, locked = !rejected, blocked = blocked,
                    error = if (blocked) "Credit note changed. Close and reload its details." else e.correctionMessage())
                return@launch
            }
            mutableState.value = state.value.copy(submitting = false, deleted = action == "delete", confirmation = null)
            onChanged()
            if (action == "delete") onDeleted() else { request = null; load() }
        }
    }
    fun cancel() { request?.cancel() }
}
