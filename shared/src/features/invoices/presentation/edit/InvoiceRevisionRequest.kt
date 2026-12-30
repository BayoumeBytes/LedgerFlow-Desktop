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
    field("quantity", quantity?.let(::plainDecimal))
    field("unitPrice", unitPrice?.let(::money))
    if (discountPercent != null) field("discountPercent", plainDecimal(discountPercent))
    else field("fixedDiscountAmount", discountAmount?.takeIf { amount -> amount.any { it in '1'..'9' } }?.let(::money))
    field("taxPercent", taxPercent?.let(::plainDecimal))
}

/** The server pads decimals with zeros, which the form should not show and the cent arithmetic does not accept. */
private fun plainDecimal(value: String) = value.trim().let { if ('.' in it) it.trimEnd('0').trimEnd('.') else it }

/** Like [plainDecimal], but money keeps its two decimals. */
private fun money(value: String) = value.replace(Regex("(\\.[0-9]{2})0+$"), "$1")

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

private val DiscountKeys = setOf("discountPercent", "fixedDiscountAmount")

internal fun JsonObject.withoutDiscount(): JsonObject = JsonObject(this - DiscountKeys)

/**
 * One discount for the whole invoice, replacing whatever the lines had. The API only takes discounts per line, so an
 * amount is shared between them as on a new invoice. Null when the discount is not valid or exceeds the subtotal.
 */
internal fun applyInvoiceDiscount(
    lines: List<JsonObject>,
    discount: String,
    isPercent: Boolean,
    currency: String,
): List<JsonObject>? {
    val bare = lines.map { it.withoutDiscount() }
    fun List<JsonObject>.with(key: String, values: List<String?>) = zip(values) { line, value ->
        if (value == null) line else JsonObject(line + (key to JsonPrimitive(value)))
    }
    if (isPercent) {
        if (!validInvoicePercent(discount)) return null
        val percent = discount.trim().takeUnless(::isZeroPercent)
        return bare.with("discountPercent", bare.map { percent })
    }
    val priced = bare.map {
        ServerInvoiceLine("", "", plainDecimal(it.text("unitPrice")), currency, quantity = plainDecimal(it.text("quantity")))
    }
    val shares = splitFixedDiscount(priced, discount.trim(), currency) ?: return null
    return bare.with("fixedDiscountAmount", shares.map { it.fixedDiscountAmount })
}

internal fun JsonObject.withoutTax(): JsonObject = JsonObject(this - "taxPercent")

/** The tax every line shares, or blank when they differ. */
internal fun commonTax(lines: List<JsonObject>): String =
    lines.map { plainDecimal(it.text("taxPercent", "0")) }.distinct().singleOrNull().orEmpty()

/** One tax for the whole invoice, replacing whatever the lines had. Null when it is not a valid percentage. */
internal fun applyInvoiceTax(lines: List<JsonObject>, tax: String): List<JsonObject>? {
    if (!validInvoicePercent(tax)) return null
    val percent = tax.trim().takeUnless(::isZeroPercent)
    return lines.map { line ->
        val bare = line.withoutTax()
        if (percent == null) bare else JsonObject(bare + ("taxPercent" to JsonPrimitive(percent)))
    }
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
