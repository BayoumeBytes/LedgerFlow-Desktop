package org.bayoumebytes.ledgerflow.features.invoices.presentation.edit

import org.bayoumebytes.ledgerflow.core.model.validDateRange
import org.bayoumebytes.ledgerflow.core.ui.swatchArgb
import org.bayoumebytes.ledgerflow.features.invoices.data.dto.CreateInvoiceItem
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
) {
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
        val code = colorCode.trim().takeIf { variantId == null && it.isNotEmpty() }
        return CreateInvoiceItem(
            productId, quantity.trim(), percent(discountPercent), percent(taxPercent),
            unitPrice = customPrice.trim().takeIf { it.isNotEmpty() },
            variantId = variantId,
            colorCode = code,
            colorName = colorName.trim().takeIf { code != null && !savedColor && it.isNotEmpty() },
            hex = hex.trim().takeIf { code != null && !savedColor && it.isNotEmpty() },
        )
    }
}

data class CreateInvoiceState(
    val currency: String = "USD",
    val issueDate: String = Clock.System.now().toString().substringBefore('T'),
    val dueDate: String = (Clock.System.now() + 30.days).toString().substringBefore('T'),
    val notes: String = "",
    val discountPercent: String = "0",
    val taxPercent: String = "0",
    val lines: List<ServerInvoiceLine> = emptyList(),
    val saving: Boolean = false,
    val locked: Boolean = false,
    val draftSaved: Boolean = false,
    val posted: Boolean = false,
    val error: String? = null,
) {
    internal fun requestItems(): List<CreateInvoiceItem> =
        lines.map { it.copy(discountPercent = discountPercent, taxPercent = taxPercent).toRequest() }

    internal val previewTotals: InvoiceTotalsPreview?
        get() = invoiceTotalsPreview(lines.map { it.copy(discountPercent = discountPercent, taxPercent = taxPercent) }, currency)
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
        !validInvoicePercent(discountPercent) || !validInvoicePercent(taxPercent) -> "Check the invoice discount and tax percentages."
    lines.any { it.customPrice.isNotBlank() && !it.customPrice.trim().matches(Regex("[0-9]{1,12}(\\.[0-9]{1,2})?")) } -> "Enter custom prices as decimals, e.g. 12.50."
    lines.any { it.currency != currency } -> "Products must use the invoice currency."
    lines.any { it.isColorLine && it.colorCode.trim().length > 64 } -> "Color code must be 64 characters or fewer."
    lines.any { it.isColorLine && !it.savedColor && it.hex.isNotBlank() && swatchArgb(it.hex.trim()) == null } -> "Enter the swatch as #RRGGBB."
    else -> null
}
