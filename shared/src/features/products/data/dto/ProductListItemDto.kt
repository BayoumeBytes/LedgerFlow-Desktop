package org.bayoumebytes.ledgerflow.features.products.data.dto

import kotlinx.serialization.Serializable
import org.bayoumebytes.ledgerflow.core.model.DecimalNumber

/** GET /products summary. Prices remain exact decimal strings in [currency]. */
@Serializable
data class ProductListItemDto(
    val id: String,
    val name: String,
    val category: String?,
    val costPrice: String?,
    val lowStockThreshold: DecimalNumber?,
    val tracksStock: Boolean,
    val quantity: DecimalNumber,
    val isLowStock: Boolean,
    val sku: String?,
    val description: String?,
    val unit: String,
    val unitPrice: String,
    val currency: String,
    val isActive: Boolean,
    val companyId: String,
    val createdAt: String,
    val updatedAt: String,
    val hasVariants: Boolean = false,
)
