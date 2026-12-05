package org.bayoumebytes.ledgerflow.features.products.presentation.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.bayoumebytes.ledgerflow.core.network.ApiHttpException
import org.bayoumebytes.ledgerflow.features.products.data.ProductRepository

class ProductsViewModel(private val repository: ProductRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(ProductsListState())
    val state = mutableState.asStateFlow()
    private var initialized = false
    private var request: Job? = null

    fun ensureLoaded() { if (!initialized) refresh() }
    fun search(value: String) { mutableState.value = mutableState.value.copy(search = value, page = 1) }
    fun category(value: String?) { mutableState.value = mutableState.value.copy(category = value, page = 1) }
    fun previousPage() {
        val current = mutableState.value
        if (!current.loading && current.page > 1) mutableState.value = current.copy(page = current.page - 1)
    }

    fun nextPage() {
        val current = mutableState.value
        if (current.loading || current.error != null) return
        when {
            current.page < current.totalPages -> mutableState.value = current.copy(page = current.page + 1)
            current.canLoadMore -> loadPage(current.pagination!!.page + 1, append = true)
        }
    }

    fun refreshAfterCreate() {
        mutableState.value = mutableState.value.copy(page = 1)
        refresh()
    }

    fun refresh() {
        mutableState.value = mutableState.value.copy(page = 1)
        loadPage(1, append = false)
    }

    private fun loadPage(page: Int, append: Boolean) {
        request?.cancel()
        initialized = true
        mutableState.value = mutableState.value.copy(loading = true, error = null)
        request = viewModelScope.launch {
            try {
                val response = repository.getProducts(page = page, pageSize = 100, includeArchived = true)
                check(response.pagination.page == page) { "Unexpected product pagination." }
                val previous = mutableState.value
                val records = if (append) (previous.products + response.data).distinctBy { it.id } else response.data
                val updated = previous.copy(
                    loading = false,
                    products = records,
                    pagination = response.pagination,
                )
                mutableState.value = updated.copy(
                    page = if (append && updated.page < updated.totalPages) updated.page + 1
                    else updated.page.coerceAtMost(updated.totalPages),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                println("ProductsViewModel: failed to load products (${e::class.simpleName}): ${e.message}")
                val detail = (e as? ApiHttpException)?.problem?.detail?.takeIf { it.isNotBlank() }
                    ?: e.message?.takeIf { it.isNotBlank() }
                    ?: e::class.simpleName
                    ?: "Unknown error"
                mutableState.value = mutableState.value.copy(loading = false, error = "Could not load products: $detail")
            }
        }
    }

    fun clear() { request?.cancel(); initialized = false; mutableState.value = ProductsListState() }
}