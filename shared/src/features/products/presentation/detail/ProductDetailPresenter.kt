package org.bayoumebytes.ledgerflow.features.products.presentation.detail

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.bayoumebytes.ledgerflow.features.products.data.ProductRepository
import org.bayoumebytes.ledgerflow.features.products.data.dto.ProductListItemDto
import org.bayoumebytes.ledgerflow.features.inventory.data.InventoryRepository

class ProductDetailPresenter(
    private val products: ProductRepository, private val inventory: InventoryRepository,
    private val id: String, private val scope: CoroutineScope,
) {
    private val mutableState = MutableStateFlow(ProductDetailState())
    val state = mutableState.asStateFlow()
    private var request: Job? = null
    private var historyRequest: Job? = null
    fun load() {
        request?.cancel(); historyRequest?.cancel()
        mutableState.value = ProductDetailState()
        request = scope.launch {
            try {
                val product = products.getProductById(id)
                mutableState.update { it.copy(loading = false, product = product) }
                loadMovements(1)
                try {
                    val balance = inventory.getBalance(id)
                    mutableState.update { it.copy(balance = balance) }
                } catch (e: CancellationException) { throw e } catch (_: Exception) { mutableState.update { it.copy(balanceError = "Could not load current stock.") } }
            } catch (e: CancellationException) { throw e } catch (_: Exception) { mutableState.update { it.copy(loading = false, error = "Could not load product.") } }
        }
    }
    fun loadMovements(page: Int) {
        if (page !in 1..100_000) return
        historyRequest?.cancel()
        mutableState.update { it.copy(movementsLoading = true, movementsError = null, movementPage = page) }
        historyRequest = scope.launch {
            try {
                val records = inventory.getMovements(id, page)
                mutableState.update { it.copy(movementsLoading = false, movements = records) }
            } catch (e: CancellationException) { throw e } catch (_: Exception) { mutableState.update { it.copy(movementsLoading = false, movementsError = "Could not load stock movements.") } }
        }
    }
    /** Reloads the record and stock without clearing the dialog, after a variant or stock change. */
    fun refresh() {
        request?.cancel()
        request = scope.launch {
            try {
                val product = products.getProductById(id)
                mutableState.update { it.copy(loading = false, product = product, error = null) }
                val balance = inventory.getBalance(id)
                mutableState.update { it.copy(balance = balance, balanceError = null) }
                loadMovements(state.value.movementPage)
            } catch (e: CancellationException) { throw e } catch (_: Exception) { mutableState.update { it.copy(balanceError = "Could not load current stock.") } }
        }
    }
    fun acceptProduct(product: ProductListItemDto) { mutableState.update { it.copy(product = product, balance = it.balance?.copy(lowStockThreshold = product.lowStockThreshold, isLowStock = product.isLowStock)) } }
    fun cancel() { request?.cancel(); historyRequest?.cancel() }
}
