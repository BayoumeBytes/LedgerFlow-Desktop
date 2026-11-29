package org.bayoumebytes.ledgerflow.features.invoices.presentation.list

import org.bayoumebytes.ledgerflow.features.invoices.data.InvoiceRepository
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job

class InvoiceListViewModel(private val api: InvoiceRepository) : ViewModel() {

    private val _state = MutableStateFlow(InvoiceListState())
    val state = _state.asStateFlow()
    private var request: Job? = null
    fun clear() { request?.cancel(); request = null; _state.value = InvoiceListState() }

    fun loadInvoices() {
        if (_state.value.loading) return;
        _state.value = _state.value.copy(
            loading = true,
            error = null
        )

        request = viewModelScope.launch {
            try {
                val page = api.getInvoices(page = 1, pageSize = 5, sort = "-issueDate")
                _state.value = InvoiceListState(
                    invoices = page.data,
                    pagination = page.pagination,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (e is CancellationException) {
                    ensureActive()
                }
                _state.value = _state.value.copy(
                    loading = false,
                    error = e.message ?: "Could not load invoices.",
                )
            }
        }
    }
}
