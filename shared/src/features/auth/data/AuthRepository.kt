package org.bayoumebytes.ledgerflow.features.auth.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.*
import io.ktor.http.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.bayoumebytes.ledgerflow.core.network.*
import org.bayoumebytes.ledgerflow.features.auth.data.dto.*

class AuthRepository(
    private val client: HttpClient, private val baseUrl: String,
    private val cookies: PersistentCookiesStorage = ApiClient.sessionCookies,
    private val identityStore: SessionStore = createSessionStore("identity:$baseUrl"),
) : AuthenticationGateway {
    private val json = Json { ignoreUnknownKeys = true }
    override suspend fun login(identifier: String, password: String): LoginResponse {
        clearSession() // A new sign-in starts a new fixed 24h lifetime; never reuse the previous user's jar.
        val response = client.post("${baseUrl.trimEnd('/')}/auth/login") {
            contentType(ContentType.Application.Json)
            setBody(LoginRequest(identifier.trim(), password))
        }
        if (response.status == HttpStatusCode.Unauthorized) throw InvalidCredentialsException()
        response.requireApiSuccess("Sign-in failed: HTTP ${response.status.value}")
        val identity = response.body<LoginResponse>()
        check(cookies.get(Url("${baseUrl.trimEnd('/')}/auth/session")).any { it.name in setOf("session", "__Host-session") }) { "The server did not establish a persistent session." }
        saveIdentity(identity)
        return identity
    }
    override suspend fun me(): LoginResponse? {
        if (cookies.get(Url("${baseUrl.trimEnd('/')}/auth/session")).none { it.name in setOf("session", "__Host-session") }) {
            identityStore.clear()
            return null
        }
        val response = client.get("${baseUrl.trimEnd('/')}/auth/session")
        if (response.status == HttpStatusCode.Unauthorized) { clearSession(); return null }
        response.requireApiSuccess("Session lookup failed: HTTP ${response.status.value}")
        return response.body<LoginResponse>().also { saveIdentity(it) }
    }
    override suspend fun logout() {
        val response = client.post("${baseUrl.trimEnd('/')}/auth/logout")
        response.requireApiSuccess("Server logout could not be confirmed.")
        check(response.status == HttpStatusCode.NoContent)
    }
    override suspend fun saveIdentity(identity: LoginResponse) { identityStore.write(json.encodeToString(identity)) }
    override suspend fun cachedIdentity(): LoginResponse? {
        val valid = cookies.get(Url("${baseUrl.trimEnd('/')}/auth/session")).any { it.name in setOf("session", "__Host-session") }
        if (!valid) { identityStore.clear(); return null }
        val saved = identityStore.read()?.takeUnless { it == "[]" } ?: return null
        return try { json.decodeFromString<LoginResponse>(saved) } catch (_: kotlinx.serialization.SerializationException) { identityStore.clear(); null }
    }
    override suspend fun forgetIdentity() { identityStore.clear() }
    override suspend fun clearSession() { try { cookies.clear() } finally { identityStore.clear() } }
}
