package org.example.ktckmp.features.invoices.presentation.edit

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.example.ktckmp.features.products.data.ProductRepository
import org.example.ktckmp.features.products.data.dto.ProductListItemDto

/** Lifetime belongs to the invoice form's coroutine scope; cancelled forms discard the selection. */
class InvoiceProductPicker(
    private val repository: ProductRepository,
    private val scope: CoroutineScope,
) {
    private val mutableState = MutableStateFlow(InvoiceProductPickerState())
    val state = mutableState.asStateFlow()
    private var request: Job? = null
    private var initialized = false

    fun ensureLoaded() {
        if (!initialized) load(1)
    }

    fun search(input: String) {
        if (input == mutableState.value.input && mutableState.value.selected == null) return
        request?.cancel()
        mutableState.value = InvoiceProductPickerState(input = input, search = input.trim())
        load(1, debounce = true)
    }

    fun select(product: ProductListItemDto) {
        mutableState.value = mutableState.value.copy(selected = product, input = product.name)
    }

    fun loadMore() {
        val current = mutableState.value
        val pagination = current.pagination ?: return
        if (current.loading || !pagination.hasNextPage || pagination.page >= 100_000) return
        load(pagination.page + 1)
    }

    fun retry() {
        if (mutableState.value.loading) return
        val current = mutableState.value
        load(if (current.pagination?.hasNextPage == true) current.pagination.page + 1 else 1)
    }

    private fun load(page: Int, debounce: Boolean = false) {
        request?.cancel()
        initialized = true
        val query = mutableState.value.search
        mutableState.value = mutableState.value.copy(loading = true, error = null)
        request = scope.launch {
            try {
                if (debounce) delay(300)
                val response = repository.getProducts(page = page, pageSize = 25, search = query)
                val previous = if (page == 1) emptyList() else mutableState.value.products
                mutableState.value = mutableState.value.copy(
                    loading = false,
                    products = (previous + response.data).distinctBy { it.id },
                    pagination = response.pagination,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                mutableState.value = mutableState.value.copy(loading = false, error = "Could not load products.")
            }
        }
    }
}
