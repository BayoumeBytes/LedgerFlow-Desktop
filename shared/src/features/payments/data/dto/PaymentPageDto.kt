package org.example.ktckmp.features.payments.data.dto

import kotlinx.serialization.Serializable
import org.example.ktckmp.core.network.PaginationDto

@Serializable
data class PaymentPageDto(val data: List<PaymentListItemDto>, val pagination: PaginationDto)

@Serializable
data class PaymentListItemDto(
    val id: String,
    val reference: String? = null,
    val paidAt: String? = null,
    val amount: String? = null,
    val currency: String? = null,
)
