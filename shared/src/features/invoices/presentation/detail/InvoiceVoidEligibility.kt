package org.example.ktckmp.features.invoices.presentation.detail

import org.example.ktckmp.features.invoices.data.dto.InvoiceDetailDto

/** Historical stock deductions cannot be inferred from today's product stock policy. */
internal fun InvoiceDetailDto.isVoidEligible(): Boolean =
    canVoid == true && status == "ISSUED" && paymentStatus == "UNPAID" &&
        version in 1 until Int.MAX_VALUE && totals.paid.isZeroAmount() && totals.credited.isZeroAmount() &&
        corrections?.creditNoteCount == 0 && corrections?.hasReturns == false

private fun String?.isZeroAmount(): Boolean = this?.trim()?.matches(Regex("""[+-]?0+(?:\.0+)?""")) == true
