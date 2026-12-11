package org.bayoumebytes.ledgerflow.features.auth.data

import org.bayoumebytes.ledgerflow.core.network.ApiHttpException

class InvalidCredentialsException : Exception()
class EmailNotVerifiedException(val maskedEmail: String?) : Exception()

internal class LoginHttpException(statusCode: Int) :
    ApiHttpException(statusCode, "Sign-in failed (HTTP $statusCode).")

internal class LoginResponseException(cause: Exception) : Exception(cause)
