package org.bayoumebytes.ledgerflow.features.statements.presentation.remote

import org.bayoumebytes.ledgerflow.features.statements.data.dto.CustomerStatementDto

data class CustomerStatementState(
    val from: String,
    val to: String,
    val page: Int = 1,
    val cutoff: String? = null,
    val loading: Boolean = true,
    val report: CustomerStatementDto? = null,
    val error: String? = null,
    val customerId: String? = null,
    val includeVoided: Boolean = false,
)
