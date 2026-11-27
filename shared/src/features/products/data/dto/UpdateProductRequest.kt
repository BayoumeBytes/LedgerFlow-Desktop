package org.example.ktckmp.features.products.data.dto

import kotlinx.serialization.Serializable

/** Catalog-only update; stock is changed exclusively through inventory adjustments. */
@Serializable
data class UpdateProductRequest(
    val name: String,
    val unitPrice: String,
    val currency: String,
    val unit: String,
    val isActive: Boolean,
    val category: String?,
    val costPrice: String?,
    val lowStockThreshold: Long?,
    val description: String,
    val sku: String? = null,
)
