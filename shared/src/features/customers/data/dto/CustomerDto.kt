package org.bayoumebytes.ledgerflow.features.customers.data.dto

import kotlinx.serialization.Serializable

/** Profile shared by GET /customers and GET /customers/{id}; the list may include currentBalance; detailed ledger activity has separate contracts. */
@Serializable
data class CustomerDto(
    val id: String,
    val name: String? = null,
    val email: String? = null,
    val phone: String? = null,
    val addressLine: String? = null,
    val city: String? = null,
    val taxId: String? = null,
    val notes: String? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null,
    val currentBalance: CustomerMoneyDto? = null,
    val openingBalance: CustomerOpeningBalanceDto? = null,
    /** ISO date-time when the customer was archived; null while active. */
    val archivedAt: String? = null,
) {
    val isArchived: Boolean get() = archivedAt != null
}

@Serializable
data class CustomerMoneyDto(
    val amount: String? = null,
    val currency: String? = null,
)

/** The customer's opening balance as returned by the customer profile. Amount is exact decimal text. */
@Serializable
data class CustomerOpeningBalanceDto(
    val amount: String? = null,
    val currency: String? = null,
    val direction: String? = null,
    val effectiveDate: String? = null,
    val reference: String? = null,
    val notes: String? = null,
)
