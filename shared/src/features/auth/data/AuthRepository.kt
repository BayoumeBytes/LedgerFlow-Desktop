package org.example.ktckmp.features.auth.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.*
import io.ktor.http.*
import kotlinx.coroutines.CancellationException
import org.example.ktckmp.core.network.ApiClient
import org.example.ktckmp.core.network.requireApiSuccess
import org.example.ktckmp.features.auth.data.dto.*

class AuthRepository(private val client: HttpClient, private val baseUrl: String) {
    suspend fun login(email: String, password: String): LoginResponse {

        val response = client.post("${baseUrl.trimEnd('/')}/auth/login") {
            contentType(ContentType.Application.Json)
            setBody(LoginRequest(email = email.trim(), password = password))
        }

        if (response.status == HttpStatusCode.Unauthorized) {
            throw InvalidCredentialsException()
        }
        if (!response.status.isSuccess()) {
            throw LoginHttpException(response.status.value)
        }
        return try {
            response.body<LoginResponse>()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw LoginResponseException(e)
        }
    }

    suspend fun me(): LoginResponse? {
        val response = client.get("${baseUrl.trimEnd('/')}/auth/session")
        println("GET ${response.call.request.url} returned HTTP ${response.status.value}")

        if (response.status == HttpStatusCode.Unauthorized) {
            clearSession()
            return null
        }

        response.requireApiSuccess("Session lookup failed: HTTP ${response.status.value}")

        return response.body<LoginResponse>()

    }

    suspend fun clearSession() {
        ApiClient.sessionCookies.clear()
    }
}
