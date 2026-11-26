package org.example.ktckmp.features.auth.presentation.login

import org.example.ktckmp.features.auth.data.dto.CurrentUser

sealed interface AuthState {
    data object CheckingSession : AuthState
    data object SessionCheckFailed : AuthState
    data object SignedOut : AuthState
    data object SigningIn : AuthState
    data class SignedIn(val user:CurrentUser):AuthState
    data class Error(val message: String) : AuthState
}
