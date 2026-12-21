package org.bayoumebytes.ledgerflow.features.invoices.presentation.edit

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
        val discount = roundedProduct(subtotal, discountRate, 10_000) ?: return null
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
