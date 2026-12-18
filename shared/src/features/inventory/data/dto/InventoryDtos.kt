package org.bayoumebytes.ledgerflow.features.inventory.data.dto

import kotlinx.serialization.Serializable
import org.bayoumebytes.ledgerflow.core.model.DecimalNumber
import org.bayoumebytes.ledgerflow.core.network.PaginationDto
import org.bayoumebytes.ledgerflow.features.products.data.dto.VariantColorDto

@Serializable
data class InventoryBalanceDto(
    val product: InventoryProductDto,
    val quantity: DecimalNumber,
    val lowStockThreshold: DecimalNumber? = null,
    val isLowStock: Boolean = false,
    val updatedAt: String? = null,
    val companyId: String? = null,
    /** Set on a per-variant row. */
    val variant: InventoryVariantDto? = null,
    /** Set on the grouped balance of a product with variants: [quantity] is then the total. */
    val variants: List<InventoryBalanceDto>? = null,
)

@Serializable
data class InventoryVariantDto(
    val id: String,
    val color: VariantColorDto,
    val sku: String? = null,
    val lowStockThreshold: DecimalNumber? = null,
    val isActive: Boolean = true,
)

@Serializable
data class InventoryProductDto(val id: String, val name: String, val sku: String? = null, val unit: String? = null, val isActive: Boolean = true)

/** GET /inventory: one row per variant for color products, one per product otherwise. */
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
    val variantId: String? = null,
)

@Serializable
data class AdjustInventoryRequest(
    val productId: String,
    val quantityChange: DecimalNumber,
    val reason: String,
    val expectedQuantity: DecimalNumber,
    val notes: String? = null,
    val variantId: String? = null,
)

@Serializable
data class InventoryAdjustmentResult(val movement: InventoryMovementDto, val message: String? = null)
