package org.bayoumebytes.ledgerflow.features.auth.presentation.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.bayoumebytes.ledgerflow.core.network.ApiHttpException
import org.bayoumebytes.ledgerflow.features.auth.data.AuthenticationGateway
import org.bayoumebytes.ledgerflow.features.auth.data.InvalidCredentialsException
import org.bayoumebytes.ledgerflow.features.auth.data.dto.LoginResponse

class LoginViewModel(
    private val authApi: AuthenticationGateway,
) : ViewModel() {
    private val mutableState = MutableStateFlow<AuthState>(AuthState.CheckingSession)
    val state = mutableState.asStateFlow()
    private var authJob: Job? = null
    private val validation = Mutex()

    init {
        checkSession()
    }

    private suspend fun validateSession() = validation.withLock {
        try {
            val identity = authApi.me()
            mutableState.value = if (identity == null) AuthState.SignedOut else AuthState.SignedIn(identity)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            mutableState.value = AuthState.Error(
                if (e is ApiHttpException && e.statusCode in listOf(401, 403)) {
                    "Session or permissions changed. Sign in again."
                } else {
                    "Could not verify your session. Connect to the server and try again."
                }
            )
        }
    }

    fun checkSession() {
        authJob?.cancel()
        mutableState.value = AuthState.CheckingSession
        authJob = viewModelScope.launch { validateSession() }
    }

    fun signIn(identifier: String, password: String) {
        if (state.value is AuthState.SigningIn) return
        if (identifier.isBlank() || password.isBlank()) {
            mutableState.value = AuthState.Error("Enter your username or email and password.")
            return
        }
        authJob?.cancel()
        mutableState.value = AuthState.SigningIn
        authJob = viewModelScope.launch {
            try {
                mutableState.value = AuthState.SignedIn(authApi.login(identifier.trim(), password))
            } catch (e: CancellationException) {
                throw e
            } catch (_: InvalidCredentialsException) {
                mutableState.value = AuthState.Error("Incorrect username/email or password.")
            } catch (_: Exception) {
                mutableState.value = AuthState.Error(
                    "Could not sign in. Check your connection and try again."
                )
            }
        }
    }

    fun finishRegistration() = checkSession()

    fun signOut() {
        authJob?.cancel()
        mutableState.value = AuthState.SignedOut
        authJob = viewModelScope.launch {
            var confirmed = false
            try {
                withTimeout(10_000) { authApi.logout() }
                confirmed = true
            } catch (e: CancellationException) {
                if (e !is TimeoutCancellationException) throw e
            } catch (_: Exception) {
                // Session credentials are cleared below even when the server is unavailable.
            } finally {
                withContext(NonCancellable) { authApi.clearSession() }
                mutableState.value = if (confirmed) {
                    AuthState.SignedOut
                } else {
                    AuthState.Error("Signed out locally. Server-side logout could not be confirmed.")
                }
            }
        }
    }
}
