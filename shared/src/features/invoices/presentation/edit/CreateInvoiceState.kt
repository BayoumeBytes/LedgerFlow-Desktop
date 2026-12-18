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
    /** Only set for a line loaded from an existing draft; new lines name their color by code. */
    val variantId: String? = null,
    /** Identifies the form line: a color product can appear once per color. */
    val key: String = productId,
) {
    val isColorLine: Boolean get() = hasVariants || variantId != null

    /** Color lines send no unitPrice, so the server applies the variant's price. */
    fun toRequest(omitZeroPercents: Boolean = false): CreateInvoiceItem {
        fun percent(value: String) = value.trim().takeUnless { omitZeroPercents && isZeroPercent(it) }
        val code = colorCode.trim().takeIf { isColorLine && variantId == null && it.isNotEmpty() }
        return CreateInvoiceItem(
            productId, quantity.trim(), percent(discountPercent), percent(taxPercent),
            variantId = variantId,
            colorCode = code,
            colorName = colorName.trim().takeIf { code != null && it.isNotEmpty() },
            hex = hex.trim().takeIf { code != null && it.isNotEmpty() },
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
    /**
     * The server refuses any percentage from a MEMBER, even zero. Invoices with color lines omit zeros
     * so members can use them; other invoices are sent as before.
     */
    internal fun requestItems(): List<CreateInvoiceItem> {
        val omitZeros = lines.any { it.isColorLine }
        return lines.map { it.copy(discountPercent = discountPercent, taxPercent = taxPercent).toRequest(omitZeros) }
    }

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
    lines.any { it.currency != currency } -> "Products must use the invoice currency."
    lines.any { it.isColorLine && it.variantId == null && it.colorCode.isBlank() } -> "Enter a color code for every color product."
    lines.any { it.isColorLine && it.colorCode.trim().length > 64 } -> "Color code must be 64 characters or fewer."
    lines.any { it.isColorLine && it.hex.isNotBlank() && swatchArgb(it.hex.trim()) == null } -> "Enter the swatch as #RRGGBB."
    else -> null
}
