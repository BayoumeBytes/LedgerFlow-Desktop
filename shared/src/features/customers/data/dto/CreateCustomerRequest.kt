package org.bayoumebytes.ledgerflow.features.customers.data.dto

import kotlinx.serialization.Serializable

@Serializable
data class CreateCustomerRequest(
    val name: String,
    val email: String? = null,
    val phone: String,
    val addressLine: String? = null,
    val city: String? = null,
    val openingBalance: CreateCustomerOpeningBalance? = null,
)

/** Exact decimal text; DEBIT is owed by the customer, CREDIT is owed to the customer. */
@Serializable
data class CreateCustomerOpeningBalance(
    val amount: String,
    val currency: String,
    val direction: String,
    val effectiveDate: String? = null,
    val reference: String? = null,
    val notes: String? = null,
)
