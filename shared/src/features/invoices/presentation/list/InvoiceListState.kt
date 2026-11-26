package org.example.ktckmp.features.invoices.presentation.list

import org.example.ktckmp.features.invoices.data.dto.InvoiceListItemDto

data class InvoiceListState(
    val loading: Boolean = false,
    val invoices: List<InvoiceListItemDto> = emptyList(),
    val error: String? = null
)
