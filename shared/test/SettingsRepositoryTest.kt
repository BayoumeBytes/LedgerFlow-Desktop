@file:OptIn(io.ktor.utils.io.InternalAPI::class)

package org.bayoumebytes.ledgerflow.features.settings.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.*
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.http.content.TextContent
import io.ktor.serialization.kotlinx.json.json
import io.ktor.utils.io.ByteReadChannel
import io.ktor.util.date.GMTDate
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import org.bayoumebytes.ledgerflow.features.settings.data.dto.UpdateCompanyProfileRequest
import org.bayoumebytes.ledgerflow.features.settings.data.dto.UpdateCompanyLogoRequest
import org.bayoumebytes.ledgerflow.features.settings.data.dto.UpdateFinanceSettingsRequest
import org.bayoumebytes.ledgerflow.features.settings.data.dto.UpdateUserProfileRequest

class SettingsRepositoryTest {
    private data class CapturedRequest(
        val method: HttpMethod,
        val path: String,
        val body: String?,
    )

    private class Engine(
        private val respond: suspend (HttpRequestData) -> String,
    ) : HttpClientEngineBase("settings-test") {
        override val config = HttpClientEngineConfig()

        override suspend fun execute(data: HttpRequestData): HttpResponseData =
            HttpResponseData(
                HttpStatusCode.OK,
                GMTDate(),
                headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                HttpProtocolVersion.HTTP_1_1,
                ByteReadChannel(respond(data).encodeToByteArray()),
                callContext(),
            )
    }

    private fun client(capture: (CapturedRequest) -> String) =
        HttpClient(Engine { data ->
            capture(
                CapturedRequest(
                    method = data.method,
                    path = data.url.encodedPath,
                    body = (data.body as? TextContent)?.text,
                )
            )
        }) {
            install(ContentNegotiation) {
                json(Json { explicitNulls = true; ignoreUnknownKeys = true })
            }
        }

    @Test
    fun loadsAccountCompanyAndFinanceSettingsFromDocumentedRoutes() = runBlocking {
        val requests = mutableListOf<CapturedRequest>()
        val http = client { request ->
            requests += request
            when (request.path) {
                "/api/v1/users/me" ->
                    """{"id":"user-1","fullName":"A User","email":"a@example.test","username":"auser","phoneNumber":"","createdAt":"","updatedAt":""}"""
                "/api/v1/companies/company-1" ->
                    """{"id":"company-1","companyName":"Acme Ltd"}"""
                "/api/v1/companies/company-1/financial-settings" ->
                    """{"baseCurrency":"USD","defaultInvoiceCurrency":"LBP","timezone":"Asia/Beirut","locale":"en-LB","allowNegativeStock":false}"""
                else -> error("Unexpected route: ${request.path}")
            }
        }
        http.use {
            val repository = SettingsRepository(it, "https://example.test/api/v1/")
            assertEquals("auser", repository.getUserProfile().username)
            assertEquals("Acme Ltd", repository.getCompany("company-1").companyName)
            assertEquals("LBP", repository.getFinanceSettings("company-1").defaultInvoiceCurrency)
        }

        assertEquals(
            listOf(
                HttpMethod.Get to "/api/v1/users/me",
                HttpMethod.Get to "/api/v1/companies/company-1",
                HttpMethod.Get to "/api/v1/companies/company-1/financial-settings",
            ),
            requests.map { it.method to it.path },
        )
    }

    @Test
    fun companyUpdateUsesTheCompanyPatchContractAndCanClearOptionalFields() = runBlocking {
        var captured: CapturedRequest? = null
        val http = client { request ->
            captured = request
            """{"id":"company-1","companyName":"Acme Ltd"}"""
        }
        http.use {
            SettingsRepository(it, "https://example.test/api/v1").updateCompany(
                "company-1",
                UpdateCompanyProfileRequest(
                    companyName = "Acme Ltd",
                    email = null,
                    phoneNumber = "+1 555 0100",
                    address = null,
                    invoiceFooter = "Thanks",
                ),
            )
        }

        val request = assertNotNull(captured)
        val body = assertNotNull(request.body)
        assertEquals(HttpMethod.Patch, request.method)
        assertEquals("/api/v1/companies/company-1", request.path)
        assertTrue(body.contains("\"companyName\":\"Acme Ltd\""))
        assertTrue(body.contains("\"email\":null"))
        assertTrue(body.contains("\"address\":null"))
    }

    @Test
    fun companyLogoUsesOnlyTheDocumentedProfilePatchLogoField() = runBlocking {
        var captured: CapturedRequest? = null
        val http = client { request ->
            captured = request
            """{"id":"company-1","companyName":"Acme Ltd","logo":"/api/v1/companies/company-1/logo"}"""
        }
        val dataUri = "data:image/png;base64,iVBORw0KGgo="
        http.use {
            SettingsRepository(it, "https://example.test/api/v1").updateCompanyLogo("company-1", dataUri)
        }

        val request = assertNotNull(captured)
        assertEquals(HttpMethod.Patch, request.method)
        assertEquals("/api/v1/companies/company-1", request.path)
        assertEquals("""{"logo":"$dataUri"}""", request.body)
    }

    @Test
    fun profileAndFinancialUpdatesUseTheirDocumentedPatchRoutes() = runBlocking {
        val requests = mutableListOf<CapturedRequest>()
        val http = client { request ->
            requests += request
            when (request.path) {
                "/api/v1/users/me" ->
                    """{"id":"user-1","fullName":"A User","email":"a@example.test","username":"auser","phoneNumber":"","createdAt":"","updatedAt":""}"""
                "/api/v1/companies/company-1/financial-settings" ->
                    """{"baseCurrency":"USD","defaultInvoiceCurrency":"USD","timezone":"UTC","locale":"en","allowNegativeStock":false}"""
                else -> error("Unexpected route: ${request.path}")
            }
        }
        http.use {
            val repository = SettingsRepository(it, "https://example.test/api/v1")
            repository.updateUserProfile(
                UpdateUserProfileRequest(
                    fullName = "A User",
                    email = "a@example.test",
                    username = "auser",
                    phoneNumber = "",
                )
            )
            repository.updateFinanceSettings(
                "company-1",
                UpdateFinanceSettingsRequest(
                    baseCurrency = "USD",
                    defaultInvoiceCurrency = "LBP",
                    timezone = "Asia/Beirut",
                    locale = "en-LB",
                    allowNegativeStock = true,
                )
            )
        }

        assertEquals(
            listOf(
                HttpMethod.Patch to "/api/v1/users/me",
                HttpMethod.Patch to "/api/v1/companies/company-1/financial-settings",
            ),
            requests.map { it.method to it.path },
        )
        assertTrue(requests.last().body!!.contains("\"allowNegativeStock\":true"))
    }

    @Test
    fun profileUpdateSendsThePasswordOnlyWhenGivenAndAcceptsAMissingPhone() = runBlocking {
        val bodies = mutableListOf<String>()
        val http = client { request ->
            bodies += request.body!!
            """{"id":"user-1","fullName":"A User","email":"new@example.test","username":"auser","phoneNumber":null}"""
        }
        http.use {
            val repository = SettingsRepository(it, "https://example.test/api/v1")
            val request = UpdateUserProfileRequest("A User", "new@example.test", "auser", "")
            assertEquals(null, repository.updateUserProfile(request).phoneNumber)
            repository.updateUserProfile(request.copy(currentPassword = "secret pass"))
        }
        assertTrue("currentPassword" !in bodies.first())
        assertTrue(bodies.last().contains("\"currentPassword\":\"secret pass\""))
    }
}
