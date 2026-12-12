package org.bayoumebytes.ledgerflow.features.auth.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.*
import io.ktor.http.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.bayoumebytes.ledgerflow.core.network.*
import org.bayoumebytes.ledgerflow.features.auth.data.dto.*

interface RegistrationGateway {
    suspend fun register(request: RegisterRequest): User
    suspend fun verifyEmail(email: String, code: String) { error("Email verification is unavailable.") }
    suspend fun resendVerification(email: String) { error("Email verification is unavailable.") }
    suspend fun signIn(identifier: String, password: String): LoginResponse
    suspend fun finishCompany(userId: String, request: CreateCompanyRequest): LoginResponse
    suspend fun hasCompanyAttempt(userId: String): Boolean = false
}

class SetupSignInRequired : IllegalStateException("Sign in again to finish company setup.")

class CompanySetupUnconfirmed : IllegalStateException(
    "Company creation could not be confirmed. Check company status before trying again.")

/** Company creation has no idempotency contract. A protected per-user marker prevents blind reposts. */
class RegistrationRepository(
    private val client: HttpClient, private val baseUrl: String,
    private val auth: AuthenticationGateway,
    private val storeForUser: (String) -> SessionStore = { createSessionStore("company-setup:${baseUrl.trimEnd('/')}:$it") },
) : RegistrationGateway {
    private val mutex = Mutex()
    private val json = Json { ignoreUnknownKeys = true }
    override suspend fun register(request: RegisterRequest): User {
        val response = client.post("${baseUrl.trimEnd('/')}/auth/register") {
            contentType(ContentType.Application.Json); setBody(request)
        }
        response.requireApiSuccess("Account creation failed.")
        return response.body()
    }
    override suspend fun verifyEmail(email: String, code: String) {
        val response = client.post("${baseUrl.trimEnd('/')}/auth/email/verify") {
            contentType(ContentType.Application.Json); setBody(emailVerificationBody(email, code))
        }
        response.requireApiSuccess("Verification failed.")
    }
    override suspend fun resendVerification(email: String) {
        val response = client.post("${baseUrl.trimEnd('/')}/auth/email/resend") {
            contentType(ContentType.Application.Json); setBody(emailResendBody(email))
        }
        response.requireApiSuccess("Could not resend verification code.")
    }
    override suspend fun signIn(identifier: String, password: String) = auth.login(identifier, password)
    override suspend fun hasCompanyAttempt(userId: String) = storeForUser(userId).read()?.takeUnless { it == "[]" } != null

    override suspend fun finishCompany(userId: String, request: CreateCompanyRequest): LoginResponse = mutex.withLock {
        val identity = auth.me() ?: throw SetupSignInRequired()
        if (identity.user.id != userId) throw SetupSignInRequired()
        val store = storeForUser(userId)
        if (identity.activeCompany != null) { store.clear(); return@withLock identity }
        val saved = store.read()?.takeUnless { it == "[]" }
        if (saved != null) {
            // An earlier POST may have committed, including if the app was killed before reading its response.
            // Confirm through the authoritative company list before deciding whether a retry is safe.
            val existing = listCompanies().firstOrNull()
            if (existing != null) {
                store.clear()
                return@withLock confirmedIdentity(identity, existing)
            }
            // No company exists, so the previous POST did not commit. The form may safely retry.
            store.clear()
        }
        require(request.companyName.isNotBlank())
        store.write(json.encodeToString(CompanySetupAttempt()))
        // Keep the marker even on cancellation or timeout.
        val response = client.post("${baseUrl.trimEnd('/')}/companies") {
            contentType(ContentType.Application.Json); setBody(request)
        }
        if (!response.status.isSuccess()) {
            if (response.status == HttpStatusCode.Conflict) {
                val existing = listCompanies().firstOrNull()
                if (existing != null) {
                    store.clear()
                    return@withLock confirmedIdentity(identity, existing)
                }
            }
            // Definite validation/auth/rate-limit rejections have not created a company.
            if (response.status.value in setOf(400, 401, 403, 404, 422, 429)) store.clear()
            response.requireApiSuccess("Company creation failed.")
        }
        val companyId = try {
            response.body<RegisteredCompany>().id
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // The POST succeeded. Confirm membership even if its response body could not be read.
            null
        }
        if (companyId != null) store.write(json.encodeToString(CompanySetupAttempt(companyId)))
        val updated = auth.me() ?: throw SetupSignInRequired()
        if (updated.user.id != userId) throw SetupSignInRequired()
        val activeCompany = updated.activeCompany ?: listCompanies().firstOrNull()?.let { existing ->
            store.clear()
            return@withLock confirmedIdentity(updated, existing)
        } ?: throw CompanySetupUnconfirmed()
        if (companyId != null && activeCompany.id != companyId) throw CompanySetupUnconfirmed()
        store.clear()
        updated
    }

    private suspend fun listCompanies(): List<RegisteredCompany> {
        val response = client.get("${baseUrl.trimEnd('/')}/companies")
        response.requireApiSuccess("Could not confirm company setup.")
        return response.body<CompanyListResponse>().data
    }

    private fun confirmedIdentity(identity: LoginResponse, company: RegisteredCompany): LoginResponse =
        identity.copy(
            activeCompany = identity.activeCompany ?: ActiveCompanyDto(company.id, company.companyName, "OWNER"),
        )
}

private fun emailVerificationBody(identifier: String, code: String): Map<String, String> =
    if (identifier.contains('@')) mapOf("email" to identifier.trim(), "code" to code.trim())
    else mapOf("username" to identifier.trim(), "code" to code.trim())

private fun emailResendBody(identifier: String): Map<String, String> =
    if (identifier.contains('@')) mapOf("email" to identifier.trim())
    else mapOf("username" to identifier.trim())
