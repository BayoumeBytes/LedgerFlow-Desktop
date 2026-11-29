package org.bayoumebytes.ledgerflow.features.customers.data.dto

import kotlinx.serialization.Serializable

/** All editable profile fields are sent; explicit null clears optional fields. No opening balance. */
@Serializable
data class UpdateCustomerRequest(
    val name: String,
    val email: String?,
    val phone: String,
    val addressLine: String?,
    val city: String?,
)
