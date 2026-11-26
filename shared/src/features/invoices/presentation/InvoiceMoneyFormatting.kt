package org.example.ktckmp.features.invoices.presentation

internal object InvoiceMoneyFormatting {
    /** Display the server's decimal string without numeric conversion or rounding. */
    fun String.display(currency: String): String =
        when (currency) {
            "USD" -> "$" + this
            else -> this + " " + currency
        }
}
