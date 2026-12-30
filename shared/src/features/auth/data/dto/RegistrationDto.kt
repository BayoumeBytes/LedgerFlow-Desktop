package org.bayoumebytes.ledgerflow.features.auth.data.dto

import kotlinx.serialization.Serializable

@Serializable
data class RegisterRequest(
    val firstName: String, val lastName: String, val email: String,
    val username: String, val password: String, val phoneNumber: String? = null,
) {
    override fun toString() = "RegisterRequest([redacted])"
}

@Serializable
data class EmailVerificationRequest(
    val code: String,
    val email: String? = null,
    val username: String? = null,
)

@Serializable
data class EmailResendRequest(
    val email: String? = null,
    val username: String? = null,
)

@Serializable
data class CreateCompanyRequest(
    val companyName: String,
    val email: String? = null,
    val phoneNumber: String? = null,
    val address: String? = null,
    val logo: String? = null,
    val additionalDetails: String? = null,
    val invoiceFooter: String? = null,
)

@Serializable
data class RegisteredCompany(val id: String, val companyName: String)

@Serializable
data class CompanyListResponse(val data: List<RegisteredCompany> = emptyList())

@Serializable
internal data class CompanySetupAttempt(val companyId: String? = null)
