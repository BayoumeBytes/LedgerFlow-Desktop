package org.bayoumebytes.ledgerflow.features.invoices.presentation.edit

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import org.bayoumebytes.ledgerflow.core.model.validDateRange
import org.bayoumebytes.ledgerflow.features.invoices.data.dto.InvoiceDetailDto
import org.bayoumebytes.ledgerflow.features.invoices.data.dto.InvoiceDetailLineDto

/** Form-only keys of a line; neither is ever sent. */
internal const val NEW_LINE = "isNew"
internal const val LINE_LABEL = "label"

/** The only item fields POST /invoices/{id}/revise is given; computed fields never reach it. */
private val RevisionItemKeys = listOf(
    "productId", "variantId", "colorCode", "colorName", "hex", "description", "unit", "quantity",
    "unitPrice", "discountPercent", "fixedDiscountAmount", "taxPercent",
)

private val Decimal = Regex("[0-9]+(\\.[0-9]+)?")

/** One form line per invoiced line, in the invoice's order. */
internal fun InvoiceDetailDto.revisionLines(): JsonArray =
    JsonArray(items.sortedBy { it.position ?: Int.MAX_VALUE }.map { it.revisionLine() })

private fun InvoiceDetailLineDto.revisionLine() = buildJsonObject {
    fun field(key: String, value: String?) {
        if (!value.isNullOrEmpty()) put(key, JsonPrimitive(value))
    }
    field("productId", productId)
    field("variantId", variantId)
    field("colorCode", colorCode)
    field("colorName", colorName)
    field("description", description)
    field("unit", unit)
    field("quantity", quantity)
    field("unitPrice", unitPrice)
    if (discountPercent != null) field("discountPercent", discountPercent)
    else field("fixedDiscountAmount", discountAmount?.takeIf { amount -> amount.any { it in '1'..'9' } })
    field("taxPercent", taxPercent)
}

/** A catalog item added or picked while revising starts at its catalog price, which is then sent as typed. */
internal fun catalogLineFields(name: String, unitPrice: String): Map<String, JsonPrimitive> =
    mapOf(LINE_LABEL to JsonPrimitive(name), "unitPrice" to JsonPrimitive(unitPrice))

internal fun revisionItem(current: JsonObject, original: JsonObject): JsonObject {
    val item = linkedMapOf<String, String>()
    RevisionItemKeys.forEach { key ->
        current.text(key).trim().takeIf { it.isNotEmpty() }?.let { item[key] = it }
    }
    // An untouched color keeps its variant; a changed or cleared code replaces it.
    val sameColor = current.text("colorCode").trim().equals(original.text("colorCode").trim(), ignoreCase = true)
    if (!sameColor) item.remove("variantId")
    if ("variantId" in item) listOf("colorCode", "colorName", "hex").forEach(item::remove)
    else if ("colorCode" !in item) listOf("colorName", "hex").forEach(item::remove)
    if ("discountPercent" in item) item.remove("fixedDiscountAmount")
    if (item["fixedDiscountAmount"]?.none { it in '1'..'9' } == true) item.remove("fixedDiscountAmount")

    val json: MutableMap<String, JsonPrimitive> = item.mapValuesTo(linkedMapOf()) { JsonPrimitive(it.value) }
    if (current.text(NEW_LINE) == "true" && "productId" !in item) {
        if ("unit" !in item) json["unit"] = JsonPrimitive(DEFAULT_NEW_ITEM_UNIT)
        json["createProduct"] = JsonPrimitive(true)
    }
    return JsonObject(json)
}

/** The request without its version. A blank due date keeps the original one; blank notes are cleared with null. */
internal fun revisionRequest(
    reason: String,
    lines: List<Pair<JsonObject, JsonObject>>,
    dueDate: String,
    notes: String,
): JsonObject = buildJsonObject {
    put("reason", JsonPrimitive(reason.trim()))
    put("items", JsonArray(lines.map { (current, original) -> revisionItem(current, original) }))
    if (dueDate.isNotBlank()) put("dueDate", JsonPrimitive(dueDate.trim()))
    put("notes", if (notes.isBlank()) JsonNull else JsonPrimitive(notes.trim()))
}

internal fun revisionError(
    lines: List<JsonObject>,
    currency: String,
    issueDate: String?,
    dueDate: String,
    notes: String,
    reason: String,
): String? {
    fun optionalDecimal(value: String) = value.isBlank() || value.trim().matches(Decimal)
    return when {
        lines.size !in 1..100 -> "An invoice needs between 1 and 100 lines."
        !lines.all { validInvoiceQuantity(it.text("quantity")) } -> "Enter a valid quantity on every line."
        !lines.all { it.text("unitPrice").trim().matches(Decimal) } -> "Enter a unit price on every line."
        lines.any { it.text(NEW_LINE) == "true" && it.text("productId").isBlank() &&
            (it.text("description").isBlank() || !validNewItemPrice(it.text("unitPrice"), currency)) } ->
            "Enter a name and a valid price for every new item."
        !lines.all { line ->
            listOf("discountPercent", "fixedDiscountAmount", "taxPercent").all { optionalDecimal(line.text(it)) }
        } -> "Enter discounts and tax as decimals."
        dueDate.isNotBlank() && !validDateRange(issueDate?.takeIf { it.isNotBlank() } ?: dueDate.trim(), dueDate.trim()) ->
            "Enter a due date on or after the issue date."
        notes.trim().length > 2000 -> "Notes must be 2000 characters or fewer."
        reason.trim().length !in 3..1000 -> "Enter a reason of 3 to 1000 characters."
        else -> null
    }
}
