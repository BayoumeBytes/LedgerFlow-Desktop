package org.example.ktckmp.features.statements.presentation.remote

import org.example.ktckmp.features.statements.data.dto.CustomerStatementDto

data class CustomerStatementState(
    val from: String,
    val to: String,
    val page: Int = 1,
    val cutoff: String? = null,
    val loading: Boolean = true,
    val report: CustomerStatementDto? = null,
    val error: String? = null,
    val customerId: String? = null,
)
