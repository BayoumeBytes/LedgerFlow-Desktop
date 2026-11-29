package org.bayoumebytes.ledgerflow.core.network

/** Platform-protected persistence for the cookie jar. Implementations must not log its contents. */
interface SessionStore {
    suspend fun read(): String?
    suspend fun write(value: String)
    suspend fun clear()
}

internal expect fun createSessionStore(namespace: String): SessionStore

internal class SessionStorageException(cause: Exception) :
    Exception("Could not access secure session storage", cause)
