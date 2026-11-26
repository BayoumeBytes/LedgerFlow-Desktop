package org.example.ktckmp.features.invoices.presentation

import org.example.ktckmp.features.invoices.data.dto.InvoiceMoneyDto

internal object InvoiceMoneyFormatting {
    fun InvoiceMoneyDto.display(currency: String): String =
        when (currency) {
            "USD" -> "$" + usd
            "LBP" -> lbp + " LBP"
            else -> "—"
        }
}
