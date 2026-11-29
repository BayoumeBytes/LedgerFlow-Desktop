package org.bayoumebytes.ledgerflow.features.auth.data.dto

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName

// VERIFY legacy /user/me: v1 /auth/session uses { user, activeCompany }.
@Serializable
data class CurrentUser(

	@SerialName("FullName")
	val fullName:String,

	val username:String,

	val company:CompanyInfo?
)

