package org.bayoumebytes.ledgerflow.features.statements.data.dto

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import org.bayoumebytes.ledgerflow.core.network.PaginationDto

@Serializable
data class CustomerStatementDto(
    val customer: StatementCustomerDto? = null,
    val accountingCurrency: String? = null,
    val period: StatementPeriodDto? = null,
    val cutoff: String? = null,
    val summary: StatementSummaryDto? = null,
    val entries: List<StatementEntryDto> = emptyList(),
    val pagination: PaginationDto? = null,
)

@Serializable
data class StatementCustomerDto(val id: String? = null, val name: String? = null)

@Serializable
data class StatementPeriodDto(val from: String? = null, val to: String? = null, val timezone: String? = null)

@Serializable
data class StatementSummaryDto(
    val openingBalance: String? = null,
    val totalDebits: String? = null,
    val totalCredits: String? = null,
    val closingBalance: String? = null,
)

/** Ledger entries include invoices, payments, opening balances and reversals; balances are server-calculated. */
@Serializable
data class StatementEntryDto(
    val id: String? = null,
    val date: String? = null,
    val effectiveAt: String? = null,
    val reference: String? = null,
    val sourceId: String? = null,
    val type: String? = null,
    val debit: String? = null,
    val credit: String? = null,
    val balance: String? = null,
    val postedAt: String? = null,
    val sourceType: String? = null,
    val description: String? = null,
    val transaction: StatementTransactionDto? = null,
    val exchangeRate: JsonObject? = null,
    val provenance: String? = null,
)

@Serializable
data class StatementTransactionDto(val currency: String? = null, val amount: String? = null)
