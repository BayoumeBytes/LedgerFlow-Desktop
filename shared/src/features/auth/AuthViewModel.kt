package org.example.ktckmp.features.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface AuthState {
    data object SignedOut : AuthState
    data object SigningIn : AuthState
    data object SignedIn : AuthState
    data class Error(val message: String) : AuthState
}

class AuthViewModel(private val authApi: AuthApi) : ViewModel() {
    private val _state = MutableStateFlow<AuthState>(AuthState.SignedOut)
    val state = _state.asStateFlow()

    fun signIn(email: String, password: String) {
        if (_state.value is AuthState.SigningIn) return

        if (email.isBlank() || password.isBlank()) {
            _state.value = AuthState.Error("Enter your email and password.")
            return
        }

        _state.value = AuthState.SigningIn
        viewModelScope.launch {
            try {
                authApi.login(email, password)
                _state.value = AuthState.SignedIn
            } catch (e: CancellationException) {
                throw e
            } catch (e: InvalidCredentialsException) {
                _state.value = AuthState.Error("Incorrect email or password.")
            } catch (e: LoginHttpException) {
                _state.value = AuthState.Error("Sign-in failed (HTTP ${e.statusCode}).")
            } catch (e: LoginResponseException) {
                _state.value = AuthState.Error("The server returned an unreadable sign-in response.")
            } catch (e: Exception) {
                println("Sign-in request failed before an HTTP response: ${e::class.simpleName}")
                _state.value = AuthState.Error("Could not reach the sign-in server. Please try again.")
            }
        }
    }

    fun signOut() {
        _state.value = AuthState.SignedOut
    }
}
