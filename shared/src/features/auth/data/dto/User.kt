package org.bayoumebytes.ledgerflow.features.auth.data.dto

import kotlinx.serialization.Serializable
@Serializable
data class User(
    val id: String,
    val fullName: String,
    val username: String,
    val email: String,
    val phoneNumber: String? = null,
    val createdAt: String,
    val updatedAt: String,
)
