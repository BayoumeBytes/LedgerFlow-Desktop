package org.bayoumebytes.ledgerflow.features.invoices.presentation.detail

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.bayoumebytes.ledgerflow.features.corrections.data.CorrectionRepository
import org.bayoumebytes.ledgerflow.features.corrections.presentation.components.quantityFromUnits
import org.bayoumebytes.ledgerflow.features.corrections.presentation.components.quantityUnits

/** History loads independently: a failed history request must not hide the invoice. */
class InvoiceCreditNotesPresenter(
    private val repository: CorrectionRepository,
    private val invoiceId: String,
    private val scope: CoroutineScope,
) {
    private val mutableState = MutableStateFlow(InvoiceCreditNotesState())
    val state = mutableState.asStateFlow()
    private var request: Job? = null
    private var creditedQuantityCache: Map<String, String>? = null

    fun load(page: Int = 1, refreshQuantities: Boolean = page == 1) {
        if (page !in 1..100_000) return
        if (refreshQuantities) creditedQuantityCache = null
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
                val cachedQuantities = creditedQuantityCache
                mutableState.value = InvoiceCreditNotesState(
                    records = result, page = page, loading = false,
                    creditedQuantities = cachedQuantities.orEmpty(), quantityLoading = cachedQuantities == null,
                )
                if (cachedQuantities != null) return@launch
                try {
                    val totals = mutableMapOf<String, Long>()
                    var quantityPage = 1
                    var quantityPages: Int
                    do {
                        val issued = repository.invoiceCreditNotes(invoiceId, quantityPage, pageSize = 100, status = "ISSUED")
                        quantityPages = issued.pagination.totalPages.coerceAtLeast(1)
                        issued.data.filter { it.status == "ISSUED" }.forEach { summary ->
                            val detail = repository.creditNote(summary.id)
                            if (detail.status == "ISSUED" && detail.invoiceId == invoiceId) {
                                detail.items.forEach { item ->
                                    val units = quantityUnits(item.quantity) ?: error("An issued credit note has an invalid quantity.")
                                    totals[item.invoiceItemId] = (totals[item.invoiceItemId] ?: 0L) + units
                                }
                            }
                        }
                        quantityPage++
                    } while (quantityPage <= quantityPages)
                    creditedQuantityCache = totals.mapValues { quantityFromUnits(it.value) }
                    mutableState.value = state.value.copy(
                        quantityLoading = false,
                        creditedQuantities = requireNotNull(creditedQuantityCache),
                    )
                } catch (e: CancellationException) { throw e } catch (_: Exception) {
                    mutableState.value = state.value.copy(quantityLoading = false, quantityError = "Could not load credited item quantities.")
                }
            } catch (e: CancellationException) { throw e } catch (_: Exception) {
                ensureActive()
                mutableState.value = InvoiceCreditNotesState(page = page, loading = false, error = "Could not load invoice credit notes.")
            }
        }
    }
    fun retry() = load(state.value.page, refreshQuantities = true)
    fun previous() { if (!state.value.loading && state.value.page > 1) load(state.value.page - 1, refreshQuantities = false) }
    fun next() { if (!state.value.loading && state.value.records?.pagination?.hasNextPage == true) load(state.value.page + 1, refreshQuantities = false) }
    fun cancel() { request?.cancel() }
}
