package org.example.ktckmp.features.auth.data.dto

import kotlinx.serialization.Serializable

// VERIFY legacy contract: v1 login returns Session, while the deployed integration expects message.
@Serializable
data class LoginResponse(val message: String)
