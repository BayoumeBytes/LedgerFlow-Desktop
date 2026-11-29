package org.bayoumebytes.ledgerflow.features.corrections.presentation.components

import org.bayoumebytes.ledgerflow.core.network.ApiHttpException

internal val creditReasonCodes = listOf("PRODUCT_RETURN", "INCORRECT_QUANTITY", "INCORRECT_PRICE", "DISCOUNT_ADJUSTMENT", "SERVICE_CANCELLATION", "DUPLICATE_INVOICE", "OTHER")
internal val creditReasonLabels = listOf("Product return", "Incorrect quantity", "Incorrect price", "Discount adjustment", "Service cancellation", "Duplicate invoice", "Other")

/** Six fractional digits, exact integer comparison; no floating-point quantity arithmetic. */
internal fun quantityUnits(value: String): Long? {
    if (!value.matches(Regex("[0-9]{1,12}(\\.[0-9]{1,6})?"))) return null
    val parts = value.split('.')
    return (parts[0] + parts.getOrElse(1) { "" }.padEnd(6, '0')).toLongOrNull()
}

internal fun Exception.correctionMessage(): String =
    (this as? ApiHttpException)?.problem?.detail ?: message ?: "Could not save correction."

internal fun Exception.isDefiniteRejection(): Boolean = this is ApiHttpException && statusCode in 400..499
internal fun Exception.isStaleCorrection(): Boolean = this is ApiHttpException && statusCode in listOf(404, 409)

/** Response LBP amounts may carry zero fractional digits (e.g. "500.00"). Never round credit. */
internal fun availableCreditUnits(value: String?, currency: String): Long? {
    val amount = value?.trim() ?: return null
    val normalized = if (currency == "LBP" && amount.contains('.')) {
        if (amount.substringAfter('.').any { it != '0' }) return null
        amount.substringBefore('.')
    } else amount
    return org.bayoumebytes.ledgerflow.features.payments.presentation.paymentUnits(normalized, currency, enforceReceiptMaximum = false)
}

/** Display preview only; prior credits and stock eligibility remain authoritative on the server. */
internal fun remainingOriginalQuantity(original: String?, entered: String): String? {
    val originalUnits = original?.trim()?.let(::quantityUnits) ?: return null
    val returnedUnits = quantityUnits(entered.trim().ifBlank { "0" }) ?: return null
    if (returnedUnits > originalUnits) return null
    val remaining = originalUnits - returnedUnits
    val whole = remaining / 1_000_000L
    val fraction = (remaining % 1_000_000L).toString().padStart(6, '0').trimEnd('0')
    return if (fraction.isEmpty()) whole.toString() else "$whole.$fraction"
}
