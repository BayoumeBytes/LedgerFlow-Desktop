package org.bayoumebytes.ledgerflow.features.invoices.presentation.detail

import org.bayoumebytes.ledgerflow.features.invoices.data.dto.InvoiceDetailDto

/**
 * canVoid must describe the issued invoice's original posting, never today's product stock policy.
 * The server flag covers current-flow origin, no stock deduction, no settlements and no issued credit notes.
 */
internal fun InvoiceDetailDto.isVoidEligible(): Boolean =
    status == "ISSUED" && canVoid == true && version in 1 until Int.MAX_VALUE &&
        totals.paid.isMissingOrZero() && totals.credited.isMissingOrZero() &&
        (corrections?.let { it.creditNoteCount == 0 && !it.hasReturns } ?: true)

private fun String?.isMissingOrZero(): Boolean =
    isNullOrBlank() || trim().matches(Regex("""[+-]?0+(?:\.0+)?"""))
