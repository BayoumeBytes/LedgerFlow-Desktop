package org.example.ktckmp.features.invoices.presentation.detail

import org.example.ktckmp.features.invoices.data.dto.InvoiceDetailDto

data class InvoiceDetailState(
    val loading: Boolean = true,
    val invoice: InvoiceDetailDto? = null,
    val error: String? = null,
)
