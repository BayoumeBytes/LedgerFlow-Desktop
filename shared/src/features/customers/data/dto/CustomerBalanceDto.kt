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
    /** Null when the customer has no opening balance. */
    val openingBalance: OpeningBalanceDto? = null,
)

@Serializable
data class OpeningBalanceDto(
    val currency: String? = null,
    val direction: String? = null,
    val total: String? = null,
    val paid: String? = null,
    val remaining: String? = null,
    val payable: Boolean = false,
)

@Serializable
data class CustomerBalanceSummaryDto(
    val outstandingReceivables: String? = null,
    val unallocatedCredits: String? = null,
    val importedOpeningNet: String? = null,
    val netBalance: String? = null,
)
