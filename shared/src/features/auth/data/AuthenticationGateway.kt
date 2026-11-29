package org.bayoumebytes.ledgerflow.features.auth.data

import org.bayoumebytes.ledgerflow.features.auth.data.dto.LoginResponse

/** Cookie auth today; replace this interface when a real native device-session contract exists. */
interface AuthenticationGateway {
    suspend fun login(identifier: String, password: String): LoginResponse
    suspend fun me(): LoginResponse?
    suspend fun logout()
    suspend fun cachedIdentity(): LoginResponse?
    suspend fun saveIdentity(identity: LoginResponse)
    suspend fun forgetIdentity()
    suspend fun clearSession()
}
