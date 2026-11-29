package org.bayoumebytes.ledgerflow.features.auth.presentation.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.bayoumebytes.ledgerflow.core.network.*
import org.bayoumebytes.ledgerflow.core.offline.*
import org.bayoumebytes.ledgerflow.core.sync.*
import org.bayoumebytes.ledgerflow.features.auth.data.*
import org.bayoumebytes.ledgerflow.features.auth.data.dto.LoginResponse
import kotlin.random.Random

class LoginViewModel(
    private val authApi: AuthenticationGateway,
    private val database: OfflineDatabase = OfflineServices.database,
    private val runtime: OfflineRuntime = OfflineServices.runtime,
    gateway: SyncGateway = HttpSyncGateway(ApiClient.httpClient, ApiConfig.BASE_URL),
) : ViewModel() {
    private val mutableState = MutableStateFlow<AuthState>(AuthState.CheckingSession)
    val state = mutableState.asStateFlow()
    private var active = false
    private var polling: Job? = null
    private var authJob: Job? = null
    private var needsOnlineIdentity = false
    private val validation = kotlinx.coroutines.sync.Mutex()
    private val sync = SyncEngine(gateway, database,
        { runtime.state.value.scope == it && runtime.state.value.validated },
        { validateSession()?.let(::scopeFor) }, authorizationVersion = { runtime.state.value.epoch })

    init {
        checkSession()
        viewModelScope.launch {
            runtime.authFailures.collect { status ->
                val previous = (state.value as? AuthState.SignedIn)?.session?.let(::scopeFor)
                if (status == 401) {
                    polling?.cancel(); authJob?.cancel(); runtime.lock()
                    authApi.clearSession(); mutableState.value = AuthState.SignedOut
                } else {
                    polling?.cancel()
                    needsOnlineIdentity = true
                    runtime.lock("Refreshing permissions")
                    mutableState.value = AuthState.CheckingSession
                    if (previous != null) database.quarantine(previous)
                    authApi.forgetIdentity()
                    checkSession()
                }
            }
        }
    }
    private fun scopeFor(identity: LoginResponse): CacheScope? = identity.activeCompany?.let {
        CacheScope(ApiConfig.BASE_URL.trimEnd('/'), identity.user.id, it.id)
    }
    private suspend fun validateSession(): LoginResponse? {
        validation.lock()
        try {
            val previous = (state.value as? AuthState.SignedIn)?.session
            try {
                val identity = authApi.me()
                if (identity == null) { runtime.lock(); mutableState.value = AuthState.SignedOut; return null }
                val oldScope = previous?.let(::scopeFor)
                val nextScope = scopeFor(identity)
                if (oldScope != null && oldScope == nextScope && previous.activeCompany?.role != identity.activeCompany?.role) {
                    runtime.lock("Refreshing permissions")
                    database.quarantine(oldScope)
                }
                needsOnlineIdentity = false
                runtime.select(nextScope, validated = true, role = identity.activeCompany?.role)
                mutableState.value = AuthState.SignedIn(identity)
                return identity
            } catch (e: CancellationException) { throw e } catch (e: Exception) {
                if (e is ApiHttpException && e.statusCode in listOf(401, 403)) {
                    runtime.lock()
                    previous?.let(::scopeFor)?.let { database.quarantine(it) }
                    if (e.statusCode == 401) authApi.clearSession() else authApi.forgetIdentity()
                    needsOnlineIdentity = e.statusCode == 403
                    mutableState.value = AuthState.Error("Session or permissions changed. Sign in again.")
                    return null
                }
                // Only transport/5xx/429 failures permit offline access; malformed 200 responses do not erase identity.
                val cached = if (!needsOnlineIdentity && (e !is ApiHttpException || e.statusCode >= 500 || e.statusCode == 429)) {
                    try { authApi.cachedIdentity() } catch (cancelled: CancellationException) { throw cancelled } catch (_: Exception) { null }
                } else null
                if (cached != null) {
                    runtime.select(scopeFor(cached), validated = false, role = cached.activeCompany?.role)
                    mutableState.value = AuthState.SignedIn(cached, offline = true)
                    return cached
                }
                runtime.lock("Server unavailable")
                mutableState.value = AuthState.Error("Could not verify your session. Connect to the server and try again.")
                return null
            }
        } finally { validation.unlock() }
    }
    fun checkSession() {
        val previous = authJob
        previous?.cancel()
        authJob = viewModelScope.launch {
            previous?.join()
            if (state.value == AuthState.CheckingSession) {
                val cached = try { authApi.cachedIdentity() } catch (e: CancellationException) { throw e } catch (_: Exception) { null }
                if (cached != null && !needsOnlineIdentity) {
                    runtime.select(scopeFor(cached), validated = false, role = cached.activeCompany?.role)
                    mutableState.value = AuthState.SignedIn(cached, offline = true)
                }
            }
            validateSession()
            if (active) startPolling()
        }
    }
    fun resume() { active = true; runtime.offline(); checkSession() }
    fun pause() { active = false; polling?.cancel(); polling = null; runtime.syncing(false) }
    private fun startPolling() {
        polling?.cancel()
        if (state.value !is AuthState.SignedIn) return
        polling = viewModelScope.launch {
            var failures = 0
            while (active && isActive) {
                var wait = 10_000L
                try {
                    val identity = validateSession() ?: break
                    val scope = scopeFor(identity)
                    if (scope != null && runtime.state.value.validated) {
                        val previous = database.partition(scope)
                        runtime.syncing(true)
                        sync.catchUp(scope)
                        val updated = database.partition(scope)
                        if (!previous.bootstrapped || previous.cursor != updated.cursor) runtime.dataChanged()
                    }
                    failures = if (runtime.state.value.offline) failures + 1 else 0
                } catch (e: CancellationException) { throw e } catch (e: Exception) {
                    failures++
                    if (e is ApiHttpException && e.statusCode == 429) wait = maxOf(wait, e.retryAfterMillis ?: wait)
                    if (runtime.state.value.scope != null) runtime.offline()
                } finally { runtime.syncing(false) }
                if (failures > 0) wait = maxOf(wait, (1_000L shl failures.coerceAtMost(6)) + Random.nextLong(1_000))
                delay(wait)
            }
        }
    }
    fun signIn(identifier: String, password: String) {
        if (state.value is AuthState.SigningIn) return
        if (identifier.isBlank() || password.isBlank()) { mutableState.value = AuthState.Error("Enter your username or email and password."); return }
        polling?.cancel()
        val previous = authJob
        previous?.cancel(); runtime.lock()
        mutableState.value = AuthState.SigningIn
        authJob = viewModelScope.launch {
            previous?.join()
            mutableState.value = AuthState.SigningIn
            try {
                val identity = authApi.login(identifier.trim(), password)
                needsOnlineIdentity = false
                runtime.select(scopeFor(identity), validated = true, role = identity.activeCompany?.role)
                mutableState.value = AuthState.SignedIn(identity)
                if (active) startPolling()
            } catch (e: CancellationException) { throw e } catch (_: InvalidCredentialsException) {
                mutableState.value = AuthState.Error("Incorrect username/email or password.")
            } catch (_: Exception) {
                mutableState.value = AuthState.Error("Could not sign in. Check your connection and try again.")
            }
        }
    }
    /** Re-read the cookie session and membership before opening a newly created workspace. */
    fun finishRegistration() {
        mutableState.value = AuthState.CheckingSession
        checkSession()
    }
    fun signOut() {
        polling?.cancel(); authJob?.cancel(); runtime.lock()
        mutableState.value = AuthState.SignedOut // Hide all scoped records before attempting the network.
        authJob = viewModelScope.launch {
            var confirmed = false
            try { withTimeout(10_000) { authApi.logout() }; confirmed = true } catch (e: CancellationException) { if (e !is TimeoutCancellationException) throw e } catch (_: Exception) { /* No cookie/header logging. */ } finally {
                withContext(NonCancellable) { authApi.clearSession() }
                mutableState.value = if (confirmed) AuthState.SignedOut else AuthState.Error("Signed out locally. Server-side logout could not be confirmed.")
            }
        }
    }
}
