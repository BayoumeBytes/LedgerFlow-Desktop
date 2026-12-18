package org.bayoumebytes.ledgerflow.features.inventory.data.dto

import kotlinx.serialization.Serializable
import org.bayoumebytes.ledgerflow.core.model.DecimalNumber
import org.bayoumebytes.ledgerflow.core.network.PaginationDto

@Serializable
data class InventoryBalanceDto(
    val product: InventoryProductDto,
    val quantity: DecimalNumber,
    val lowStockThreshold: DecimalNumber? = null,
    val isLowStock: Boolean = false,
    val updatedAt: String? = null,
    val companyId: String? = null,
)

@Serializable
data class InventoryProductDto(val id: String, val name: String, val sku: String? = null, val unit: String? = null, val isActive: Boolean = true)

/** GET /inventory: one row per product. */
@Serializable
data class InventoryPageDto(val data: List<InventoryBalanceDto>, val pagination: PaginationDto)

@Serializable
data class InventoryMovementPageDto(val data: List<InventoryMovementDto>, val pagination: PaginationDto)

@Serializable
data class InventoryMovementDto(
    val id: String,
    val productId: String,
    val quantityChange: DecimalNumber,
    val quantityBefore: DecimalNumber,
    val quantityAfter: DecimalNumber,
    val reason: String,
    val notes: String? = null,
    val reversalOfId: String? = null,
    val createdAt: String? = null,
)

@Serializable
data class AdjustInventoryRequest(
    val productId: String,
    val quantityChange: DecimalNumber,
    val reason: String,
    val expectedQuantity: DecimalNumber,
    val notes: String? = null,
)

@Serializable
data class InventoryAdjustmentResult(val movement: InventoryMovementDto, val message: String? = null)
