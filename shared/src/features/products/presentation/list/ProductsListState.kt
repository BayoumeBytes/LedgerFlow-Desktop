package org.bayoumebytes.ledgerflow.features.products.presentation.list

import org.bayoumebytes.ledgerflow.features.products.data.dto.ProductListItemDto
import org.bayoumebytes.ledgerflow.core.network.PaginationDto

data class ProductsListState(
    val products: List<ProductListItemDto> = emptyList(),
    val pagination: PaginationDto? = null,
    val loading: Boolean = true,
    val error: String? = null,
    val search: String = "",
    val category: String? = null,
    val page: Int = 1,
) {
    val categories: List<String> get() = products.mapNotNull { it.category?.takeIf { name -> name.isNotBlank() } }.distinct().sorted()
    val filtered: List<ProductListItemDto>
        get() = products.filter {
            (it.name.contains(search.trim(), true) || it.sku.orEmpty().contains(search.trim(), true)) && (category == null || it.category == category)
        }
    val rows: List<ProductListItemDto> get() = filtered.drop((page - 1) * 25).take(25)
    val totalPages: Int get() = ((filtered.size + 24) / 25).coerceAtLeast(1)
    val canLoadMore: Boolean get() = pagination?.hasNextPage == true && pagination.page < 100_000
}
