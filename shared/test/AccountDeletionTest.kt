@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class, io.ktor.utils.io.InternalAPI::class)

package org.bayoumebytes.ledgerflow.features.auth

import androidx.lifecycle.viewModelScope
import io.ktor.client.HttpClient
import io.ktor.client.engine.*
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.http.content.OutgoingContent
import io.ktor.serialization.kotlinx.json.json
import io.ktor.util.date.GMTDate
import io.ktor.utils.io.ByteReadChannel
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.*
import kotlinx.serialization.json.*
import org.bayoumebytes.ledgerflow.core.network.SessionStore
import org.bayoumebytes.ledgerflow.features.auth.data.*
import org.bayoumebytes.ledgerflow.features.auth.data.dto.*
import org.bayoumebytes.ledgerflow.features.auth.presentation.deletion.*
import kotlin.test.*

class AccountDeletionTest {
    private val models = mutableListOf<DeleteAccountViewModel>()

    @BeforeTest fun setDispatcher() { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    @AfterTest fun clearDispatcher() { models.forEach { it.viewModelScope.cancel() }; Dispatchers.resetMain() }

    private class Auth : AuthenticationGateway {
        var signedIn = true
        var offline = false
        var cleared = false
        override suspend fun login(identifier: String, password: String) = error("unused")
        override suspend fun me(): LoginResponse? {
            if (offline) error("offline")
            return if (signedIn) LoginResponse(User("user-a", "Jane", "jane", "j@example.test", "1", "", ""), null) else null
        }
        override suspend fun logout() = error("unused")
        override suspend fun clearSession() { cleared = true }
    }

    private class Store : SessionStore {
        var saved: String? = "pending"
        override suspend fun read() = saved
        override suspend fun write(value: String) { saved = value }
        override suspend fun clear() { saved = null }
    }

    private class Engine(val action: (HttpRequestData) -> Pair<Int, String>) : HttpClientEngineBase("deletion-test") {
        override val config = HttpClientEngineConfig()
        override suspend fun execute(data: HttpRequestData): HttpResponseData {
            val (status, body) = action(data)
            return HttpResponseData(
                HttpStatusCode.fromValue(status), GMTDate(), headersOf(HttpHeaders.ContentType, "application/problem+json"),
                HttpProtocolVersion.HTTP_1_1, ByteReadChannel(body.encodeToByteArray()), callContext(),
            )
        }
    }

    private val auth = Auth()
    private val store = Store()
    private val bodies = mutableListOf<JsonObject>()

    private fun model(vararg replies: () -> Pair<Int, String>): DeleteAccountViewModel {
        val queue = ArrayDeque(replies.toList())
        val client = HttpClient(Engine { data ->
            assertEquals(HttpMethod.Post, data.method)
            assertEquals("/api/v1/auth/account/delete", data.url.encodedPath)
            val body = (data.body as OutgoingContent.ByteArrayContent).bytes().decodeToString()
            bodies += Json.parseToJsonElement(body).jsonObject
            queue.removeFirst()()
        }) {
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        }
        val repository = AccountDeletionRepository(client, "https://example.test/api/v1/", auth) { store }
        return DeleteAccountViewModel(repository, "user-a").also { models += it }
    }

    private fun problem(status: Int, code: String, extra: String = "") =
        status to """{"status":$status,"code":"$code","detail":"x"$extra}"""

    @Test fun successClearsTheSessionAndLocalAccountState() = runTest {
        val model = model({ 204 to "" })
        model.submit("secret pass")
        model.state.first { it.outcome == DeletionOutcome.DELETED }
        assertTrue(auth.cleared)
        assertNull(store.saved)
        assertEquals(setOf("password"), bodies.single().keys)
    }

    @Test fun wrongPasswordKeepsTheAccountSignedIn() = runTest {
        val model = model({ problem(403, "ACCOUNT_PASSWORD_INCORRECT") })
        model.submit("wrong")
        val state = model.state.first { !it.busy && it.error != null }
        assertEquals("Incorrect password.", state.error)
        assertNull(state.outcome)
        assertFalse(auth.cleared)
    }

    @Test fun companyNeedsASecondExplicitConfirmation() = runTest {
        val model = model(
            { problem(409, "COMPANY_DELETION_CONFIRMATION_REQUIRED", ""","otherMemberCount":3""") },
            { 204 to "" },
        )
        model.submit("secret pass")
        assertEquals(3, model.state.first { it.otherMemberCount != null }.otherMemberCount)
        assertEquals(1, bodies.size)
        assertFalse(auth.cleared)
        model.confirmCompanyDeletion()
        model.state.first { it.outcome == DeletionOutcome.DELETED }
        assertEquals(true, bodies.last().getValue("confirmDeleteCompany").jsonPrimitive.boolean)
        assertEquals("secret pass", bodies.last().getValue("password").jsonPrimitive.content)
    }

    @Test fun networkFailureChecksTheSessionAndNeverResends() = runTest {
        val model = model({ error("connection lost") })
        auth.offline = true
        model.submit("secret pass")
        model.state.first { it.uncertain && !it.busy }
        model.submit("secret pass")
        model.dismiss()
        assertTrue(model.state.value.uncertain)
        auth.offline = false
        model.checkStatus()
        val state = model.state.first { !it.uncertain && !it.busy }
        assertEquals("Your account is still active. You can try again.", state.error)
        assertEquals(1, bodies.size)
        assertFalse(auth.cleared)
    }

    @Test fun serverFaultShowsTheReferenceForTheServerLog() = runTest {
        val model = model({ problem(500, "REQUEST_FAILED", ""","traceId":"trace-1"""") })
        model.submit("secret pass")
        val state = model.state.first { !it.busy && it.error != null }
        assertEquals("The server could not delete your account. It is still active. Reference: trace-1", state.error)
        assertNull(state.outcome)
        assertFalse(auth.cleared)
    }

    @Test fun lostReplyWithNoSessionReturnsToSignInWithoutClaimingSuccess() = runTest {
        val model = model({ auth.signedIn = false; error("reply lost") })
        model.submit("secret pass")
        model.state.first { it.outcome == DeletionOutcome.UNCONFIRMED }
        assertTrue(auth.cleared)
        assertEquals(1, bodies.size)
    }
}
