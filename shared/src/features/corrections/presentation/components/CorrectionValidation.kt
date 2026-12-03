package org.bayoumebytes.ledgerflow.features.corrections.presentation.components

import org.bayoumebytes.ledgerflow.core.network.ApiHttpException

internal val creditReasonCodes = listOf("PRODUCT_RETURN", "INCORRECT_QUANTITY", "INCORRECT_PRICE", "DISCOUNT_ADJUSTMENT", "SERVICE_CANCELLATION", "DUPLICATE_INVOICE", "OTHER")
internal val creditReasonLabels = listOf("Product return / quantity incorrect", "Incorrect quantity", "Incorrect price", "Discount adjustment", "Service cancellation", "Duplicate invoice", "Other")
private val selectableCreditReasonIndexes = creditReasonCodes.indices.filter { creditReasonCodes[it] != "INCORRECT_QUANTITY" }
internal val selectableCreditReasonCodes = selectableCreditReasonIndexes.map(creditReasonCodes::get)
internal val selectableCreditReasonLabels = selectableCreditReasonIndexes.map(creditReasonLabels::get)

/** Six fractional digits, exact integer comparison; no floating-point quantity arithmetic. */
internal fun quantityUnits(value: String): Long? {
    if (!value.matches(Regex("[0-9]{1,12}(\\.[0-9]{1,6})?"))) return null
    val parts = value.split('.')
    return (parts[0] + parts.getOrElse(1) { "" }.padEnd(6, '0')).toLongOrNull()
}

internal fun quantityFromUnits(units: Long): String {
    val whole = units / 1_000_000L
    val fraction = (units % 1_000_000L).toString().padStart(6, '0').trimEnd('0')
    return if (fraction.isEmpty()) whole.toString() else "$whole.$fraction"
}

internal fun remainingOriginalQuantity(originalQuantity: String?, returnedQuantity: String?): String? {
    val originalUnits = originalQuantity?.let(::quantityUnits) ?: return null
    val returnedUnits = if (returnedQuantity.isNullOrBlank()) 0L else quantityUnits(returnedQuantity) ?: return null
    if (returnedUnits > originalUnits) return null
    return quantityFromUnits(originalUnits - returnedUnits)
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
