package org.bayoumebytes.ledgerflow.features.auth.data.dto

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName

@Serializable
data class CompanyInfo(
val id :String,
  @SerialName("companyname")
  val companyName:String,

  @SerialName("Logo")
  val logo:String? = null,
)
