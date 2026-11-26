package org.example.ktckmp.features.invoices.presentation.list

import org.example.ktckmp.features.invoices.data.dto.InvoiceListItemDto
import org.example.ktckmp.core.network.PaginationDto

data class InvoiceListState(
    val loading: Boolean = false,
    val invoices: List<InvoiceListItemDto> = emptyList(),
    val error: String? = null,
    val pagination: PaginationDto? = null,
)
