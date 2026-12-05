package org.bayoumebytes.ledgerflow.features.products.data.dto

import kotlinx.serialization.Serializable

/** GET /products summary. Prices remain exact decimal strings in [currency]. */
@Serializable
data class ProductListItemDto(
    val id: String,
    val name: String,
    val category: String?,
    val costPrice: String?,
    val lowStockThreshold: Long?,
    val tracksStock: Boolean,
    val quantity: Double,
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
)
