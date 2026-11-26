package org.example.ktckmp.features.invoices.presentation.detail

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.example.ktckmp.features.invoices.data.InvoiceRepository

/** Dialog-scoped request state. Cancellation prevents dismissed invoices from updating a new dialog. */
class InvoiceDetailPresenter(private val repository: InvoiceRepository, private val scope: CoroutineScope) {
    private val mutableState = MutableStateFlow(InvoiceDetailState())
    val state = mutableState.asStateFlow()
    private var request: Job? = null

    fun load(id: String) {
        request?.cancel()
        mutableState.value = InvoiceDetailState()
        request = scope.launch {
            try {
                mutableState.value = InvoiceDetailState(loading = false, invoice = repository.getInvoiceById(id))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                mutableState.value = InvoiceDetailState(loading = false, error = "Could not load invoice details.")
            }
        }
    }

    fun cancel() { request?.cancel() }
}
