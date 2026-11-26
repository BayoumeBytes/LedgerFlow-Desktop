package org.example.ktckmp.features.invoices.data.dto

import kotlinx.serialization.Serializable

@Serializable
data class InvoicePageDto(
    val data: List<InvoiceListItemDto>,
    val pagination: InvoicePaginationDto,
)

@Serializable
data class InvoicePaginationDto(
    val page: Int,
    val pageSize: Int,
    val total: Long,
    val totalPages: Int,
    val hasNextPage: Boolean,
)
