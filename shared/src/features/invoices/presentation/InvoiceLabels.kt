package org.bayoumebytes.ledgerflow.features.invoices.presentation

internal fun invoicePaymentLabel(status: String): String = when (status) {
    "UNPAID" -> "Unpaid"
    "PARTIALLY_PAID" -> "Partially paid"
    "PAID" -> "Paid"
    "CREDITED" -> "Credited"
    else -> status
}
