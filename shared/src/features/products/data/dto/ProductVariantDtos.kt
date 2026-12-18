package org.bayoumebytes.ledgerflow.features.products.data.dto

import kotlinx.serialization.Serializable
import org.bayoumebytes.ledgerflow.core.model.DecimalNumber
import org.bayoumebytes.ledgerflow.core.network.PaginationDto

@Serializable
data class VariantColorDto(
    val id: String,
    val code: String,
    val name: String,
    val hex: String? = null,
    val isActive: Boolean = true,
)

@Serializable
data class ProductVariantDto(
    val id: String,
    val productId: String,
    val color: VariantColorDto,
    val unitPrice: String,
    val quantity: DecimalNumber,
    val isActive: Boolean,
    val sku: String? = null,
    val costPrice: String? = null,
    val lowStockThreshold: DecimalNumber? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null,
)

@Serializable
data class VariantPageDto(val data: List<ProductVariantDto>, val pagination: PaginationDto)

/** One row of POST /products/{id}/variants/bulk: exactly one of [colorId] or [colorCode]. */
@Serializable
data class NewVariantRow(
    val colorId: String? = null,
    val colorCode: String? = null,
    val colorName: String? = null,
    val unitPrice: String? = null,
    val costPrice: String? = null,
    val openingQuantity: DecimalNumber? = null,
) {
    init {
        require((colorId == null) != (colorCode == null)) { "Send exactly one of colorId or colorCode." }
    }
}

@Serializable
data class VariantDuplicateDto(
    val row: Int,
    val code: String,
    val colorId: String? = null,
    val variantId: String? = null,
    val isActive: Boolean = true,
)

@Serializable
data class VariantRequestDuplicateDto(val row: Int, val code: String, val mergedIntoRow: Int, val colorId: String? = null)

@Serializable
data class VariantBulkResult(
    val created: Int,
    val duplicates: List<VariantDuplicateDto> = emptyList(),
    val duplicatesInRequest: List<VariantRequestDuplicateDto> = emptyList(),
    val variants: List<ProductVariantDto> = emptyList(),
)
