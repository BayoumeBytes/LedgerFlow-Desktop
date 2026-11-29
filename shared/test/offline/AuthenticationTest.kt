@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
package org.bayoumebytes.ledgerflow.core.offline

import io.ktor.http.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.first
import org.bayoumebytes.ledgerflow.core.network.*
import org.bayoumebytes.ledgerflow.core.sync.*
import org.bayoumebytes.ledgerflow.features.auth.data.*
import org.bayoumebytes.ledgerflow.features.auth.data.dto.*
import org.bayoumebytes.ledgerflow.features.auth.presentation.login.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import kotlin.test.*

class AuthenticationTest {
    private val models = mutableListOf<LoginViewModel>()
    @BeforeTest fun setupDispatcher() { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    @AfterTest fun cleanupDispatcher() { models.forEach { it.viewModelScope.cancel() }; Dispatchers.resetMain() }
    private val identity = LoginResponse(User("user-a", "Test User", "test", "test@example.test", "+96100000000", "2026-11-28", "2026-11-28"), ActiveCompanyDto("company-a", "Test Company", "OWNER"))
    private class Auth(var identity: LoginResponse?) : AuthenticationGateway {
        var remote: LoginResponse? = identity
        var failure: Exception? = null; var offlineLogout = false; var clears = 0
        override suspend fun login(identifier: String, password: String) = identity!!
        override suspend fun me(): LoginResponse? { failure?.let { throw it }; identity = remote; return remote }
        override suspend fun logout() { if (offlineLogout) error("network unavailable") }
        override suspend fun cachedIdentity() = identity
        override suspend fun saveIdentity(identity: LoginResponse) { this.identity = identity }
        override suspend fun forgetIdentity() { identity = null }
        override suspend fun clearSession() { clears++; identity = null; remote = null }
    }
    private var syncStatusRequests = 0
    private val noSync = object : SyncGateway {
        override suspend fun status(): SyncStatusDto {
            syncStatusRequests++
            error("fixture has no sync service")
        }
        override suspend fun bootstrap(): BootstrapDto = error("not active")
        override suspend fun feed(endpoint: String, after: String?): FeedPage = error("not active")
        override suspend fun detail(path: String): JsonObject = error("not active")
        override suspend fun events(after: String): EventPage = error("not active")
    }
    @Test fun loginSendsExactlyOneIdentifierField() {
        val body = Json.parseToJsonElement(Json.encodeToString(LoginRequest("test", "never-persist-this"))).jsonObject
        assertEquals(setOf("identifier", "password"), body.keys)
    }
    @Test fun startupOfflineUsesOnlyPersistedOwnIdentityAndReconnectRevalidates() = runBlocking {
        val auth = Auth(identity).apply { failure = IllegalStateException("offline") }
        val runtime = OfflineRuntime()
        val vm = LoginViewModel(auth, OfflineDatabase(MemorySnapshotStore()), runtime, noSync).also { models += it }
        val offline = withTimeout(5_000) { vm.state.first { it is AuthState.SignedIn } as AuthState.SignedIn }
        assertTrue(offline.offline); assertFalse(runtime.state.value.validated)
        assertEquals("user-a", runtime.state.value.scope?.userId)
        auth.failure = null; vm.reconnect()
        withTimeout(5_000) { vm.state.first { it is AuthState.SignedIn && !it.offline } }
        assertTrue(runtime.state.value.validated)
    }
    @Test fun unauthorizedDoesNotFallBackToCachedIdentity() = runBlocking {
        val auth = Auth(identity).apply { failure = ApiHttpException(401, "Unauthorized") }
        val runtime = OfflineRuntime(); val vm = LoginViewModel(auth, OfflineDatabase(MemorySnapshotStore()), runtime, noSync).also { models += it }
        withTimeout(5_000) { vm.state.first { it is AuthState.Error || it == AuthState.SignedOut } }
        assertNull(runtime.state.value.scope); assertNull(auth.identity)
    }
    @Test fun offlineLogoutImmediatelyLocksAccessAndExplainsUnconfirmedServerLogout() = runBlocking {
        val auth = Auth(identity).apply { offlineLogout = true }
        val runtime = OfflineRuntime(); val vm = LoginViewModel(auth, OfflineDatabase(MemorySnapshotStore()), runtime, noSync).also { models += it }
        withTimeout(5_000) { vm.state.first { it is AuthState.SignedIn } }
        vm.signOut()
        assertNull(runtime.state.value.scope)
        val error = withTimeout(5_000) { vm.state.first { it is AuthState.Error } as AuthState.Error }
        assertTrue(error.message.contains("could not be confirmed")); assertNull(auth.identity)
    }
    @Test fun sessionCookieSurvivesRestartButExpiresWithoutSlidingAndKeepsHostSecurity() = runBlocking {
        val disk = MemorySnapshotStore(); val origin = Url("https://example.test"); var now = 1_000_000L
        val first = PersistentCookiesStorage(origin, disk) { now }
        first.addCookie(Url("https://example.test/api/v1/auth/login"), Cookie("__Host-session", "opaque:signed%2Fvalue", path = "/", secure = true, httpOnly = true))
        now += 12 * 60 * 60 * 1_000L
        val restarted = PersistentCookiesStorage(origin, disk) { now }
        assertEquals("opaque:signed%2Fvalue", restarted.get(Url("https://example.test/api/v1/auth/session")).single().value)
        restarted.addCookie(Url("https://example.test/api/v1/auth/session"), Cookie("__Host-session", "opaque:signed%2Fvalue", maxAge = 86_400, path = "/", secure = true))
        assertTrue(restarted.get(Url("http://example.test/api/v1/auth/session")).isEmpty())
        assertTrue(restarted.get(Url("https://sub.example.test/api/v1/auth/session")).isEmpty())
        now += 12 * 60 * 60 * 1_000L
        assertTrue(PersistentCookiesStorage(origin, disk) { now }.get(Url("https://example.test/api/v1/auth/session")).isEmpty())
    }
    @Test fun retryAfterSupportsSecondsAndHttpDates() {
        assertEquals(5_000L, retryAfterMillis("5", 0))
        assertEquals(60_000L, retryAfterMillis("Thu, 01 Jan 1970 00:01:00 GMT", 0))
        assertNull(retryAfterMillis("invalid", 0))
    }
    @Test fun forbiddenQuarantinesCachedRowsAndRefreshesTheCompanyRole() = runBlocking {
        val auth = Auth(identity); val runtime = OfflineRuntime(); val database = OfflineDatabase(MemorySnapshotStore())
        val vm = LoginViewModel(auth, database, runtime, noSync).also { models += it }
        withTimeout(5_000) { vm.state.first { it is AuthState.SignedIn } }
        val scoped = runtime.state.value.scope!!
        database.commit(scoped, CachePartition(bootstrapped = true, records = mapOf("customers" to mapOf("old" to CachedRecord(buildJsonObject { put("id", "old") })))))
        auth.remote = identity.copy(activeCompany = identity.activeCompany!!.copy(role = "VIEWER"))
        runtime.failed(403)
        withTimeout(5_000) { vm.state.first { it is AuthState.SignedIn && it.session.activeCompany?.role == "VIEWER" } }
        assertTrue(database.partition(scoped).records.isEmpty())
        assertEquals("VIEWER", runtime.state.value.role)
    }
    @Test fun companyCacheSyncRequiresExplicitRequest() = runBlocking {
        val auth = Auth(identity)
        val vm = LoginViewModel(auth, OfflineDatabase(MemorySnapshotStore()), OfflineRuntime(), noSync).also { models += it }
        withTimeout(5_000) { vm.state.first { it is AuthState.SignedIn } }
        assertEquals(0, syncStatusRequests)
        vm.syncOfflineCache()
        assertEquals(1, syncStatusRequests)
    }

    @Test fun nullCompanyDoesNotStartCompanySynchronization() = runBlocking {
        val auth = Auth(identity.copy(activeCompany = null)); val runtime = OfflineRuntime()
        val vm = LoginViewModel(auth, OfflineDatabase(MemorySnapshotStore()), runtime, noSync).also { models += it }
        withTimeout(5_000) { vm.state.first { it is AuthState.SignedIn } }
        assertNull(runtime.state.value.scope)
        assertTrue(runtime.state.value.validated)
    }

}
