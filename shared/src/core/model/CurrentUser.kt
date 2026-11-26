package org.example.ktckmp.core.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName


@Serializable
data class CurrentUser(

	@SerialName("FullName")
	val fullName:String,

	val username:String,

	val company:CompanyInfo?
)

@Serializable
data class CompanyInfo(
val id :String,
  @SerialName("companyname")
  val companyName:String,

  @SerialName("Logo")
  val logo:String? = null,
)
