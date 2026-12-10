package org.bayoumebytes.ledgerflow.features.settings.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.patch
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import org.bayoumebytes.ledgerflow.core.network.requireApiSuccess
import org.bayoumebytes.ledgerflow.features.settings.data.dto.CompanyProfileDto
import org.bayoumebytes.ledgerflow.features.settings.data.dto.FinanceSettingsDto
import org.bayoumebytes.ledgerflow.features.settings.data.dto.SettingsUserDto
import org.bayoumebytes.ledgerflow.features.settings.data.dto.UpdateCompanyProfileRequest
import org.bayoumebytes.ledgerflow.features.settings.data.dto.UpdateCompanyLogoRequest
import org.bayoumebytes.ledgerflow.features.settings.data.dto.UpdateFinanceSettingsRequest
import org.bayoumebytes.ledgerflow.features.settings.data.dto.UpdateUserProfileRequest

class SettingsRepository(private val client: HttpClient, private val baseUrl: String) {
    private val apiUrl get() = baseUrl.trimEnd('/')

    suspend fun getUserProfile(): SettingsUserDto {
        val response = client.get("$apiUrl/users/me")
        response.requireApiSuccess("Could not load your profile: HTTP ${response.status.value}")
        return response.body()
    }

    suspend fun updateUserProfile(request: UpdateUserProfileRequest): SettingsUserDto {
        val response = client.patch("$apiUrl/users/me") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
        response.requireApiSuccess("Could not update your profile: HTTP ${response.status.value}")
        return response.body()
    }

    suspend fun getCompany(companyId: String): CompanyProfileDto {
        require(companyId.isNotBlank())
        val response = client.get("$apiUrl/companies/$companyId")
        response.requireApiSuccess("Could not load company settings: HTTP ${response.status.value}")
        return response.body()
    }

    suspend fun getCompanyLogo(companyId: String): ByteArray {
        val response = client.get("$apiUrl/companies/$companyId/logo")
        response.requireApiSuccess("Could not load company logo: HTTP ${response.status.value}")
        return response.body()
    }

    suspend fun updateCompany(
        companyId: String,
        request: UpdateCompanyProfileRequest,
    ): CompanyProfileDto {
        require(companyId.isNotBlank())
        val response = client.patch("$apiUrl/companies/$companyId") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
        response.requireApiSuccess("Could not update company settings: HTTP ${response.status.value}")
        return response.body()
    }

    suspend fun updateCompanyLogo(companyId: String, dataUri: String): CompanyProfileDto {
        require(companyId.isNotBlank())
        require(dataUri.startsWith("data:image/"))
        val response = client.patch("$apiUrl/companies/$companyId") {
            contentType(ContentType.Application.Json)
            setBody(UpdateCompanyLogoRequest(dataUri))
        }
        response.requireApiSuccess("Could not upload company logo: HTTP ${response.status.value}")
        return response.body()
    }

    suspend fun getFinanceSettings(companyId: String): FinanceSettingsDto {
        require(companyId.isNotBlank())
        val response = client.get("$apiUrl/companies/$companyId/financial-settings")
        response.requireApiSuccess("Could not load financial settings: HTTP ${response.status.value}")
        return response.body()
    }

    suspend fun updateFinanceSettings(
        companyId: String,
        request: UpdateFinanceSettingsRequest,
    ): FinanceSettingsDto {
        require(companyId.isNotBlank())
        val response = client.patch("$apiUrl/companies/$companyId/financial-settings") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
        response.requireApiSuccess("Could not update financial settings: HTTP ${response.status.value}")
        return response.body()
    }
}
