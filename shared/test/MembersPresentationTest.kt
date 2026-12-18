package org.bayoumebytes.ledgerflow.features.company.presentation

import org.bayoumebytes.ledgerflow.features.company.data.dto.CompanyMemberDto
import kotlin.test.*

class MembersPresentationTest {
    private fun member(role: String, permissions: List<String> = emptyList()) =
        CompanyMemberDto("u", "A User", "auser", role, permissions, true)

    @Test
    fun onlyAdministratorsSeeMemberManagement() {
        assertTrue(canManageMembers("OWNER"))
        assertTrue(canManageMembers("ADMIN"))
        listOf("MEMBER", "VIEWER", null).forEach { assertFalse(canManageMembers(it)) }
    }

    @Test
    fun toggleFollowsRole() {
        assertEquals(PermissionToggle(false, true), colorCreateToggle(member("MEMBER")))
        assertEquals(PermissionToggle(true, true), colorCreateToggle(member("MEMBER", listOf("COLOR_CREATE"))))
        assertFalse(colorCreateToggle(member("VIEWER")).enabled)
        assertFalse(colorCreateToggle(member("OWNER")).enabled)
        assertTrue(colorCreateToggle(member("ADMIN")).checked)
    }

    @Test
    fun replacementListKeepsOtherPermissions() {
        assertEquals(listOf("COLOR_CREATE"), permissionsWithColorCreate(emptyList(), true))
        assertEquals(emptyList(), permissionsWithColorCreate(listOf("COLOR_CREATE"), false))
        assertEquals(listOf("OTHER", "COLOR_CREATE"), permissionsWithColorCreate(listOf("OTHER", "COLOR_CREATE"), true))
    }
}
