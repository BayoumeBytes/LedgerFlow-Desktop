package org.bayoumebytes.ledgerflow.features.products.presentation.detail

import org.bayoumebytes.ledgerflow.features.products.data.dto.ProductListItemDto
import org.bayoumebytes.ledgerflow.features.inventory.data.dto.InventoryBalanceDto
import org.bayoumebytes.ledgerflow.features.inventory.data.dto.InventoryMovementPageDto

data class ProductDetailState(
    val loading: Boolean = true,
    val product: ProductListItemDto? = null,
    val error: String? = null,
    val balance: InventoryBalanceDto? = null,
    val balanceError: String? = null,
    val movements: InventoryMovementPageDto? = null,
    val movementsLoading: Boolean = true,
    val movementsError: String? = null,
    val movementPage: Int = 1,
)
