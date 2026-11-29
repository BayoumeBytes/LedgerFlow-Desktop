package org.bayoumebytes.ledgerflow.features.inventory.presentation.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.bayoumebytes.ledgerflow.features.products.data.ProductRepository

class InventoryViewModel(private val products: ProductRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(InventoryListState())
    val state = mutableState.asStateFlow()
    private var request: Job? = null
    private var initialized = false

    fun ensureLoaded() { if (!initialized) refresh() }
    fun search(value: String) { mutableState.value = mutableState.value.copy(search = value, page = 1) }
    fun filter(value: Int) { mutableState.value = mutableState.value.copy(filter = value, page = 1) }
    fun previousPage() { if (mutableState.value.page > 1) mutableState.value = mutableState.value.copy(page = mutableState.value.page - 1) }
    fun nextPage() { if (mutableState.value.page < mutableState.value.totalPages) mutableState.value = mutableState.value.copy(page = mutableState.value.page + 1) }

    fun refresh() {
        request?.cancel()
        initialized = true
        mutableState.value = mutableState.value.copy(loading = true, error = null)
        request = viewModelScope.launch {
            try {
                val records = products.getAllProducts(includeArchived = true)
                val updated = mutableState.value.copy(loading = false, products = records)
                mutableState.value = updated.copy(page = updated.page.coerceAtMost(updated.totalPages))
            } catch (e: CancellationException) { throw e } catch (_: Exception) { mutableState.value = mutableState.value.copy(loading = false, error = "Could not load inventory.") }
        }
    }

    fun clear() { request?.cancel(); initialized = false; mutableState.value = InventoryListState() }
}
