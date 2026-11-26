package org.example.ktckmp.core.ui

internal object ApiMoneyFormatting {
    /** Display the server's decimal string without numeric conversion or rounding. */
    fun String.display(currency: String): String =
        when (currency) {
            "USD" -> "$" + this
            else -> this + " " + currency
        }
}
