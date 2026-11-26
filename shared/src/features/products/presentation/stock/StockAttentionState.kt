package org.example.ktckmp.features.products.presentation.stock

import org.example.ktckmp.features.products.data.dto.ProductListItemDto

// Start with loading so the first dashboard frame does not report an empty result before fetching.
data class StockAttentionState(
    val loading: Boolean = true,
    val products: List<ProductListItemDto> = emptyList(),
    val error: String? = null,
)
