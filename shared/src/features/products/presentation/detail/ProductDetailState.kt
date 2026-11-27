package org.example.ktckmp.features.products.presentation.detail

import org.example.ktckmp.features.products.data.dto.ProductListItemDto
import org.example.ktckmp.features.inventory.data.dto.InventoryBalanceDto
import org.example.ktckmp.features.inventory.data.dto.InventoryMovementPageDto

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
