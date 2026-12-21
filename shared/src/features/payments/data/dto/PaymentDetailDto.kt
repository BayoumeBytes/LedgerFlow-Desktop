package org.bayoumebytes.ledgerflow.features.payments.data.dto

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import org.bayoumebytes.ledgerflow.core.network.PaginationDto

@Serializable
data class PaymentDetailDto(
    val id: String, val customerId: String, val currency: String, val amount: String,
    val version: Int, val status: String? = null, val paymentMethod: String? = null,
    val reference: String? = null, val notes: String? = null,
    val allocatedAmount: String? = null, val unallocatedAmount: String? = null,
    val refundedAmount: String? = null, val reversedAmount: String? = null,
    val paidAt: String? = null, val postedAt: String? = null,
    val allocations: List<PaymentAllocationDto> = emptyList(), val accounting: JsonObject? = null,
)

@Serializable
data class PaymentAllocationDto(
    val id: String, val invoiceId: String? = null, val openingBalanceId: String? = null, val invoiceNumber: String? = null,
    val paymentAmount: String? = null, val invoiceCurrency: String? = null, val invoiceAmount: String? = null,
)

/** Opening-balance settlement reported by a reversal; null when the reversal touched no opening balance. */
@Serializable
data class AffectedOpeningBalanceDto(val openingBalanceId: String? = null, val currency: String? = null, val reversedAmount: String? = null)

@Serializable
data class ReversalResponseDto(val affectedOpeningBalance: AffectedOpeningBalanceDto? = null)

@Serializable
data class PaymentCorrectionPageDto(val data: List<PaymentCorrectionDto>, val pagination: PaginationDto)

@Serializable
data class PaymentCorrectionDto(
    val id: String, val kind: String? = null, val reason: String? = null,
    val reference: String? = null, val amount: String? = null, val currency: String? = null,
    val postedAt: String? = null, val allocationId: String? = null,
)
