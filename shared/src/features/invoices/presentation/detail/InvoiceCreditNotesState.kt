package org.example.ktckmp.features.invoices.presentation.detail

import org.example.ktckmp.features.corrections.data.dto.CorrectionPageDto

data class InvoiceCreditNotesState(
    val records: CorrectionPageDto? = null,
    val page: Int = 1,
    val loading: Boolean = true,
    val error: String? = null,
)
