package org.bayoumebytes.ledgerflow.features.reports.presentation

import org.bayoumebytes.ledgerflow.features.reports.data.dto.ReportsDto
import org.bayoumebytes.ledgerflow.features.customers.data.dto.CustomerDto

data class ReportsState(
    val from: String,
    val to: String,
    val loading: Boolean = true,
    val report: ReportsDto? = null,
    val receivablesCustomers: List<CustomerDto>? = null,
    val receivablesError: String? = null,
    val error: String? = null,
)
