package org.bayoumebytes.ledgerflow.features.settings.data.dto

import kotlinx.serialization.Serializable

@Serializable
data class SettingsUserDto(
    val id: String,
    val fullName: String,
    val email: String,
    val username: String,
    val phoneNumber: String? = null,
    val createdAt: String = "",
    val updatedAt: String = "",
)

@Serializable
data class UpdateUserProfileRequest(
    val fullName: String,
    val email: String,
    val username: String,
    val phoneNumber: String,
    /** The server requires it only when the email or username changes. */
    val currentPassword: String? = null,
)

@Serializable
data class CompanyProfileDto(
    val id: String,
    val companyName: String,
    val logo: String? = null,
    val additionalDetails: String? = null,
    val email: String? = null,
    val phoneNumber: String? = null,
    val address: String? = null,
    val invoiceFooter: String? = null,
    val createdAt: String = "",
    val updatedAt: String = "",
)

@Serializable
data class UpdateCompanyProfileRequest(
    val companyName: String,
    val email: String?,
    val phoneNumber: String?,
    val address: String?,
    val invoiceFooter: String?,
)

@Serializable
data class UpdateCompanyLogoRequest(val logo: String)

@Serializable
data class FinanceSettingsDto(
    val baseCurrency: String? = null,
    val defaultInvoiceCurrency: String? = null,
    val secondaryDisplayCurrency: String? = null,
    val supportedCurrencies: List<String>? = null,
    val timezone: String? = null,
    val locale: String? = null,
    val allowNegativeStock: Boolean? = null,
)

@Serializable
data class UpdateFinanceSettingsRequest(
    val baseCurrency: String,
    val defaultInvoiceCurrency: String,
    val timezone: String,
    val locale: String,
    val allowNegativeStock: Boolean,
)
