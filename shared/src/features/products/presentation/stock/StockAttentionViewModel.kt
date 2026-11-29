package org.bayoumebytes.ledgerflow.features.products.presentation.stock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.bayoumebytes.ledgerflow.features.products.data.ProductRepository

class StockAttentionViewModel(private val repository: ProductRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(StockAttentionState())
    val state = mutableState.asStateFlow()
    private var loadJob: Job? = null

    fun loadStockAttention() {
        if (loadJob?.isActive == true) return
        mutableState.value = StockAttentionState()
        loadJob = viewModelScope.launch {
            try {
                mutableState.value = StockAttentionState(
                    loading = false,
                    products = repository.getStockAttention(),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutableState.value = StockAttentionState(
                    loading = false,
                    error = e.message ?: "Could not load products.",
                )
            }
        }
    }

    fun clear() {
        loadJob?.cancel()
        loadJob = null
        mutableState.value = StockAttentionState()
    }
}
