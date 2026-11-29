package org.bayoumebytes.ledgerflow.core.ui

import org.bayoumebytes.ledgerflow.core.ui.ApiMoneyFormatting.display

internal const val MissingFieldValue = "—"

internal fun String?.detailValue(): String = this?.takeIf { it.isNotBlank() } ?: MissingFieldValue

internal fun moneyOrMissing(amount: String?, currency: String?): String {
    if (amount.isNullOrBlank()) return MissingFieldValue
    return if (currency.isNullOrBlank()) amount else amount.display(currency)
}

/** Balances default to visual zero; nonzero amounts keep their returned currency and decimal text. */
internal fun balanceOrZero(amount: String?, currency: String?): String {
    val value = amount?.trim()?.takeIf { it.isNotEmpty() } ?: return "0"
    if (value.matches(Regex("""[+-]?0+(?:\.0+)?"""))) return "0"
    return if (currency.isNullOrBlank()) value else value.display(currency)
}
