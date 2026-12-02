package org.bayoumebytes.ledgerflow.features.corrections.presentation.creditnote

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.bayoumebytes.ledgerflow.core.network.newIdempotencyKey
import org.bayoumebytes.ledgerflow.features.corrections.data.CorrectionRepository
import org.bayoumebytes.ledgerflow.features.corrections.data.dto.*
import org.bayoumebytes.ledgerflow.features.corrections.presentation.components.*
import org.bayoumebytes.ledgerflow.features.invoices.data.InvoiceRepository
import org.bayoumebytes.ledgerflow.features.invoices.data.InvoiceListQuery
import org.bayoumebytes.ledgerflow.features.invoices.data.dto.*

class CreditNoteEditorPresenter(
    private val repository: CorrectionRepository, private val invoices: InvoiceRepository,
    private val scope: CoroutineScope, initialInvoice: InvoiceDetailDto?,
    private val existing: CreditNoteDetailDto?,
) {
    private val mutableState = MutableStateFlow(CreditNoteEditorState(
        invoice = initialInvoice,
        // The retired reason now shares the return workflow. Saving an edited legacy draft
        // upgrades it to PRODUCT_RETURN and enables the linked stock movement at issue time.
        reasonCode = existing?.reasonCode?.let { if (it == "INCORRECT_QUANTITY") "PRODUCT_RETURN" else it } ?: "PRODUCT_RETURN",
        reason = existing?.reason.orEmpty(),
        quantities = existing?.items?.associate { it.invoiceItemId to it.quantity }.orEmpty(),
    ))
    val state = mutableState.asStateFlow()
    private var key = newIdempotencyKey()
    private var listRequest: Job? = null
    private var detailRequest: Job? = null
    private var creditHistoryRequest: Job? = null
    private var submitRequest: Job? = null
    private val editable get() = !state.value.submitting && !state.value.locked && !state.value.stale && !state.value.completed
    fun start() {
        val invoice = state.value.invoice
        if (existing != null && invoice == null) selectInvoice(existing.invoiceId)
        else if (invoice != null) loadPreviouslyCredited(invoice.id)
        else loadInvoices()
    }
    fun retry() {
        val id = existing?.invoiceId
        if (id != null) selectInvoice(id)
        else state.value.invoice?.id?.let(::loadPreviouslyCredited) ?: loadInvoices()
    }
    fun search(value: String) {
        if (!editable || existing != null) return
        mutableState.value = state.value.copy(invoiceSearch = value.take(255), invoices = emptyList(), pagination = null)
        loadInvoices(debounce = true)
    }
    fun loadInvoices(more: Boolean = false, debounce: Boolean = false) {
        if (!editable || existing != null) return
        if (more && (state.value.loading || state.value.pagination?.hasNextPage != true)) return
        listRequest?.cancel()
        val page = if (more) (state.value.pagination?.page ?: 0) + 1 else 1
        val query = state.value.invoiceSearch.trim()
        mutableState.value = state.value.copy(loading = true, error = null)
        listRequest = scope.launch {
            try {
                if (debounce) delay(300)
                val response = invoices.getInvoices(page = page, pageSize = 25,
                    query = InvoiceListQuery(invoiceNumber = query, status = "ISSUED"))
                val previous = if (more) state.value.invoices else emptyList()
                mutableState.value = state.value.copy(loading = false, invoices = (previous + response.data).distinctBy { it.id }, pagination = response.pagination)
            } catch (e: CancellationException) { throw e } catch (e: Exception) {
                mutableState.value = state.value.copy(loading = false, error = e.correctionMessage())
            }
        }
    }
    fun selectInvoice(id: String) {
        if (!editable || (existing != null && existing.invoiceId != id)) return
        detailRequest?.cancel()
        creditHistoryRequest?.cancel()
        mutableState.value = state.value.copy(loadingInvoice = true, error = null, invoice = null,
            quantities = existing?.items?.associate { it.invoiceItemId to it.quantity }.orEmpty(),
            previouslyCreditedQuantities = emptyMap(), creditHistoryError = null, loadingCreditHistory = false)
        detailRequest = scope.launch {
            try {
                val invoice = invoices.getInvoiceById(id)
                check(invoice.status == "ISSUED") { "Credit notes require an issued invoice." }
                mutableState.value = state.value.copy(loadingInvoice = false, invoice = invoice, loadingCreditHistory = true)
                loadPreviouslyCredited(id)
            } catch (e: CancellationException) { throw e } catch (e: Exception) {
                mutableState.value = state.value.copy(loadingInvoice = false, error = e.correctionMessage())
            }
        }
    }
    private fun loadPreviouslyCredited(invoiceId: String) {
        creditHistoryRequest?.cancel()
        mutableState.value = state.value.copy(loadingCreditHistory = true, creditHistoryError = null)
        creditHistoryRequest = scope.launch {
            try {
                val totals = mutableMapOf<String, Long>()
                var page = 1
                var pages: Int
                do {
                    val result = repository.invoiceCreditNotes(invoiceId, page, pageSize = 100, status = "ISSUED")
                    pages = result.pagination.totalPages.coerceAtLeast(1)
                    result.data.filter { it.status == "ISSUED" }.forEach { summary ->
                        val detail = repository.creditNote(summary.id)
                        if (detail.status == "ISSUED" && detail.invoiceId == invoiceId) {
                            detail.items.forEach { item ->
                                val units = quantityUnits(item.quantity) ?: error("An issued credit note has an invalid quantity.")
                                totals[item.invoiceItemId] = (totals[item.invoiceItemId] ?: 0L) + units
                            }
                        }
                    }
                    page++
                } while (page <= pages)
                mutableState.value = state.value.copy(
                    loadingCreditHistory = false,
                    previouslyCreditedQuantities = totals.mapValues { quantityFromUnits(it.value) },
                )
            } catch (e: CancellationException) { throw e } catch (e: Exception) {
                mutableState.value = state.value.copy(loadingCreditHistory = false, creditHistoryError = e.correctionMessage())
            }
        }
    }
    fun reason(value: String) { if (editable) mutableState.value = state.value.copy(reason = value.take(1000), error = null) }
    fun reasonCode(index: Int) {
        if (editable && index in selectableCreditReasonCodes.indices) mutableState.value = state.value.copy(
            reasonCode = selectableCreditReasonCodes[index])
    }
    fun quantity(id: String, value: String) {
        if (editable) mutableState.value = state.value.copy(quantities = state.value.quantities + (id to value.take(24)), error = null)
    }
    fun save(onSaved: () -> Unit) {
        val current = state.value
        val invoice = current.invoice
        if (current.submitting || current.completed || current.stale) return
        if (current.loadingCreditHistory || current.creditHistoryError != null) {
            mutableState.value = current.copy(error = "Load issued credit note quantities before saving.")
            return
        }
        val lines = current.quantities.filterValues { it.isNotBlank() && quantityUnits(it.trim()) != 0L }
        if (current.restock && lines.values.any { value ->
            quantityUnits(value.trim())?.let { it % 1_000_000L != 0L } == true
        }) {
            mutableState.value = current.copy(error = "Stock returns require whole units.")
            return
        }
        val validLines = invoice != null && lines.isNotEmpty() && lines.size <= 100 && lines.all { (id, value) ->
            val qty = quantityUnits(value.trim())
            val original = invoice.items.find { it.id == id }?.quantity?.let(::quantityUnits)
            val credited = current.previouslyCreditedQuantities[id]?.let(::quantityUnits) ?: 0L
            val available = original?.minus(credited)
            qty != null && qty > 0 && available != null && available >= 0 && qty <= available
        }
        if (invoice == null || !validLines || current.reason.trim().length !in 3..1000) {
            mutableState.value = current.copy(error = "Choose invoice lines, enter quantities within the remaining uncredited amount and a reason of 3 to 1000 characters.")
            return
        }
        val body = CreateCreditNoteRequest(invoice.id, current.reasonCode, current.reason.trim(),
            lines.map { CreditNoteItemRequest(it.key, it.value.trim()) }, current.restock)
        mutableState.value = current.copy(submitting = true, locked = true, error = null)
        submitRequest = scope.launch {
            try {
                if (existing == null) repository.create(body, key)
                else repository.update(existing.id, UpdateCreditNoteRequest(body.invoiceId, body.reasonCode, body.reason, body.items, body.restock, existing.version))
            } catch (e: CancellationException) { throw e } catch (e: Exception) {
                val rejected = e.isDefiniteRejection()
                // A timed-out PATCH cannot be safely repeated with a now-unknown version.
                val stale = existing != null && (!rejected || e.isStaleCorrection())
                if (rejected) key = newIdempotencyKey()
                mutableState.value = state.value.copy(submitting = false, locked = !rejected, stale = stale,
                    error = e.correctionMessage())
                return@launch
            }
            mutableState.value = state.value.copy(submitting = false, completed = true)
            onSaved()
        }
    }
    fun cancel() { listRequest?.cancel(); detailRequest?.cancel(); creditHistoryRequest?.cancel(); submitRequest?.cancel() }
}
