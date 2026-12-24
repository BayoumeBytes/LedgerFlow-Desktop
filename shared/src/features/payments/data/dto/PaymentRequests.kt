package org.bayoumebytes.ledgerflow.features.payments.data.dto

import kotlinx.serialization.Serializable
import org.bayoumebytes.ledgerflow.features.payments.presentation.paymentAmountText
import org.bayoumebytes.ledgerflow.features.payments.presentation.paymentUnits

@Serializable
data class PaymentAllocationInput(
    /** Exactly one of [invoiceId] or [openingBalance] is set; null fields are not sent. */
    val invoiceId: String? = null, val paymentAmount: String, val openingBalance: Boolean? = null,
) {
    companion object {
        fun toOpeningBalance(paymentAmount: String) = PaymentAllocationInput(paymentAmount = paymentAmount, openingBalance = true)
    }
}

@Serializable
data class CreatePaymentRequest(
    val customerId: String, val currency: String, val amount: String, val paymentMethod: String,
    val reference: String? = null, val notes: String? = null,
    val allocations: List<PaymentAllocationInput> = emptyList(),
)

@Serializable
data class AllocatePaymentRequest(val version: Int, val allocations: List<PaymentAllocationInput>)

@Serializable
data class ReversePaymentRequest(val version: Int, val reason: String, val reasonCode: String)

@Serializable
data class ReverseAllocationRequest(val version: Int, val reason: String)

@Serializable
data class InvoicePaymentTender(
    val currency: String, val amount: String, val paymentMethod: String,
    val reference: String? = null, val notes: String? = null,
)

@Serializable
data class RecordInvoicePaymentRequest(val tenders: List<InvoicePaymentTender>)

/** [maxAllocation] is the invoice balance in the tender's currency; anything above it stays as customer credit. */
internal fun InvoicePaymentTender.forInvoice(customerId: String, invoiceId: String, maxAllocation: String? = null): CreatePaymentRequest {
    val limit = paymentUnits(maxAllocation, currency, enforceReceiptMaximum = false)
    val paid = paymentUnits(amount, currency)
    val allocated = if (limit != null && paid != null && paid > limit) paymentAmountText(limit, currency) else amount
    return CreatePaymentRequest(
        customerId, currency, amount, paymentMethod, reference, notes,
        allocations = listOf(PaymentAllocationInput(invoiceId, allocated)),
    )
}

@Serializable
data class RecordInvoicePaymentResponse(val payments: List<PaymentDetailDto>)
