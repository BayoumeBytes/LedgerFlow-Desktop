package org.bayoumebytes.ledgerflow.core.ui

internal object ApiMoneyFormatting {
    /** Presentation only: LBP hides fractional digits; the original API amount remains unchanged. */
    fun String.display(currency: String): String =
        when (currency) {
            "USD" -> "$" + this
            "LBP" -> displayLbp()
            else -> this + " " + currency
        }

    private fun String.displayLbp(): String {
        val whole = trim().substringBefore('.')
        val unsigned = whole.removePrefix("-").removePrefix("+")
        if (unsigned.isEmpty() || unsigned.any { it !in '0'..'9' }) return this + "LBP"
        val digits = unsigned.trimStart('0').ifEmpty { "0" }
        val sign = if (whole.startsWith('-') && digits != "0") "-" else ""
        return sign + digits.reversed().chunked(3).joinToString(",").reversed() + "LBP"
    }
}
