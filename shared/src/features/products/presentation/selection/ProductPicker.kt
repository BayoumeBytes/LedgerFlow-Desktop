package org.bayoumebytes.ledgerflow.features.products.presentation.selection

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.bayoumebytes.ledgerflow.core.network.PaginationDto
import org.bayoumebytes.ledgerflow.features.products.data.ProductRepository
import org.bayoumebytes.ledgerflow.features.products.data.dto.ProductListItemDto

/** All pages are cached per form; search is local because /products has no search parameter. */
class ProductPicker(
    private val repository: ProductRepository,
    private val scope: CoroutineScope,
    private val stockTrackedOnly: Boolean = false,
    initialProduct: ProductListItemDto? = null,
) {
    private val mutableState = MutableStateFlow(ProductPickerState(selected = initialProduct, input = initialProduct?.name.orEmpty()))
    val state = mutableState.asStateFlow()
    private var catalog: List<ProductListItemDto>? = null
    private var request: Job? = null
    private var visibleCount = 25

    fun ensureLoaded() {
        if (catalog != null || request?.isActive == true) return
        mutableState.value = mutableState.value.copy(loading = true, error = null)
        request = scope.launch {
            try {
                catalog = repository.getAllProducts().filter { it.isActive && (!stockTrackedOnly || it.tracksStock) }
                publish()
            } catch (e: CancellationException) { throw e } catch (_: Exception) { mutableState.value = mutableState.value.copy(loading = false, error = "Could not load products.") }
        }
    }

    fun search(input: String) {
        visibleCount = 25
        mutableState.value = mutableState.value.copy(input = input, search = input.trim(), selected = null)
        if (catalog == null) ensureLoaded() else publish()
    }

    fun select(product: ProductListItemDto) {
        mutableState.value = mutableState.value.copy(selected = product, input = product.name)
    }

    fun loadMore() { visibleCount += 25; publish() }
    fun retry() { ensureLoaded() }

    private fun publish() {
        val records = catalog ?: return
        val query = mutableState.value.search
        val matches = records.filter { it.name.contains(query, true) || it.sku.orEmpty().contains(query, true) }
        mutableState.value = mutableState.value.copy(
            loading = false, error = null, products = matches.take(visibleCount),
            pagination = PaginationDto(1, 25, matches.size.toLong(), (matches.size + 24) / 25, matches.size > visibleCount),
        )
    }
}
