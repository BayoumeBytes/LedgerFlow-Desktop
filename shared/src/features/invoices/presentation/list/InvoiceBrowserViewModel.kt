package org.bayoumebytes.ledgerflow.features.invoices.presentation.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.bayoumebytes.ledgerflow.features.invoices.data.InvoiceListQuery
import org.bayoumebytes.ledgerflow.features.invoices.data.InvoiceRepository

class InvoiceBrowserViewModel(private val repository: InvoiceRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(InvoiceBrowserState())
    val state = mutableState.asStateFlow()
    private var request: Job? = null
    private var initialized = false

    fun ensureLoaded() {
        if (!initialized) load(1)
    }

    fun setQuery(query: InvoiceListQuery) {
        if (query == mutableState.value.query) return
        mutableState.value = mutableState.value.copy(query = query)
        load(1, debounce = true)
    }

    fun previousPage() {
        val current = mutableState.value
        if (!current.result.loading && current.result.error == null && current.requestedPage > 1)
            load(current.requestedPage - 1)
    }

    fun nextPage() {
        val current = mutableState.value
        if (!current.result.loading && current.result.error == null &&
            current.result.pagination?.hasNextPage == true && current.requestedPage < 100_000)
            load(current.requestedPage + 1)
    }

    fun retry() = load(mutableState.value.requestedPage)

    fun refreshVisiblePage() {
        if (request?.isActive != true) load(mutableState.value.requestedPage, keepRows = true)
    }

    private fun load(page: Int, debounce: Boolean = false, keepRows: Boolean = false) {
        request?.cancel()
        initialized = true
        val query = mutableState.value.query
        val previous = mutableState.value.result
        mutableState.value = if (keepRows) InvoiceBrowserState(query, page, previous.copy(loading = true, error = null))
            else InvoiceBrowserState(query, page)
        request = viewModelScope.launch {
            try {
                if (debounce) delay(300)
                val response = repository.getInvoices(page = page, pageSize = 10, query = query)
                mutableState.value = InvoiceBrowserState(query, page, InvoiceListState(
                    invoices = response.data, pagination = response.pagination,
                ))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                mutableState.value = InvoiceBrowserState(query, page, InvoiceListState(
                    error = "Could not load invoices.",
                ))
            }
        }
    }

    fun clear() {
        request?.cancel()
        request = null
        initialized = false
        mutableState.value = InvoiceBrowserState()
    }
}
