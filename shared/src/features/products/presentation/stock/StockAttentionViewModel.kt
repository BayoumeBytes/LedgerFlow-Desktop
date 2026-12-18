package org.bayoumebytes.ledgerflow.features.products.presentation.stock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.bayoumebytes.ledgerflow.core.network.ApiHttpException
import org.bayoumebytes.ledgerflow.core.network.serverMessage
import org.bayoumebytes.ledgerflow.features.inventory.data.InventoryRepository
import org.bayoumebytes.ledgerflow.features.products.data.ProductRepository

class StockAttentionViewModel(private val repository: ProductRepository, private val inventory: InventoryRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(StockAttentionState())
    val state = mutableState.asStateFlow()
    private var loadJob: Job? = null

    fun loadStockAttention() {
        if (loadJob?.isActive == true) return
        mutableState.value = StockAttentionState()
        loadJob = viewModelScope.launch {
            try {
                val products = repository.getStockAttention()
                var colorError: String? = null
                val lowVariants = if (products.none { it.hasVariants }) emptyMap() else try {
                    inventory.getAllBalances().filter { it.variant != null && it.isLowStock }.groupBy { it.product.id }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    colorError = e.serverMessage("Could not load color stock.")
                    emptyMap()
                }
                mutableState.value = StockAttentionState(loading = false, products = products, lowVariants = lowVariants, colorError = colorError)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                println("StockAttentionViewModel: failed to load stock attention (${e::class.simpleName}): ${e.message}")
                val msg = (e as? ApiHttpException)?.problem?.detail?.takeIf { it.isNotBlank() }
                    ?: e.message?.takeIf { it.isNotBlank() }
                    ?: e::class.simpleName
                    ?: "Unknown error"
                mutableState.value = StockAttentionState(
                    loading = false,
                    error = "Could not load products: " + msg,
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