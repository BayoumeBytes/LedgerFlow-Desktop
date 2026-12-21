package org.bayoumebytes.ledgerflow.features.invoices.presentation.detail

import org.bayoumebytes.ledgerflow.features.invoices.data.dto.InvoiceDetailDto

data class InvoiceDetailState(
    val loading: Boolean = true,
    val invoice: InvoiceDetailDto? = null,
    val error: String? = null,
    val voidConfirming: Boolean = false,
    val voidReason: String = "",
    val voidSubmitting: Boolean = false,
    val voidError: String? = null,
    val voidLocked: Boolean = false,
    val voidBlocked: Boolean = false,
    val voided: Boolean = false,
    val issueConfirming: Boolean = false,
    val issueSubmitting: Boolean = false,
    val issueLocked: Boolean = false,
    val issueBlocked: Boolean = false,
    val issueError: String? = null,
    /** A new item's price does not fit a catalog price: the draft stays issuable once the line is corrected. */
    val issuePriceConflict: Boolean = false,
    val balanceApplicationFailed: Boolean = false,
) {
    val canIssue: Boolean get() = invoice?.let { it.status == "DRAFT" && it.version > 0 } == true && !issueBlocked
    val canVoid: Boolean get() = !voidBlocked && !voided && invoice?.isVoidEligible() == true
}
