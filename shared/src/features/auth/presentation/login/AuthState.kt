package org.bayoumebytes.ledgerflow.features.auth.presentation.login

import org.bayoumebytes.ledgerflow.features.auth.data.dto.LoginResponse

sealed interface AuthState {
    data object CheckingSession : AuthState
    data object SignedOut : AuthState
    data object SigningIn : AuthState
    data class EmailVerificationRequired(val email: String, val maskedEmail: String?, val error: String? = null) : AuthState
    data class VerifyingEmail(val email: String, val maskedEmail: String?) : AuthState
    data class SignedIn(val session: LoginResponse) : AuthState
    data class Error(val message: String) : AuthState
}
