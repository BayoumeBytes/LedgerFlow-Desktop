package org.bayoumebytes.ledgerflow.features.invoices.presentation.edit

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

internal fun JsonObject.text(key: String, default: String = "") = (get(key) as? JsonPrimitive)?.contentOrNull ?: default

internal fun isZeroPercent(value: String) = value.trim().matches(Regex("0+(\\.0+)?"))

/** A loaded line of a product sold per color. */
internal fun JsonObject.isColorLine() = text("variantId").isNotEmpty() || text("colorCode").isNotEmpty()

/**
 * The PATCH form of one draft line. An untouched color keeps its variantId; a new or edited code is sent as
 * colorCode (with optional name and swatch) instead; a cleared code removes the color. A line that has or
 * had a color carries no unitPrice.
 */
internal fun draftRequestItem(current: JsonObject, original: JsonObject): JsonObject {
    if (current.text("productId").isBlank()) return newItemDraftRequest(current)
    val item = current.toMutableMap()
    listOf("discountPercent", "taxPercent").forEach { key ->
        if (isZeroPercent(current.text(key))) item.remove(key)
    }
    if (original.isColorLine() || current.text("colorCode").isNotBlank()) {
        item.remove("unitPrice")
        val code = current.text("colorCode").trim()
        val variantId = original.text("variantId")
        listOf("variantId", "colorCode", "colorName", "hex").forEach(item::remove)
        if (variantId.isNotEmpty() && code.equals(original.text("colorCode").trim(), ignoreCase = true)) {
            item["variantId"] = JsonPrimitive(variantId)
        } else if (code.isNotEmpty()) {
            item["colorCode"] = JsonPrimitive(code)
            listOf("colorName", "hex").forEach { key ->
                current.text(key).trim().takeIf { it.isNotEmpty() }?.let { item[key] = JsonPrimitive(it) }
            }
        }
    }
    return JsonObject(item)
}

/**
 * A line without a product is a new item, whether it was just typed or loaded from a draft (the invoice read does not say it was
 * flagged). It is sent as a manual line with createProduct = true (a real boolean) and never with a product, variant or color.
 */
internal fun newItemDraftRequest(current: JsonObject): JsonObject {
    val item = current.toMutableMap()
    listOf("productId", "variantId", "colorCode", "colorName", "hex").forEach(item::remove)
    listOf("discountPercent", "taxPercent").forEach { key -> if (isZeroPercent(current.text(key))) item.remove(key) }
    listOf("description", "unit", "unitPrice", "quantity").forEach { key ->
        item[key] = JsonPrimitive(current.text(key).trim())
    }
    if (item.getValue("unit").let { (it as JsonPrimitive).content.isEmpty() }) item["unit"] = JsonPrimitive(DEFAULT_NEW_ITEM_UNIT)
    item["createProduct"] = JsonPrimitive(true)
    return JsonObject(item)
}
