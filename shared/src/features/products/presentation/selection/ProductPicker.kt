package org.bayoumebytes.ledgerflow.features.products.presentation.selection

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.bayoumebytes.ledgerflow.core.network.ApiHttpException
import org.bayoumebytes.ledgerflow.core.network.PaginationDto
import org.bayoumebytes.ledgerflow.features.products.data.ProductRepository
import org.bayoumebytes.ledgerflow.features.products.data.dto.ProductListItemDto

/** Pages are loaded on demand; search is local because /products has no search parameter. */
class ProductPicker(
    private val repository: ProductRepository,
    private val scope: CoroutineScope,
    private val stockTrackedOnly: Boolean = false,
    initialProduct: ProductListItemDto? = null,
) {
    private val mutableState = MutableStateFlow(ProductPickerState(selected = initialProduct, input = initialProduct?.name.orEmpty()))
    val state = mutableState.asStateFlow()
    private var catalog: List<ProductListItemDto>? = null
    private var pagination: PaginationDto? = null
    private var request: Job? = null

    fun ensureLoaded() {
        if (catalog != null || request?.isActive == true) return
        loadPage(1)
    }

    fun search(input: String) {
        mutableState.value = mutableState.value.copy(input = input, search = input.trim(), selected = null)
        if (catalog == null) ensureLoaded() else publish()
    }

    fun select(product: ProductListItemDto) {
        mutableState.value = mutableState.value.copy(selected = product, input = product.name)
    }

    fun loadMore() {
        val current = pagination ?: return
        if (mutableState.value.loading || !current.hasNextPage || current.page >= 100_000) return
        loadPage(current.page + 1)
    }

    fun retry() {
        if (mutableState.value.loading) return
        loadPage((pagination?.page ?: 0) + 1)
    }

    private fun loadPage(page: Int) {
        mutableState.value = mutableState.value.copy(loading = true, error = null)
        request = scope.launch {
            try {
                val response = repository.getProducts(page = page, pageSize = 25)
                check(response.pagination.page == page) { "Unexpected product pagination." }
                val previous = if (page == 1) emptyList() else catalog.orEmpty()
                catalog = (previous + response.data)
                    .filter { it.isActive && (!stockTrackedOnly || it.tracksStock) }
                    .distinctBy { it.id }
                pagination = response.pagination
                publish()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                println("ProductPicker: failed to load products (${e::class.simpleName}): ${e.message}")
                val detail = (e as? ApiHttpException)?.problem?.detail?.takeIf { it.isNotBlank() }
                    ?: e.message?.takeIf { it.isNotBlank() }
                    ?: e::class.simpleName
                    ?: "Unknown error"
                mutableState.value = mutableState.value.copy(loading = false, error = "Could not load products: $detail")
            }
        }
    }

    private fun publish() {
        val records = catalog ?: return
        val query = mutableState.value.search
        val matches = records.filter { it.name.contains(query, true) || it.sku.orEmpty().contains(query, true) }
        mutableState.value = mutableState.value.copy(
            loading = false, error = null, products = matches, pagination = pagination,
        )
    }
}