package org.bayoumebytes.ledgerflow.features.company.data.dto

import kotlinx.serialization.Serializable
import org.bayoumebytes.ledgerflow.core.network.PaginationDto

const val ColorCreatePermission = "COLOR_CREATE"

@Serializable
data class CompanyMemberDto(
    val userId: String,
    val fullName: String,
    val username: String,
    val role: String,
    val permissions: List<String>,
    val active: Boolean,
    val email: String? = null,
    val phoneNumber: String? = null,
)

@Serializable
data class MemberPageDto(val data: List<CompanyMemberDto>, val pagination: PaginationDto)

/** Replaces the stored permissions; an empty list revokes them all. */
@Serializable
data class UpdatePermissionsRequest(val permissions: List<String>)
