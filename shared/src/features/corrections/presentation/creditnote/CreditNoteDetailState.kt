package org.bayoumebytes.ledgerflow.features.corrections.presentation.creditnote

import org.bayoumebytes.ledgerflow.features.corrections.data.dto.CreditNoteDetailDto

data class CreditNoteDetailState(
    val note: CreditNoteDetailDto? = null, val loading: Boolean = true,
    val submitting: Boolean = false, val confirmation: String? = null,
    val locked: Boolean = false, val blocked: Boolean = false,
    val error: String? = null, val deleted: Boolean = false,
)
