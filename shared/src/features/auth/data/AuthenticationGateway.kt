package org.bayoumebytes.ledgerflow.features.auth.data

import org.bayoumebytes.ledgerflow.features.auth.data.dto.LoginResponse

/** Cookie auth today; replace this interface when a real native device-session contract exists. */
interface AuthenticationGateway {
    suspend fun login(identifier: String, password: String): LoginResponse
    suspend fun resendVerification(email: String) { error("Email verification is unavailable.") }
    suspend fun verifyEmail(email: String, code: String) { error("Email verification is unavailable.") }
    suspend fun me(): LoginResponse?
    suspend fun logout()
    suspend fun clearSession()
}
