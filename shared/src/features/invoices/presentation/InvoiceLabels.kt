package org.example.ktckmp.features.invoices.presentation

internal fun invoiceLifecycleLabel(status: String): String = when (status) {
    "DRAFT" -> "Draft"
    "ISSUED" -> "Posted"
    "VOIDED", "VOID" -> "Void"
    else -> status
}

internal fun invoicePaymentLabel(status: String): String = when (status) {
    "UNPAID" -> "Unpaid"
    "PARTIALLY_PAID" -> "Partially paid"
    "PAID" -> "Paid"
    "CREDITED" -> "Credited"
    else -> status
}
