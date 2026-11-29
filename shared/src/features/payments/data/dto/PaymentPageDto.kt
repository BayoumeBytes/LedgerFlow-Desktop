package org.bayoumebytes.ledgerflow.features.payments.data.dto

import kotlinx.serialization.Serializable
import org.bayoumebytes.ledgerflow.core.network.PaginationDto

@Serializable
data class PaymentPageDto(val data: List<PaymentListItemDto>, val pagination: PaginationDto)

@Serializable
data class PaymentListItemDto(
    val id: String,
    val reference: String? = null,
    val paidAt: String? = null,
    val amount: String? = null,
    val currency: String? = null,
    val customerId: String? = null,
    val customerName: String? = null,
    val status: String? = null,
    val paymentMethod: String? = null,
    val allocatedAmount: String? = null,
    val refundedAmount: String? = null,
    val reversedAmount: String? = null,
    val unallocatedAmount: String? = null,
    val allocations: List<PaymentAllocationDto> = emptyList(),
)
