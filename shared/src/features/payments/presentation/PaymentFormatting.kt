package org.bayoumebytes.ledgerflow.features.payments.presentation

import org.bayoumebytes.ledgerflow.features.customers.data.dto.OpeningBalanceDto

import org.bayoumebytes.ledgerflow.features.payments.data.dto.PaymentPageDto

internal fun paymentMethodLabel(method: String?): String = when (method) {
    "CASH" -> "Cash"; "BANK_TRANSFER" -> "Bank transfer"; "CARD" -> "Card"; "OTHER" -> "Other"; else -> method ?: "—"
}

/** Exact minor units for local input validation only; server remains authoritative. */
internal fun paymentUnits(amount: String?, currency: String, enforceReceiptMaximum: Boolean = true): Long? {
    val raw = amount?.trim() ?: return null
    val value = if (!enforceReceiptMaximum && currency == "LBP" && '.' in raw &&
        raw.substringAfter('.').all { it == '0' }) raw.substringBefore('.') else raw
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


/** Sum one server page in the original receipt currency. */
internal fun PaymentPageDto.receivedOnPage(currency: String): String? {
    var total = 0L
    for (receipt in data) {
        if (receipt.status != "POSTED" || receipt.currency != currency) continue
        total += paymentUnits(receipt.amount, currency, enforceReceiptMaximum = false) ?: return null
    }
    return if (currency == "LBP") total.toString()
        else "${total / 100}.${(total % 100).toString().padStart(2, '0')}"
}

/**
 * The credit a customer would be left with after paying [amount], or null when the payment doesn't take
 * the balance below zero. [net] is the signed net balance (positive = customer owes). Only comparable when
 * the payment is in the accounting currency; otherwise the server converts and no estimate is shown.
 */
internal fun overpaymentCredit(net: String?, amount: String, currency: String, accountingCurrency: String?): String? {
    if (net == null || currency != accountingCurrency) return null
    val raw = net.trim()
    val negative = raw.startsWith("-")
    val owed = paymentUnits(raw.removePrefix("-").removePrefix("+"), currency, enforceReceiptMaximum = false) ?: return null
    val paid = paymentUnits(amount, currency) ?: return null
    val after = (if (negative) -owed else owed) - paid
    if (after >= 0) return null
    return paymentAmountText(-after, currency)
}

internal fun paymentAmountText(units: Long, currency: String): String =
    if (currency == "LBP") units.toString() else "${units / 100}.${(units % 100).toString().padStart(2, '0')}"

/** Default opening-balance allocation: min(payment amount, remaining) when both share a currency, else blank. */
internal fun defaultOpeningAllocation(amount: String, currency: String, opening: OpeningBalanceDto?): String {
    if (opening == null || opening.currency != currency) return ""
    val paid = paymentUnits(amount, currency) ?: return ""
    val remaining = paymentUnits(opening.remaining, currency, enforceReceiptMaximum = false) ?: return ""
    return paymentAmountText(minOf(paid, remaining), currency)
}

/** Why an amount can't be applied to the opening balance, or null. [limit] is the payment funds available. */
internal fun openingAllocationError(amount: String, currency: String, limit: Long?, opening: OpeningBalanceDto?): String? {
    val units = paymentUnits(amount, currency)
    if (units == null || units <= 0) return "Enter a positive amount to apply to the opening balance."
    if (limit != null && units > limit) return "The amount applied cannot exceed the payment amount."
    if (opening?.currency == currency) {
        val remaining = paymentUnits(opening.remaining, currency, enforceReceiptMaximum = false)
        if (remaining == null || units > remaining) return "The amount applied cannot exceed the remaining opening balance."
    }
    return null
}
