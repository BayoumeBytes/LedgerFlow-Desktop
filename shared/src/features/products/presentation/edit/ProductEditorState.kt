package org.bayoumebytes.ledgerflow.features.products.presentation.edit

import org.bayoumebytes.ledgerflow.features.products.data.dto.ProductListItemDto
import org.bayoumebytes.ledgerflow.features.products.data.dto.ProductCatalogRequest

data class ProductEditorState(
    val name: String, val sku: String, val category: String, val unit: String,
    val price: String, val currency: String, val cost: String, val threshold: String,
    val description: String, val active: Boolean, val hadSku: Boolean,
    val saving: Boolean = false, val locked: Boolean = false, val error: String? = null,
) {
    fun validationError(): String? = when {
        name.isBlank() || name.length > 255 || unit.isBlank() || unit.length > 255 || sku.length > 255 || category.length > 100 -> "Check product name, SKU, category and unit."
        hadSku && sku.isBlank() -> "An existing SKU cannot be cleared."
        currency !in listOf("USD", "LBP") || !validCatalogPrice(price) || cost.isNotBlank() && !validCatalogPrice(cost) -> "Enter valid non-negative catalog prices."
        threshold.isNotBlank() && (threshold.toLongOrNull() == null || threshold.toLong() !in 0..9_007_199_254_740_991L) -> "Enter a non-negative whole threshold or leave it blank."
        else -> null
    }
    fun toRequest() = ProductCatalogRequest(
        name.trim(), price.trim(), currency, unit.trim(), active,
        category.trim().takeIf { it.isNotEmpty() }, cost.trim().takeIf { it.isNotEmpty() }, threshold.toLongOrNull(),
        description.trim(), sku.trim().takeIf { it.isNotEmpty() },
    )
}

internal fun ProductListItemDto.toEditorState() = ProductEditorState(
    name, sku.orEmpty(), category.orEmpty(), unit, unitPrice, currency, costPrice.orEmpty(),
    lowStockThreshold?.toString().orEmpty(), description.orEmpty(), isActive, !sku.isNullOrBlank(),
)

private fun validCatalogPrice(value: String) = value.trim().matches(Regex("""[0-9]{1,16}(\.[0-9]{1,2})?"""))

internal fun newProductEditorState() = ProductEditorState(
    name = "", sku = "", category = "", unit = "piece", price = "", currency = "USD",
    cost = "", threshold = "", description = "", active = true, hadSku = false,
)
