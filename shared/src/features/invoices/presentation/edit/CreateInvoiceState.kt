package org.bayoumebytes.ledgerflow.features.invoices.presentation.edit

import org.bayoumebytes.ledgerflow.core.model.validDateRange
import org.bayoumebytes.ledgerflow.core.ui.swatchArgb
import org.bayoumebytes.ledgerflow.features.invoices.data.dto.CreateInvoiceItem
import org.bayoumebytes.ledgerflow.features.payments.presentation.paymentUnits
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days

data class ServerInvoiceLine(
    val productId: String,
    val name: String,
    val unitPrice: String,
    val currency: String,
    val quantity: String = "1",
    val discountPercent: String = "0",
    val taxPercent: String = "0",
    /** This line's share of a fixed invoice discount, in the invoice currency. */
    val fixedDiscountAmount: String? = null,
    val hasVariants: Boolean = false,
    val colorCode: String = "",
    val colorName: String = "",
    val hex: String = "",
    /** True when the code was picked from the saved colors, which already have a name and swatch. */
    val savedColor: Boolean = false,
    /** Only set for a line loaded from an existing draft; new lines name their color by code. */
    val variantId: String? = null,
    /** Identifies the form line: a product can appear once per color. */
    val key: String = productId,
    /** Optional per-line price override; blank means the server applies the product's or color's price. */
    val customPrice: String = "",
    /** A line for an item that is not in the catalog yet; the server creates it when the invoice is issued. */
    val newItem: Boolean = false,
    /** Unit of a new item. */
    val unit: String = DEFAULT_NEW_ITEM_UNIT,
) {
    /** Catalog lines of one product share a panel; every new item has its own. */
    val groupId: String get() = if (newItem) key else productId

    /** The price shown in totals: the override when entered, else the product price. */
    val effectivePrice: String get() = customPrice.trim().ifEmpty { unitPrice }

    /** Color is an optional label on any product line. */
    val isColorLine: Boolean get() = variantId != null || colorCode.isNotBlank()

    /**
     * No unitPrice is sent unless a custom price is entered, so the server applies the product's or variant's price. Zero percentages are
     * left out too: the server refuses any percentage from a MEMBER, even zero.
     */
    fun toRequest(): CreateInvoiceItem {
        fun percent(value: String) = value.trim().takeUnless(::isZeroPercent)
        if (newItem) return CreateInvoiceItem(
            quantity = quantity.trim(), discountPercent = percent(discountPercent), taxPercent = percent(taxPercent),
            description = name.trim(), unit = unit.trim(), unitPrice = customPrice.trim(), createProduct = true,
            fixedDiscountAmount = fixedDiscountAmount,
        )
        val code = colorCode.trim().takeIf { variantId == null && it.isNotEmpty() }
        return CreateInvoiceItem(
            productId, quantity.trim(), percent(discountPercent), percent(taxPercent),
            unitPrice = customPrice.trim().takeIf { it.isNotEmpty() },
            fixedDiscountAmount = fixedDiscountAmount,
            variantId = variantId,
            colorCode = code,
            colorName = colorName.trim().takeIf { code != null && !savedColor && it.isNotEmpty() },
            hex = hex.trim().takeIf { code != null && !savedColor && it.isNotEmpty() },
        )
    }
}

const val DEFAULT_NEW_ITEM_UNIT = "piece"

data class CreateInvoiceState(
    val currency: String = "USD",
    val issueDate: String = Clock.System.now().toString().substringBefore('T'),
    val dueDate: String = (Clock.System.now() + 30.days).toString().substringBefore('T'),
    val notes: String = "",
    /** A fixed amount in [currency], or a percentage when [discountIsPercent]. */
    val discount: String = "0",
    val discountIsPercent: Boolean = false,
    val taxPercent: String = "0",
    val lines: List<ServerInvoiceLine> = emptyList(),
    val saving: Boolean = false,
    val locked: Boolean = false,
    val draftSaved: Boolean = false,
    val posted: Boolean = false,
    val error: String? = null,
    /** The issue was refused because a new item's price does not fit a catalog price. */
    val priceConflict: Boolean = false,
) {
    internal fun requestItems(): List<CreateInvoiceItem> =
        checkNotNull(discountedLines()) { "Invalid invoice discount." }.map { it.toRequest() }

    internal val previewTotals: InvoiceTotalsPreview?
        get() = discountedLines()?.let { invoiceTotalsPreview(it, currency) }

    /**
     * The lines with the invoice discount and tax applied, or null when the fixed discount cannot be applied.
     * A new item is priced in the invoice currency, so it follows a currency change.
     */
    private fun discountedLines(): List<ServerInvoiceLine>? {
        val priced = lines.map {
            it.copy(taxPercent = taxPercent, currency = if (it.newItem) currency else it.currency)
        }
        return if (discountIsPercent) priced.map { it.copy(discountPercent = discount) }
        else splitFixedDiscount(priced, discount, currency)
    }
}

/** Validate decimal text without floating-point conversion or financial calculations. */
internal fun validInvoiceQuantity(value: String): Boolean =
    value.trim().matches(Regex("[0-9]{1,9}(\\.[0-9]{1,6})?")) && value.any { it in '1'..'9' }

internal fun validInvoicePercent(value: String): Boolean {
    val text = value.trim()
    if (!text.matches(Regex("[0-9]{1,3}(\\.[0-9]{1,2})?"))) return false
    val whole = text.substringBefore('.').toInt()
    return whole < 100 || whole == 100 && text.substringAfter('.', "").all { it == '0' }
}

internal fun CreateInvoiceState.validationError(customerSelected: Boolean): String? = when {
    !customerSelected -> "Select a customer."
    lines.isEmpty() -> "Add at least one product."
    !validDateRange(issueDate, dueDate) -> "Enter a valid date range."
    notes.length > 2000 -> "Notes must be 2000 characters or fewer."
    discountIsPercent && !validInvoicePercent(discount) || !validInvoicePercent(taxPercent) -> "Check the invoice discount and tax percentages."
    lines.any { it.customPrice.isNotBlank() && !it.customPrice.trim().matches(Regex("[0-9]{1,12}(\\.[0-9]{1,2})?")) } -> "Enter custom prices as decimals, e.g. 12.50."
    lines.any { it.newItem && it.name.isBlank() } -> "Enter a name for every new item."
    lines.any { it.newItem && it.name.trim().length > 255 } -> "Item names must be 255 characters or fewer."
    lines.any { it.newItem && it.unit.isBlank() } -> "Enter a unit for every new item."
    lines.any { it.newItem && it.unit.trim().length > 255 } -> "Units must be 255 characters or fewer."
    lines.any { it.newItem && !validNewItemPrice(it.customPrice, currency) } ->
        if (currency == "LBP") "Enter the price of every new item as a whole number of LBP."
        else "Enter the price of every new item with at most 2 decimals, e.g. 12.50."
    lines.any { !it.newItem && it.currency != currency } -> "Products must use the invoice currency."
    lines.any { it.isColorLine && it.colorCode.trim().length > 64 } -> "Color code must be 64 characters or fewer."
    lines.any { it.isColorLine && !it.savedColor && it.hex.isNotBlank() && swatchArgb(it.hex.trim()) == null } -> "Enter the swatch as #RRGGBB."
    !discountIsPercent && previewTotals == null && paymentUnits(discount, currency) != 0L ->
        "Enter a discount amount no greater than the subtotal."
    else -> null
}

/** The catalog price rule: up to 2 decimals for USD, whole numbers for LBP. The server refuses to create a product otherwise. */
internal fun validNewItemPrice(value: String, currency: String): Boolean = paymentUnits(value, currency) != null
