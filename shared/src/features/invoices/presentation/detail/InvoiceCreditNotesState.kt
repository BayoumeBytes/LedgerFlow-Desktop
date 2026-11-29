package org.bayoumebytes.ledgerflow.features.invoices.presentation.detail

import org.bayoumebytes.ledgerflow.features.corrections.data.dto.CorrectionPageDto

data class InvoiceCreditNotesState(
    val records: CorrectionPageDto? = null,
    val page: Int = 1,
    val loading: Boolean = true,
    val error: String? = null,
)
