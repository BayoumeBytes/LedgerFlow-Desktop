@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class, io.ktor.utils.io.InternalAPI::class)
package org.bayoumebytes.ledgerflow.features.auth

import androidx.lifecycle.viewModelScope
import io.ktor.client.HttpClient
import io.ktor.client.engine.*
import io.ktor.client.request.*
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.*
import io.ktor.util.date.GMTDate
import io.ktor.utils.io.ByteReadChannel
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import org.bayoumebytes.ledgerflow.core.network.*
import org.bayoumebytes.ledgerflow.core.offline.*
import org.bayoumebytes.ledgerflow.features.auth.data.*
import org.bayoumebytes.ledgerflow.features.auth.data.dto.*
import org.bayoumebytes.ledgerflow.features.auth.presentation.registration.*
import kotlin.test.*

class RegistrationTest {
    private val account = AccountForm(" Jane ", " Doe ", " jane@example.test ", " jane ", " +961123456 ", "secret", "secret")
    private val user = User("user-a", "Jane Doe", "jane", "jane@example.test", "+961123456", "2026-11-29", "2026-11-29")
    private val company = ActiveCompanyDto("company-a", "Jane Trading", "OWNER")
    private val models = mutableListOf<RegistrationViewModel>()
    @BeforeTest fun setDispatcher() { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    @AfterTest fun clearDispatcher() { models.forEach { it.viewModelScope.cancel() }; Dispatchers.resetMain() }

    @Test fun requiredFieldsAndContractAreExact() {
        assertNull(account.validationError())
        assertNotNull(account.copy(phoneNumber = "").validationError())
        assertNotNull(account.copy(confirmation = "different").validationError())
        assertNotNull(account.copy(email = "bad").validationError())
        assertNotNull(CompanyForm().validationError())
        assertNull(CompanyForm(name = "Jane Trading").validationError())
        val body = Json.parseToJsonElement(Json.encodeToString(account.request())).jsonObject
        assertEquals(setOf("firstName", "lastName", "email", "username", "password", "phoneNumber"), body.keys)
        assertEquals("Jane", body.getValue("firstName").jsonPrimitive.content)
        val companyBody = Json.parseToJsonElement(Json.encodeToString(CompanyForm(name = " Jane Trading ").request())).jsonObject
        assertEquals(setOf("companyName"), companyBody.keys)
        assertFalse(account.toString().contains("secret"))
        assertFalse(account.request().toString().contains("secret"))
    }

    private inner class Gateway : RegistrationGateway {
        val calls = mutableListOf<String>()
        val registration = CompletableDeferred<Unit>()
        var failure: Exception? = null
        override suspend fun register(request: RegisterRequest): User { calls += "register"; registration.await(); return user }
        override suspend fun signIn(identifier: String, password: String): LoginResponse { calls += "login"; return LoginResponse(user, null) }
        override suspend fun finishCompany(userId: String, request: CreateCompanyRequest): LoginResponse {
            calls += "company"; failure?.let { throw it }; return LoginResponse(user, company)
        }
    }
    private fun model(gateway: Gateway) = RegistrationViewModel(gateway).also { models += it; it.account(account); it.company(CompanyForm(name = "Jane Trading")) }

    @Test fun bothFormsAreCollectedBeforeAccountCreationAndDoubleTapCannotRegisterTwice() = runTest {
        val gateway = Gateway(); val model = model(gateway); var completed = 0
        model.next()
        assertTrue(gateway.calls.isEmpty())
        assertTrue(model.state.value.companyStep)
        model.submit { completed++ }; model.submit { completed++ }
        runCurrent()
        assertEquals(listOf("register"), gateway.calls)
        assertEquals(0, completed)
        gateway.registration.complete(Unit); runCurrent()
        assertEquals(listOf("register", "login", "company"), gateway.calls)
        assertEquals(1, completed)
        assertEquals(RegistrationPhase.COMPLETE, model.state.value.phase)
        assertEquals("", model.state.value.account.password)
    }
    @Test fun companyFailureNeverRepeatsAccountCreationAndKeepsWorkspaceClosed() = runTest {
        val gateway = Gateway().apply { registration.complete(Unit); failure = CompanySetupUnconfirmed() }
        val model = model(gateway); var completed = false
        model.submit { completed = true }; runCurrent()
        assertFalse(completed)
        assertEquals(RegistrationPhase.CHECK_COMPANY, model.state.value.phase)
        assertEquals("", model.state.value.account.password)
        gateway.failure = null
        model.submit { completed = true }; runCurrent()
        assertTrue(completed)
        assertEquals(listOf("register", "login", "company", "company"), gateway.calls)
    }
    @Test fun uncertainRegistrationRequiresSignInInsteadOfAnotherPost() = runTest {
        val gateway = object : RegistrationGateway {
            var posts = 0
            override suspend fun register(request: RegisterRequest): User { posts++; error("response lost") }
            override suspend fun signIn(identifier: String, password: String): LoginResponse = error("unexpected")
            override suspend fun finishCompany(userId: String, request: CreateCompanyRequest): LoginResponse = error("unexpected")
        }
        val model = RegistrationViewModel(gateway).also { models += it; it.account(account); it.company(CompanyForm(name = "Jane Trading")) }
        model.submit { fail("unconfirmed") }; runCurrent()
        model.submit { fail("unconfirmed") }; runCurrent()
        assertEquals(1, gateway.posts)
        assertEquals(RegistrationPhase.SIGN_IN_REQUIRED, model.state.value.phase)
    }

    private class Store : SessionStore {
        var saved: String? = null
        override suspend fun read() = saved
        override suspend fun write(value: String) { saved = value }
        override suspend fun clear() { saved = null }
    }
    private inner class Auth : AuthenticationGateway {
        var identity: LoginResponse? = LoginResponse(user, null)
        override suspend fun login(identifier: String, password: String) = identity!!
        override suspend fun me() = identity
        override suspend fun logout() {}
        override suspend fun cachedIdentity() = identity
        override suspend fun saveIdentity(identity: LoginResponse) { this.identity = identity }
        override suspend fun forgetIdentity() { identity = null }
        override suspend fun clearSession() { identity = null }
    }
    private class Engine(val action: suspend (HttpRequestData) -> Pair<Int, String>) : HttpClientEngineBase("registration-test") {
        override val config = HttpClientEngineConfig()
        override suspend fun execute(data: HttpRequestData): HttpResponseData {
            val (status, body) = action(data)
            return HttpResponseData(HttpStatusCode.fromValue(status), GMTDate(), headersOf(HttpHeaders.ContentType, "application/json"), HttpProtocolVersion.HTTP_1_1, ByteReadChannel(body.encodeToByteArray()), callContext())
        }
    }
    private val base = "https://example.test/api/v1/"
    private fun client(action: suspend (HttpRequestData) -> Pair<Int, String>): HttpClient {
        val database = OfflineDatabase(Store())
        return HttpClient(OfflineHttpEngine(Engine(action), database, OfflineRuntime(), WriteJournal(database), Url(base))) {
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        }
    }
    @Test fun uncertainCompanyPostIsNotRepeatedAfterProcessRestartAndRecoveryRechecksMembership() = runTest {
        val store = Store(); val auth = Auth(); var posts = 0
        client { posts++; error("timeout after commit") }.use { client ->
            val repository = RegistrationRepository(client, base, auth) { store }
            assertFailsWith<IllegalStateException> { repository.finishCompany(user.id, CreateCompanyRequest("Jane Trading")) }
            assertNotNull(store.saved)
            assertFalse(store.saved!!.contains("secret"))
            val restarted = RegistrationRepository(client, base, auth) { store }
            assertFailsWith<CompanySetupUnconfirmed> { restarted.finishCompany(user.id, CreateCompanyRequest("Jane Trading")) }
            assertEquals(1, posts)
            auth.identity = LoginResponse(user, company)
            assertEquals(company.id, restarted.finishCompany(user.id, CreateCompanyRequest("Jane Trading")).activeCompany?.id)
            assertNull(store.saved)
            assertEquals(1, posts)
        }
    }
    @Test fun companySetupUsesSharedClientWithoutCompanyScopeAndRequiresConfirmedMembership() = runTest {
        val auth = Auth(); val store = Store(); var posts = 0
        client { data ->
            assertEquals("/api/v1/companies", data.url.encodedPath)
            assertEquals(HttpMethod.Post, data.method)
            posts++
            auth.identity = LoginResponse(user, company)
            201 to """{"id":"company-a","companyName":"Jane Trading","address":null}"""
        }.use { client ->
            val repository = RegistrationRepository(client, base, auth) { store }
            assertEquals(company.id, repository.finishCompany(user.id, CreateCompanyRequest("Jane Trading")).activeCompany?.id)
            assertEquals(1, posts)
            assertNull(store.saved)
        }
    }
    @Test fun unreadableSuccessfulCompanyResponseCanBeConfirmedByMembership() = runTest {
        val auth = Auth(); val store = Store(); var posts = 0
        client {
            posts++
            auth.identity = LoginResponse(user, company)
            201 to "{}"
        }.use { client ->
            val repository = RegistrationRepository(client, base, auth) { store }
            assertEquals(company.id, repository.finishCompany(user.id, CreateCompanyRequest("Jane Trading")).activeCompany?.id)
            assertEquals(1, posts)
            assertNull(store.saved)
        }
    }
    @Test fun successfulCompanyPostWithoutActiveMembershipDoesNotFinishOrPostAgain() = runTest {
        val auth = Auth(); val store = Store(); var posts = 0
        client { posts++; 201 to """{"id":"company-a","companyName":"Jane Trading"}""" }.use { client ->
            val repository = RegistrationRepository(client, base, auth) { store }
            assertFailsWith<CompanySetupUnconfirmed> { repository.finishCompany(user.id, CreateCompanyRequest("Jane Trading")) }
            assertFailsWith<CompanySetupUnconfirmed> { repository.finishCompany(user.id, CreateCompanyRequest("Jane Trading")) }
            assertEquals(1, posts)
        }
    }
    @Test fun pendingCompanySetupRestoresStatusCheckWithoutPasswordOrCompanyForm() = runTest {
        val gateway = object : RegistrationGateway {
            override suspend fun hasCompanyAttempt(userId: String) = true
            override suspend fun register(request: RegisterRequest): User = error("unexpected")
            override suspend fun signIn(identifier: String, password: String): LoginResponse = error("unexpected")
            override suspend fun finishCompany(userId: String, request: CreateCompanyRequest) = LoginResponse(user, company)
        }
        val model = RegistrationViewModel(gateway, user.id).also { models += it }
        runCurrent()
        assertEquals(RegistrationPhase.CHECK_COMPANY, model.state.value.phase)
        assertEquals("", model.state.value.account.password)
        assertEquals("", model.state.value.company.name)
        var completed = false
        model.submit { completed = true }; runCurrent()
        assertTrue(completed)
    }
    @Test fun companySetupAttributeCannotBypassFinancialScopeChecks() = runTest {
        client { error("must not reach server") }.use { client ->
            assertFailsWith<IllegalArgumentException> {
                client.post("${base}invoices") { attributes.put(CompanySetupRequest, true) }
            }
        }
    }
    @Test fun onboardingCannotCreateCompanyForAnotherSignedInAccount() = runTest {
        client { error("must not send") }.use { client ->
            val repository = RegistrationRepository(client, base, Auth()) { Store() }
            assertFailsWith<IllegalStateException> { repository.finishCompany("other-user", CreateCompanyRequest("Jane Trading")) }
        }
    }
}
