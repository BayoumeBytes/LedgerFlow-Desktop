package org.bayoumebytes.ledgerflow.features.customers.data.dto

import kotlinx.serialization.Serializable

@Serializable
data class CustomerBalanceDto(
    val customerId: String,
    val accountingCurrency: String? = null,
    val asOf: String? = null,
    val summary: CustomerBalanceSummaryDto? = null,
    val creditPosition: String? = null,
    val ledgerStatus: String? = null,
)

@Serializable
data class CustomerBalanceSummaryDto(
    val outstandingReceivables: String? = null,
    val unallocatedCredits: String? = null,
    val importedOpeningNet: String? = null,
    val netBalance: String? = null,
)
