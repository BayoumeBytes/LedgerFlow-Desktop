package org.bayoumebytes.ledgerflow.features.auth.data.dto

import kotlinx.serialization.Serializable

/** Company membership summary returned by login and session inspection. */
@Serializable
data class ActiveCompanyDto(
    val id: String,
    val companyName: String,
    val role: String,
)
