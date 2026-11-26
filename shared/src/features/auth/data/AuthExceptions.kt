package org.example.ktckmp.features.auth.data

import org.example.ktckmp.core.network.ApiHttpException

class InvalidCredentialsException : Exception()

internal class LoginHttpException(statusCode: Int) :
    ApiHttpException(statusCode, "Sign-in failed (HTTP $statusCode).")

internal class LoginResponseException(cause: Exception) : Exception(cause)
