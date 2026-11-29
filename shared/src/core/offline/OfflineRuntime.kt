package org.bayoumebytes.ledgerflow.core.offline

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/** No cookie or password is ever exposed to UI state or the write journal. */
data class ConnectionState(
    val scope: CacheScope? = null, val validated: Boolean = false,
    val offline: Boolean = true, val syncing: Boolean = false,
    val message: String = "Checking session", val epoch: Long = 0, val cacheRevision: Long = 0,
    val role: String? = null,
)
class OfflineRuntime {
    private val mutable = MutableStateFlow(ConnectionState())
    val state = mutable.asStateFlow()
    val authFailures = MutableSharedFlow<Int>(extraBufferCapacity = 16)
    fun select(scope: CacheScope?, validated: Boolean, role: String? = null) {
        val old = mutable.value
        if (old.scope == scope && old.validated && validated && old.role == role) return
        mutable.value = ConnectionState(scope, validated, !validated, message = if (validated) "Online" else "Offline · cached data", epoch = old.epoch + 1, role = role)
    }
    fun lock(message: String = "Sign in required") { mutable.value = ConnectionState(message = message, epoch = mutable.value.epoch + 1) }
    fun offline() { mutable.value = mutable.value.copy(offline = true, validated = false, syncing = false, message = "Offline · cached data") }
    fun dataChanged() { mutable.value = mutable.value.copy(cacheRevision = mutable.value.cacheRevision + 1) }
    fun syncing(value: Boolean) { mutable.value = mutable.value.copy(syncing = value, message = if (value) "Syncing" else if (mutable.value.offline) "Offline · cached data" else "Online") }
    fun failed(code: Int) { lock(if (code == 403) "Refreshing permissions" else "Sign in required"); authFailures.tryEmit(code) }
    fun unchanged(scope: CacheScope?, epoch: Long) = mutable.value.scope == scope && mutable.value.epoch == epoch
}
class OfflineUnavailableException : IllegalStateException("Offline: this information has not been cached for this account.")
class SessionChangedException : IllegalStateException("Session or company changed. Reopen this screen.")
