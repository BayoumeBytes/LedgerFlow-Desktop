package org.bayoumebytes.ledgerflow.features.products.presentation.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.bayoumebytes.ledgerflow.features.products.data.ProductRepository

class ProductsViewModel(private val repository: ProductRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(ProductsListState())
    val state = mutableState.asStateFlow()
    private var initialized = false
    private var request: Job? = null

    fun ensureLoaded() { if (!initialized) refresh() }
    fun search(value: String) { mutableState.value = mutableState.value.copy(search = value, page = 1) }
    fun category(value: String?) { mutableState.value = mutableState.value.copy(category = value, page = 1) }
    fun previousPage() { if (mutableState.value.page > 1) mutableState.value = mutableState.value.copy(page = mutableState.value.page - 1) }
    fun nextPage() { if (mutableState.value.page < mutableState.value.totalPages) mutableState.value = mutableState.value.copy(page = mutableState.value.page + 1) }

    fun refreshAfterCreate() {
        mutableState.value = mutableState.value.copy(page = 1)
        refresh()
    }

    fun refresh() {
        request?.cancel()
        initialized = true
        mutableState.value = mutableState.value.copy(loading = true, error = null)
        request = viewModelScope.launch {
            try {
                val records = repository.getAllProducts(includeArchived = true)
                val previous = mutableState.value
                val updated = previous.copy(loading = false, products = records, category = previous.category?.takeIf { selected -> records.any { it.category == selected } })
                mutableState.value = updated.copy(page = updated.page.coerceAtMost(updated.totalPages))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                mutableState.value = mutableState.value.copy(loading = false, error = "Could not load products.")
            }
        }
    }

    fun clear() { request?.cancel(); initialized = false; mutableState.value = ProductsListState() }
}
