package org.bayoumebytes.ledgerflow.features.products.presentation.selection

import org.bayoumebytes.ledgerflow.core.network.PaginationDto
import org.bayoumebytes.ledgerflow.features.products.data.dto.ProductListItemDto

data class ProductPickerState(
    val input: String = "",
    val search: String = "",
    val products: List<ProductListItemDto> = emptyList(),
    val selected: ProductListItemDto? = null,
    val pagination: PaginationDto? = null,
    val loading: Boolean = false,
    val error: String? = null,
)
