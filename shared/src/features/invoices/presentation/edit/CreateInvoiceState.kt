package org.bayoumebytes.ledgerflow.features.invoices.presentation.edit

import org.bayoumebytes.ledgerflow.core.model.validDateRange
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
) {
    fun toRequest() = CreateInvoiceItem(productId, quantity.trim(), discountPercent.trim(), taxPercent.trim())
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
    else -> null
}
