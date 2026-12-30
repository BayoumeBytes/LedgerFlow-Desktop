package org.bayoumebytes.ledgerflow.features.auth.presentation.deletion

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.bayoumebytes.ledgerflow.core.network.ApiHttpException
import org.bayoumebytes.ledgerflow.features.auth.data.AccountDeletionGateway

enum class DeletionOutcome {
    DELETED,

    /** The reply was lost and the session is gone, so sign in to find out. */
    UNCONFIRMED,
}

data class DeleteAccountState(
    val busy: Boolean = false,
    val error: String? = null,
    /** Set once the server asks to confirm that the owned company goes too. */
    val otherMemberCount: Int? = null,
    /** The result is unknown; only a session check is allowed. */
    val uncertain: Boolean = false,
    val outcome: DeletionOutcome? = null,
)

class DeleteAccountViewModel(
    private val gateway: AccountDeletionGateway,
    private val userId: String,
) : ViewModel() {
    private val mutableState = MutableStateFlow(DeleteAccountState())
    val state = mutableState.asStateFlow()

    /** Held only between the first request and the company confirmation. */
    private var password = ""

    fun submit(password: String) {
        val current = state.value
        if (current.busy || current.uncertain || current.outcome != null) return
        if (password.isEmpty()) {
            mutableState.value = DeleteAccountState(error = "Enter your password to continue.")
            return
        }
        this.password = password
        send(confirmDeleteCompany = false)
    }

    fun confirmCompanyDeletion() {
        val current = state.value
        if (current.busy || current.otherMemberCount == null) return
        send(confirmDeleteCompany = true)
    }

    fun checkStatus() {
        if (state.value.busy || !state.value.uncertain) return
        mutableState.value = state.value.copy(busy = true, error = null)
        viewModelScope.launch { resolveUncertain() }
    }

    fun dismiss() {
        if (state.value.busy || state.value.outcome != null) return
        password = ""
        // An unknown result stays unknown until the session has been checked.
        if (!state.value.uncertain) mutableState.value = DeleteAccountState()
    }

    private fun send(confirmDeleteCompany: Boolean) {
        mutableState.value = state.value.copy(busy = true, error = null)
        viewModelScope.launch {
            try {
                gateway.delete(password, confirmDeleteCompany)
                finish(DeletionOutcome.DELETED)
            } catch (e: CancellationException) {
                throw e
            } catch (e: ApiHttpException) {
                // A 401 or a server fault does not say whether the account still exists.
                if (e.statusCode == 401 || e.statusCode !in 400..499) resolveUncertain(e) else rejected(e)
            } catch (_: Exception) {
                resolveUncertain()
            }
        }
    }

    private fun rejected(e: ApiHttpException) {
        val code = e.problem?.code
        val others = e.problem?.otherMemberCount
        if (code == "COMPANY_DELETION_CONFIRMATION_REQUIRED" && others != null) {
            mutableState.value = DeleteAccountState(otherMemberCount = others)
            return
        }
        password = ""
        mutableState.value = DeleteAccountState(
            error = when (code) {
                "ACCOUNT_PASSWORD_INCORRECT" -> "Incorrect password."
                "TOO_MANY_PASSWORD_ATTEMPTS" -> "Too many wrong passwords. Try again in 15 minutes."
                else -> "Your account was not deleted. Try again."
            },
        )
    }

    private suspend fun resolveUncertain(failure: ApiHttpException? = null) {
        password = ""
        val signedIn = try {
            gateway.isSignedIn()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            mutableState.value = DeleteAccountState(
                uncertain = true,
                error = "Could not confirm whether your account was deleted. Check your connection, then check again.",
            )
            return
        }
        if (signedIn) {
            // The reference finds the matching error in the server log.
            val reference = failure?.takeIf { it.statusCode >= 500 }
                ?.let { it.problem?.traceId?.takeIf(String::isNotBlank) ?: "HTTP ${it.statusCode}" }
            mutableState.value = DeleteAccountState(
                error = if (reference == null) "Your account is still active. You can try again."
                else "The server could not delete your account. It is still active. Reference: $reference",
            )
        } else {
            finish(DeletionOutcome.UNCONFIRMED)
        }
    }

    private suspend fun finish(outcome: DeletionOutcome) {
        password = ""
        withContext(NonCancellable) {
            try {
                gateway.forget(userId)
            } catch (_: Exception) {
                // The server session is already gone; a leftover cookie cannot be used.
            }
        }
        mutableState.value = DeleteAccountState(outcome = outcome)
    }
}
