package org.bayoumebytes.ledgerflow.features.corrections.presentation.list

import org.bayoumebytes.ledgerflow.features.corrections.data.dto.CorrectionPageDto

data class CorrectionListState(
    val records: CorrectionPageDto? = null, val page: Int = 1,
    val loading: Boolean = false, val error: String? = null,
    val status: String = "", val returnsOnly: Boolean = false,
    val from: String = "", val to: String = "",
)
