package org.bayoumebytes.ledgerflow.features.corrections.presentation.refund

import org.bayoumebytes.ledgerflow.core.network.PaginationDto
import org.bayoumebytes.ledgerflow.features.payments.data.dto.PaymentDetailDto
import org.bayoumebytes.ledgerflow.features.payments.data.dto.PaymentListItemDto

data class RefundEditorState(
    val payment: PaymentDetailDto? = null, val payments: List<PaymentListItemDto> = emptyList(),
    val pagination: PaginationDto? = null, val loading: Boolean = false,
    val loadingPayment: Boolean = false, val amount: String = "", val method: String = "CASH",
    val reference: String = "", val reason: String = "",
    val submitting: Boolean = false, val locked: Boolean = false, val completed: Boolean = false,
    val error: String? = null,
)

/** Input validation only. The backend rechecks the current available credit atomically. */
internal fun RefundEditorState.validationError(): String? {
    val receipt = payment ?: return "Select a receipt with available credit."
    val entered = org.bayoumebytes.ledgerflow.features.payments.presentation.paymentUnits(amount.trim(), receipt.currency)
    val available = org.bayoumebytes.ledgerflow.features.corrections.presentation.components.availableCreditUnits(receipt.unallocatedAmount, receipt.currency)
    return if (entered == null || entered <= 0 || available == null || entered > available || reason.trim().length !in 3..1000)
        "Enter a positive amount within available credit and a reason of 3 to 1000 characters." else null
}
