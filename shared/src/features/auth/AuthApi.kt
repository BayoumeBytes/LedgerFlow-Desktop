package org.example.ktckmp.features.auth

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

internal val authHttpClient = HttpClient {
    install(ContentNegotiation) {
        json(Json { ignoreUnknownKeys = true })
    }
}

@Serializable
data class LoginRequest(val email: String, val password: String)

@Serializable
data class LoginResponse(val message: String)

class AuthApi(private val client: HttpClient, private val baseUrl: String) {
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
}

class InvalidCredentialsException : Exception()

internal class LoginHttpException(val statusCode: Int) : Exception()

internal class LoginResponseException(cause: Exception) : Exception(cause)
