package org.bayoumebytes.ledgerflow.features.auth.data

import io.ktor.client.HttpClient
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlinx.serialization.Serializable
import org.bayoumebytes.ledgerflow.core.network.SessionStore
import org.bayoumebytes.ledgerflow.core.network.createSessionStore
import org.bayoumebytes.ledgerflow.core.network.requireApiSuccess

interface AccountDeletionGateway {
    /** Sends the request once. Returns only when the server confirmed the deletion. */
    suspend fun delete(password: String, confirmDeleteCompany: Boolean)

    suspend fun isSignedIn(): Boolean

    /** Drops the stored session and anything else this device kept for the account. */
    suspend fun forget(userId: String)
}

@Serializable
private class DeleteAccountRequest(val password: String, val confirmDeleteCompany: Boolean? = null)

class AccountDeletionRepository(
    private val client: HttpClient,
    private val baseUrl: String,
    private val auth: AuthenticationGateway,
    private val companySetupStore: (String) -> SessionStore = { createSessionStore("company-setup:${baseUrl.trimEnd('/')}:$it") },
) : AccountDeletionGateway {
    override suspend fun delete(password: String, confirmDeleteCompany: Boolean) {
        val response = client.post("${baseUrl.trimEnd('/')}/auth/account/delete") {
            contentType(ContentType.Application.Json)
            setBody(DeleteAccountRequest(password, confirmDeleteCompany.takeIf { it }))
        }
        response.requireApiSuccess("Could not delete your account.")
        check(response.status == HttpStatusCode.NoContent) { "The server did not confirm the deletion." }
    }

    override suspend fun isSignedIn() = auth.me() != null

    override suspend fun forget(userId: String) {
        auth.clearSession()
        companySetupStore(userId).clear()
    }
}
