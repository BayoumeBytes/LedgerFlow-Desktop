package org.example.ktckmp.features.products.presentation.selection

import org.example.ktckmp.core.network.PaginationDto
import org.example.ktckmp.features.products.data.dto.ProductListItemDto

data class ProductPickerState(
    val input: String = "",
    val search: String = "",
    val products: List<ProductListItemDto> = emptyList(),
    val selected: ProductListItemDto? = null,
    val pagination: PaginationDto? = null,
    val loading: Boolean = false,
    val error: String? = null,
)
