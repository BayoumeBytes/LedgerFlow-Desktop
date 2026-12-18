package org.bayoumebytes.ledgerflow.features.company.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.*
import io.ktor.http.*
import org.bayoumebytes.ledgerflow.core.network.requireApiSuccess
import org.bayoumebytes.ledgerflow.features.company.data.dto.*

class CompanyMembersRepository(private val client: HttpClient, private val baseUrl: String) {
    private val members get() = "${baseUrl.trimEnd('/')}/company/members"

    suspend fun getMembers(page: Int = 1, pageSize: Int = 25): MemberPageDto {
        require(page in 1..100_000)
        require(pageSize in 1..100)
        val response = client.get(members) {
            parameter("page", page)
            parameter("pageSize", pageSize)
        }
        response.requireApiSuccess("Could not load members: HTTP ${response.status.value}")
        return response.body()
    }

    suspend fun updatePermissions(userId: String, request: UpdatePermissionsRequest): CompanyMemberDto {
        val response = client.put("$members/$userId/permissions") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
        response.requireApiSuccess("Could not update permissions: HTTP ${response.status.value}")
        return response.body()
    }
}
