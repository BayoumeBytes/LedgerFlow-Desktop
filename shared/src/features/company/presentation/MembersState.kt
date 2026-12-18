package org.bayoumebytes.ledgerflow.features.company.presentation

import org.bayoumebytes.ledgerflow.features.company.data.dto.*

data class MembersState(
    val page: Int = 1,
    val loading: Boolean = false,
    val result: MemberPageDto? = null,
    val error: String? = null,
    /** Member whose permissions are being saved. */
    val savingUserId: String? = null,
    val saveError: String? = null,
)

fun canManageMembers(role: String?): Boolean = role == "OWNER" || role == "ADMIN"

/** How the COLOR_CREATE switch of one member is shown. */
data class PermissionToggle(val checked: Boolean, val enabled: Boolean, val note: String? = null)

/** OWNER and ADMIN hold every permission implicitly; a VIEWER can never hold one. */
fun colorCreateToggle(member: CompanyMemberDto): PermissionToggle = when (member.role) {
    "OWNER", "ADMIN" -> PermissionToggle(checked = true, enabled = false, note = "Included with role")
    "MEMBER" -> PermissionToggle(checked = ColorCreatePermission in member.permissions, enabled = true)
    else -> PermissionToggle(checked = false, enabled = false, note = "Read-only role")
}

/** The PUT replaces the whole list, so other stored permissions are carried over. */
fun permissionsWithColorCreate(current: List<String>, granted: Boolean): List<String> =
    current.filter { it != ColorCreatePermission } + listOfNotNull(ColorCreatePermission.takeIf { granted })
