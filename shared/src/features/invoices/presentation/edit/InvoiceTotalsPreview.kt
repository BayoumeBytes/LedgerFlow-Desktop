package org.bayoumebytes.ledgerflow.features.invoices.presentation.edit

import org.bayoumebytes.ledgerflow.features.payments.presentation.paymentUnits

/** Visual estimate only. Round each line's subtotal, discount and tax half up to a cent. */
internal data class InvoiceTotalsPreview(
    val subtotal: Long = 0,
    val discount: Long = 0,
    val tax: Long = 0,
    val total: Long = 0,
)

internal fun invoiceTotalsPreview(lines: List<ServerInvoiceLine>, currency: String): InvoiceTotalsPreview? {
    var result = InvoiceTotalsPreview()
    for (line in lines) {
        if (line.currency != currency || !validInvoiceQuantity(line.quantity) ||
            !validInvoicePercent(line.discountPercent) || !validInvoicePercent(line.taxPercent)) return null
        val price = scaledDecimal(line.effectivePrice, 2) ?: return null
        val quantity = scaledDecimal(line.quantity, 6) ?: return null
        val discountRate = scaledDecimal(line.discountPercent, 2) ?: return null
        val taxRate = scaledDecimal(line.taxPercent, 2) ?: return null
        val subtotal = roundedProduct(price, quantity, 1_000_000) ?: return null
        val discount = line.fixedDiscountAmount?.let { scaledDecimal(it, 2)?.takeIf { fixed -> fixed <= subtotal } ?: return null }
            ?: roundedProduct(subtotal, discountRate, 10_000) ?: return null
        val tax = roundedProduct(subtotal - discount, taxRate, 10_000) ?: return null
        val total = safeAdd(subtotal - discount, tax) ?: return null
        result = InvoiceTotalsPreview(
            safeAdd(result.subtotal, subtotal) ?: return null,
            safeAdd(result.discount, discount) ?: return null,
            safeAdd(result.tax, tax) ?: return null,
            safeAdd(result.total, total) ?: return null,
        )
    }
    return result
}

/**
 * The API only takes a fixed discount per line, so one invoice amount is shared between the lines in proportion
 * to their subtotals. The shares add up to the amount exactly and none exceeds its line.
 * Null when the amount is not valid money, exceeds the subtotal, or a line cannot be priced yet.
 */
internal fun splitFixedDiscount(lines: List<ServerInvoiceLine>, amount: String, currency: String): List<ServerInvoiceLine>? {
    val total = paymentUnits(amount, currency) ?: return null
    if (total == 0L) return lines
    // Preview amounts are in hundredths; LBP has no fraction.
    val unitSize = if (currency == "LBP") 100L else 1L
    val subtotals = lines.map { (invoiceTotalsPreview(listOf(it), currency) ?: return null).subtotal / unitSize }
    val sum = subtotals.fold(0L) { acc, value -> safeAdd(acc, value) ?: return null }
    if (total > sum || sum > Long.MAX_VALUE / total) return null
    var covered = 0L
    var allocated = 0L
    return lines.zip(subtotals) { line, subtotal ->
        covered += subtotal
        val share = total * covered / sum - allocated
        allocated += share
        if (share == 0L) line else line.copy(
            fixedDiscountAmount = if (currency == "LBP") share.toString()
            else "${share / 100}.${(share % 100).toString().padStart(2, '0')}",
        )
    }
}

private fun scaledDecimal(value: String, scale: Int): Long? {
    val text = value.trim()
    if (!text.matches(Regex("[0-9]+(\\.[0-9]{1,$scale})?"))) return null
    return (text.substringBefore('.') + text.substringAfter('.', "").padEnd(scale, '0')).toLongOrNull()
}

private fun roundedProduct(a: Long, b: Long, divisor: Long): Long? {
    if (a != 0L && b > Long.MAX_VALUE / a) return null
    val product = a * b
    return product / divisor + if (product % divisor >= divisor / 2) 1 else 0
}

private fun safeAdd(a: Long, b: Long): Long? = if (a > Long.MAX_VALUE - b) null else a + b
