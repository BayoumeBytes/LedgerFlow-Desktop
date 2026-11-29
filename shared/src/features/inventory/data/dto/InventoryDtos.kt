package org.bayoumebytes.ledgerflow.features.inventory.data.dto

import kotlinx.serialization.Serializable
import org.bayoumebytes.ledgerflow.core.network.PaginationDto

@Serializable
data class InventoryBalanceDto(
    val product: InventoryProductDto,
    val quantity: Long,
    val lowStockThreshold: Long? = null,
    val isLowStock: Boolean = false,
    val updatedAt: String? = null,
)

@Serializable
data class InventoryProductDto(val id: String, val name: String, val sku: String? = null, val unit: String? = null, val isActive: Boolean = true)

@Serializable
data class InventoryMovementPageDto(val data: List<InventoryMovementDto>, val pagination: PaginationDto)

@Serializable
data class InventoryMovementDto(
    val id: String,
    val productId: String,
    val quantityChange: Long,
    val quantityBefore: Long,
    val quantityAfter: Long,
    val reason: String,
    val notes: String? = null,
    val reversalOfId: String? = null,
    val createdAt: String? = null,
)

@Serializable
data class AdjustInventoryRequest(
    val productId: String,
    val quantityChange: Long,
    val reason: String,
    val expectedQuantity: Long,
    val notes: String? = null,
)

@Serializable
data class InventoryAdjustmentResult(val movement: InventoryMovementDto, val message: String? = null)
