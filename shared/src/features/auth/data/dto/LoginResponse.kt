package org.example.ktckmp.features.auth.data.dto

import kotlinx.serialization.Serializable

@Serializable
data class LoginResponse(
    val user: User,
    val activeCompany: ActiveCompanyDto?,
)
