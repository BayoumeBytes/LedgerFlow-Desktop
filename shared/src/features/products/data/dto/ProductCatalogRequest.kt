package org.bayoumebytes.ledgerflow.features.products.data.dto

import kotlinx.serialization.Serializable

/** Catalog fields shared by POST and PATCH /products. Stock is adjusted separately. */
@Serializable
data class ProductCatalogRequest(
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
