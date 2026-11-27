package org.example.ktckmp.features.invoices.presentation

internal fun invoicePaymentLabel(status: String): String = when (status) {
    "UNPAID" -> "Unpaid"
    "PARTIALLY_PAID" -> "Partially paid"
    "PAID" -> "Paid"
    "CREDITED" -> "Credited"
    else -> status
}
