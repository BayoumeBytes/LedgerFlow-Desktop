package org.example.ktckmp.features.invoices.data.dto

import kotlinx.serialization.Serializable
import org.example.ktckmp.core.network.PaginationDto

@Serializable
data class InvoicePageDto(
    val data: List<InvoiceListItemDto>,
    val pagination: PaginationDto,
)

