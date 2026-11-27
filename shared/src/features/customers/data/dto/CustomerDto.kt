package org.example.ktckmp.features.customers.data.dto

import kotlinx.serialization.Serializable

/** Profile shared by GET /customers and GET /customers/{id}; balances and activity are separate API contracts. */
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
)
