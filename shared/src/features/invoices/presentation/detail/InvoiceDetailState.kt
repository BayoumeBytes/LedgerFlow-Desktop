package org.example.ktckmp.features.invoices.presentation.detail

import org.example.ktckmp.features.invoices.data.dto.InvoiceDetailDto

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
) {
    val canVoid: Boolean get() = !voidBlocked && !voided && invoice?.isVoidEligible() == true
}
