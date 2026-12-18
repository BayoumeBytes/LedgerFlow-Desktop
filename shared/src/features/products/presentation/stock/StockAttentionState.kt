package org.bayoumebytes.ledgerflow.features.products.presentation.stock

import org.bayoumebytes.ledgerflow.features.products.data.dto.ProductListItemDto
import org.bayoumebytes.ledgerflow.features.inventory.data.dto.InventoryBalanceDto

// Start with loading so the first dashboard frame does not report an empty result before fetching.
data class StockAttentionState(
    val loading: Boolean = true,
    val products: List<ProductListItemDto> = emptyList(),
    val error: String? = null,
    /** The low colors of each color product, by product id. */
    val lowVariants: Map<String, List<InventoryBalanceDto>> = emptyMap(),
    val colorError: String? = null,
) {
    /** One line per low product, or per low color for color products. */
    val rows: List<Pair<ProductListItemDto, InventoryBalanceDto?>>
        get() = products.flatMap { product ->
            lowVariants[product.id]?.takeIf { it.isNotEmpty() }?.map { product to it } ?: listOf(product to null)
        }
}
