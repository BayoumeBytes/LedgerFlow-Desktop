package org.bayoumebytes.ledgerflow.features.auth.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.*
import io.ktor.http.*
import org.bayoumebytes.ledgerflow.core.network.*
import org.bayoumebytes.ledgerflow.features.auth.data.dto.*

class AuthRepository(
    private val client: HttpClient, private val baseUrl: String,
    private val cookies: PersistentCookiesStorage = ApiClient.sessionCookies,
) : AuthenticationGateway {
    override suspend fun resendVerification(email: String) {
        val response = client.post("${baseUrl.trimEnd('/')}/auth/email/resend") {
            contentType(ContentType.Application.Json); setBody(authEmailResendRequest(email))
        }
        response.requireApiSuccess("Could not resend verification code.")
    }
    override suspend fun verifyEmail(email: String, code: String) {
        val response = client.post("${baseUrl.trimEnd('/')}/auth/email/verify") {
            contentType(ContentType.Application.Json); setBody(authEmailVerificationRequest(email, code))
        }
        response.requireApiSuccess("Verification failed.")
    }
    override suspend fun login(identifier: String, password: String): LoginResponse {
        clearSession() // A new sign-in starts a new fixed 24h lifetime; never reuse the previous user's jar.
        val response = client.post("${baseUrl.trimEnd('/')}/auth/login") {
            contentType(ContentType.Application.Json)
            setBody(LoginRequest(identifier.trim(), password))
        }
        if (response.status == HttpStatusCode.Unauthorized) {
            val problem = runCatching { response.body<org.bayoumebytes.ledgerflow.core.network.ApiProblemDto>() }.getOrNull()
            if (problem?.code == "EMAIL_NOT_VERIFIED") throw EmailNotVerifiedException(problem.maskedEmail)
            throw InvalidCredentialsException()
        }
        response.requireApiSuccess("Sign-in failed: HTTP ${response.status.value}")
        val identity = response.body<LoginResponse>()
        check(cookies.get(Url("${baseUrl.trimEnd('/')}/auth/session")).any { it.name in setOf("session", "__Host-session") }) { "The server did not establish a persistent session." }
        return identity
    }
    override suspend fun me(): LoginResponse? {
        if (cookies.get(Url("${baseUrl.trimEnd('/')}/auth/session")).none { it.name in setOf("session", "__Host-session") }) {
            return null
        }
        val response = client.get("${baseUrl.trimEnd('/')}/auth/session")
        if (response.status == HttpStatusCode.Unauthorized) { clearSession(); return null }
        response.requireApiSuccess("Session lookup failed: HTTP ${response.status.value}")
        return response.body()
    }
    override suspend fun logout() {
        val response = client.post("${baseUrl.trimEnd('/')}/auth/logout")
        response.requireApiSuccess("Server logout could not be confirmed.")
        check(response.status == HttpStatusCode.NoContent)
    }
    override suspend fun clearSession() = cookies.clear()
}

private fun authEmailVerificationRequest(identifier: String, code: String) =
    if (identifier.contains('@')) mapOf("email" to identifier.trim(), "code" to code.trim())
    else mapOf("username" to identifier.trim(), "code" to code.trim())

private fun authEmailResendRequest(identifier: String) =
    if (identifier.contains('@')) mapOf("email" to identifier.trim())
    else mapOf("username" to identifier.trim())
