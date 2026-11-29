package org.bayoumebytes.ledgerflow.features.payments.presentation

internal fun paymentMethodLabel(method: String?): String = when (method) {
    "CASH" -> "Cash"; "BANK_TRANSFER" -> "Bank transfer"; "CARD" -> "Card"; "OTHER" -> "Other"; else -> method ?: "—"
}

/** Exact minor units for local input validation only; server remains authoritative. */
internal fun paymentUnits(amount: String?, currency: String, enforceReceiptMaximum: Boolean = true): Long? {
    val value = amount?.trim() ?: return null
    val pattern = if (currency == "USD") """(?:0|[1-9][0-9]{0,13})(\.[0-9]{1,2})?""" else """(?:0|[1-9][0-9]{0,15})"""
    if (currency !in listOf("USD", "LBP") || !value.matches(Regex(pattern))) return null
    val digits = if (currency == "USD") value.substringBefore('.') + value.substringAfter('.', "").padEnd(2, '0') else value
    val units = digits.toLongOrNull() ?: return null
    val maximum = if (currency == "USD") 7_036_874_417_766_399L else 9_007_199_254_740_991L
    return units.takeIf { !enforceReceiptMaximum || it <= maximum }
}

internal fun paymentStatusLabel(status: String?): String = when (status) {
    "POSTED" -> "Posted"; "REVERSED" -> "Reversed"; else -> status ?: "—"
}

internal fun paymentCorrectionLabel(kind: String?): String = when (kind) {
    "REFUND" -> "Refund"; "PAYMENT_REVERSAL" -> "Payment reversal"; "ALLOCATION_REVERSAL" -> "Allocation reversal"; else -> kind ?: "—"
}
