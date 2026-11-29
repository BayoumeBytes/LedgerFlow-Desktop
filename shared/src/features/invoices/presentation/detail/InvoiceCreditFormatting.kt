package org.bayoumebytes.ledgerflow.features.invoices.presentation.detail

import org.bayoumebytes.ledgerflow.core.ui.MissingFieldValue
import org.bayoumebytes.ledgerflow.core.ui.moneyOrMissing

/** A positive credit reduces the invoice; a negative credit reverses that reduction. Display only. */
internal fun invoiceCreditChange(amount: String?, currency: String?): String {
    val value = amount?.trim() ?: return MissingFieldValue
    if (!value.matches(Regex("[+-]?[0-9]+(?:\\.[0-9]+)?"))) return MissingFieldValue
    val unsigned = value.removePrefix("-").removePrefix("+")
    val formatted = moneyOrMissing(unsigned, currency)
    if (unsigned.all { it == '0' || it == '.' }) return formatted
    return (if (value.startsWith('-')) "+" else "-") + formatted
}
