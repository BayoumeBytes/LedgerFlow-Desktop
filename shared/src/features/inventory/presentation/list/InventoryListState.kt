package org.bayoumebytes.ledgerflow.features.inventory.presentation.list

import org.bayoumebytes.ledgerflow.features.products.data.dto.ProductListItemDto
import org.bayoumebytes.ledgerflow.core.network.PaginationDto

data class InventoryListState(
    val products: List<ProductListItemDto> = emptyList(),
    val pagination: PaginationDto? = null,
    val loading: Boolean = true,
    val error: String? = null,
    val search: String = "",
    val filter: Int = 0,
    val page: Int = 1,
) {
    val filtered: List<ProductListItemDto>
        get() = products.filter {
            (it.name.contains(search.trim(), true) || it.sku.orEmpty().contains(search.trim(), true)) &&
                when (filter) { 1 -> it.isActive && it.tracksStock && it.isLowStock; 2 -> !it.isActive; else -> true }
        }
    val rows: List<ProductListItemDto> get() = filtered.drop((page - 1) * 25).take(25)
    val totalPages: Int get() = ((filtered.size + 24) / 25).coerceAtLeast(1)
    val canLoadMore: Boolean get() = pagination?.hasNextPage == true && pagination.page < 100_000
}
