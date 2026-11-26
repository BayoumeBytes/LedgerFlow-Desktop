package org.example.ktckmp.features.invoices

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch


data class InvoiceUiState(
    val loading: Boolean = false,
    val invoices: List<InvoiceDto> = emptyList(),
    val error: String? = null
)

class InvoiceViewModel(private val api: InvoiceApi) : ViewModel() {

    private val _state = MutableStateFlow(InvoiceUiState())
    val state = _state.asStateFlow()

    fun loadInvoices() {
        if (_state.value.loading) return;
        _state.value = _state.value.copy(
            loading = true,
            error = null
        )

        viewModelScope.launch {
            try {
                _state.value = InvoiceUiState(invoices = api.getInvoices())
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