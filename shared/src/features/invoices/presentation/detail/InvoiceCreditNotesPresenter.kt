package org.bayoumebytes.ledgerflow.features.invoices.presentation.detail

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.bayoumebytes.ledgerflow.features.corrections.data.CorrectionRepository

/** History loads independently: a failed history request must not hide the invoice. */
class InvoiceCreditNotesPresenter(
    private val repository: CorrectionRepository,
    private val invoiceId: String,
    private val scope: CoroutineScope,
) {
    private val mutableState = MutableStateFlow(InvoiceCreditNotesState())
    val state = mutableState.asStateFlow()
    private var request: Job? = null

    fun load(page: Int = 1) {
        if (page !in 1..100_000) return
        request?.cancel()
        mutableState.value = InvoiceCreditNotesState(page = page)
        request = scope.launch {
            try {
                val result = repository.invoiceCreditNotes(invoiceId, page)
                ensureActive()
                if (page > 1 && result.pagination.totalPages < page) {
                    request = null
                    load(result.pagination.totalPages.coerceAtLeast(1))
                    return@launch
                }
                mutableState.value = InvoiceCreditNotesState(records = result, page = page, loading = false)
            } catch (e: CancellationException) { throw e } catch (_: Exception) {
                ensureActive()
                mutableState.value = InvoiceCreditNotesState(page = page, loading = false, error = "Could not load invoice credit notes.")
            }
        }
    }
    fun retry() = load(state.value.page)
    fun previous() { if (!state.value.loading && state.value.page > 1) load(state.value.page - 1) }
    fun next() { if (!state.value.loading && state.value.records?.pagination?.hasNextPage == true) load(state.value.page + 1) }
    fun cancel() { request?.cancel() }
}
