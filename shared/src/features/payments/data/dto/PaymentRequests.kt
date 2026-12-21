package org.bayoumebytes.ledgerflow.features.payments.data.dto

import kotlinx.serialization.Serializable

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

internal fun InvoicePaymentTender.forInvoice(customerId: String, invoiceId: String) = CreatePaymentRequest(
    customerId, currency, amount, paymentMethod, reference, notes,
    allocations = listOf(PaymentAllocationInput(invoiceId, amount)),
)

@Serializable
data class RecordInvoicePaymentResponse(val payments: List<PaymentDetailDto>)
