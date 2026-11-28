package org.example.ktckmp.features.auth.presentation.login

import org.example.ktckmp.features.auth.data.dto.LoginResponse

sealed interface AuthState {
    data object CheckingSession : AuthState
    data object SignedOut : AuthState
    data object SigningIn : AuthState
    data class SignedIn(val session: LoginResponse, val offline: Boolean = false) : AuthState
    data class Error(val message: String) : AuthState
}
