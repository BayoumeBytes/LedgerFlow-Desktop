package org.example.ktckmp.features.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.example.ktckmp.core.network.SessionStorageException
import org.example.ktckmp.core.model.CurrentUser

sealed interface AuthState {
    data object CheckingSession : AuthState
    data object SessionCheckFailed : AuthState
    data object SignedOut : AuthState
    data object SigningIn : AuthState
    data class SignedIn(val user:CurrentUser):AuthState
    data class Error(val message: String) : AuthState
}

class AuthViewModel(private val authApi: AuthApi) : ViewModel() {
    private val _state = MutableStateFlow<AuthState>(AuthState.CheckingSession)
    val state = _state.asStateFlow()

    init {
        checkSession()
    }

    fun checkSession() {
        _state.value = AuthState.CheckingSession

        viewModelScope.launch {
            try {
                val user = authApi.me()
                _state.value = if (user !=null) {
                    AuthState.SignedIn(user)
                } else {
                    AuthState.SignedOut
                }
            } catch (e: CancellationException) {
                throw e

            } catch (_: SessionStorageException) {
                _state.value = AuthState.Error("Could not access secure session storage. Unlock your device keyring and try again.")
            } catch (e: Exception) {
                if (e is CancellationException) {
                    ensureActive()
                }

                _state.value = AuthState.SessionCheckFailed
            }
        }
    }

    fun signIn(email: String, password: String) {
        if (_state.value is AuthState.SigningIn) return

        if (email.isBlank() || password.isBlank()) {
            _state.value = AuthState.Error("Enter your email and password.")
            return
        }


        viewModelScope.launch {
            try {
                  authApi.login(email,password)

                  val user = authApi.me() ?:throw InvalidCredentialsException()
                  _state.value = AuthState.SignedIn(user)
            } catch (e: CancellationException) {
                throw e
            } catch (e: InvalidCredentialsException) {
                _state.value = AuthState.Error("Incorrect email or password.")
            } catch (e: LoginHttpException) {
                _state.value = AuthState.Error("Sign-in failed (HTTP ${e.statusCode}).")
            } catch (e: LoginResponseException) {
                _state.value = AuthState.Error("The server returned an unreadable sign-in response.")
            } catch (_: SessionStorageException) {
                _state.value = AuthState.Error("Could not save your session securely. Unlock your device keyring and try again.")
            } catch (e: Exception) {
                // if (e is CancellationException) {
                //     ensureActive()
                // }
                // println("Sign-in request failed before an HTTP response: ${e::class.simpleName}")
                // _state.value = AuthState.Error("Could not reach the sign-in server. Please try again.")
                 println("Sign-in failed: ${e::class.simpleName}: ${e.message}")
                  e.printStackTrace()

                  _state.value = AuthState.Error(
                      "Sign-in or user lookup failed. Please try again."
                  )
            }
        }
    }

    fun signOut() {
        _state.value = AuthState.CheckingSession
        viewModelScope.launch {
            try {
                authApi.clearSession()
                _state.value = AuthState.SignedOut
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _state.value = AuthState.Error("Could not clear the saved session. Please try again.")
            }
        }
    }
}
