package org.bayoumebytes.ledgerflow.features.auth.presentation.registration

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.bayoumebytes.ledgerflow.core.network.ApiHttpException
import org.bayoumebytes.ledgerflow.core.network.userMessage
import org.bayoumebytes.ledgerflow.features.auth.data.*
import org.bayoumebytes.ledgerflow.features.auth.data.dto.*

data class AccountForm(
    val firstName: String = "", val lastName: String = "", val email: String = "",
    val username: String = "", val phoneNumber: String = "",
    val password: String = "", val confirmation: String = "",
) {
    fun validationError(): String? = when {
        listOf(firstName, lastName, email, username, password, confirmation).any { it.isBlank() } -> "Complete all required account fields."
        !validEmail(email.trim()) -> "Enter a valid email address."
        password != confirmation -> "Passwords do not match."
        else -> null
    }
    fun request() = RegisterRequest(firstName.trim(), lastName.trim(), email.trim(), username.trim(), password, phoneNumber.trim().ifEmpty { null })
    override fun toString() = "AccountForm([redacted])"
}

internal fun validEmail(value: String) = Regex("[^\\s@]+@[^\\s@]+\\.[^\\s@]+").matches(value)

data class CompanyForm(
    val name: String = "", val email: String = "", val phone: String = "", val address: String = "",
    val logo: String = "", val details: String = "", val footer: String = "",
) {
    fun validationError(): String? = when {
        name.isBlank() -> "Enter your company name."
        email.isNotBlank() && !validEmail(email.trim()) -> "Enter a valid company email address."
        else -> null
    }
    fun request() = CreateCompanyRequest(name.trim(), email.optional(), phone.optional(), address.optional(), logo.optional(), details.optional(), footer.optional())
    private fun String.optional() = trim().takeIf { it.isNotEmpty() }
}

enum class RegistrationPhase { EDITING, REGISTERING, VERIFY_EMAIL, SIGNING_IN, COMPANY, CHECK_COMPANY, SIGN_IN_REQUIRED, COMPLETE }
data class RegistrationState(
    val account: AccountForm = AccountForm(), val company: CompanyForm = CompanyForm(),
    val companyStep: Boolean = false, val phase: RegistrationPhase = RegistrationPhase.EDITING,
    val userId: String? = null, val busy: Boolean = false, val error: String? = null,
    val verificationCode: String = "", val maskedEmail: String? = null,
)

class RegistrationViewModel(private val api: RegistrationGateway, existingUserId: String? = null) : ViewModel() {
    private val mutable = MutableStateFlow(if (existingUserId == null) RegistrationState() else
        RegistrationState(companyStep = true, userId = existingUserId, phase = RegistrationPhase.COMPANY, busy = true))
    val state = mutable.asStateFlow()
    init {
        if (existingUserId != null) restoreAttempt(existingUserId)
    }
    private fun restoreAttempt(userId: String) {
        viewModelScope.launch {
            // Recover an uncertain company POST after process restart without collecting the form again.
            mutable.value = state.value.copy(busy = true)
            try {
                if (api.hasCompanyAttempt(userId)) mutable.value = state.value.copy(
                    phase = RegistrationPhase.CHECK_COMPANY, error = CompanySetupUnconfirmed().message)
            } catch (e: CancellationException) { throw e } catch (_: Exception) {
                mutable.value = state.value.copy(phase = RegistrationPhase.CHECK_COMPANY,
                    error = "Could not complete setup. Check your connection and try again.")
            } finally { mutable.value = state.value.copy(busy = false) }
        }
    }
    fun account(value: AccountForm) { if (!state.value.busy && state.value.phase == RegistrationPhase.EDITING) mutable.value = state.value.copy(account = value, error = null) }
    fun company(value: CompanyForm) {
        if (!state.value.busy && state.value.phase !in setOf(RegistrationPhase.SIGN_IN_REQUIRED, RegistrationPhase.COMPLETE)) {
            mutable.value = state.value.copy(company = value, error = null, phase = RegistrationPhase.COMPANY)
        }
    }
    fun next() {
        val error = state.value.account.validationError()
        mutable.value = state.value.copy(companyStep = error == null, error = error)
    }
    fun back() { if (!state.value.busy && state.value.phase == RegistrationPhase.EDITING) mutable.value = state.value.copy(companyStep = false, error = null) }
    fun verificationCode(value: String) { if (!state.value.busy) mutable.value = state.value.copy(verificationCode = value.filter(Char::isDigit).take(6), error = null) }
    fun resendCode() {
        val email = state.value.account.email.trim()
        if (state.value.busy) return
        mutable.value = state.value.copy(busy = true, error = null)
        viewModelScope.launch { try { api.resendVerification(email); mutable.value = state.value.copy(error = "A new code was sent.") }
            catch (e: CancellationException) { throw e } catch (_: Exception) { mutable.value = state.value.copy(error = "Could not resend the code. Try again.") }
            finally { mutable.value = state.value.copy(busy = false) } }
    }
    fun existingAccount(userId: String) {
        if (!state.value.busy && (state.value.userId != userId || state.value.phase == RegistrationPhase.COMPLETE)) {
            mutable.value = RegistrationState(companyStep = true, userId = userId, phase = RegistrationPhase.COMPANY, busy = true)
            restoreAttempt(userId)
        }
    }
    fun reset() { if (!state.value.busy) mutable.value = RegistrationState() }
    fun submit(complete: (LoginResponse) -> Unit) {
        val current = state.value
        if (current.busy || current.phase in setOf(RegistrationPhase.COMPLETE, RegistrationPhase.SIGN_IN_REQUIRED)) return
        val error = if (current.phase == RegistrationPhase.EDITING) current.account.validationError()
            else if (current.phase != RegistrationPhase.CHECK_COMPANY) current.company.validationError() else null
        if (error != null) { mutable.value = current.copy(error = error); return }
        // Set busy synchronously, before launching: two taps cannot start two registrations.
        mutable.value = current.copy(busy = true, error = null)
        viewModelScope.launch {
            try {
                if (state.value.phase == RegistrationPhase.EDITING) {
                    mutable.value = state.value.copy(phase = RegistrationPhase.REGISTERING)
                    val user = api.register(current.account.request())
                    mutable.value = state.value.copy(
                        userId = user.id,
                        phase = RegistrationPhase.VERIFY_EMAIL,
                        busy = false,
                        error = null,
                    )
                    return@launch
                }
                if (state.value.phase == RegistrationPhase.VERIFY_EMAIL) return@launch
                val identity = api.finishCompany(state.value.userId ?: error("Sign in again to finish company setup."), current.company.request())
                check(identity.activeCompany != null) { "Your account is created. Check company status to finish setup." }
                mutable.value = state.value.copy(busy = false, phase = RegistrationPhase.COMPLETE, account = AccountForm())
                complete(identity)
            } catch (e: CancellationException) { throw e } catch (e: Exception) {
                val phase = state.value.phase
                if (phase == RegistrationPhase.VERIFY_EMAIL) {
                    mutable.value = state.value.copy(busy = false, error = e.message ?: "Could not create account. Try again.")
                    return@launch
                }
                val definiteRegistrationRejection = phase == RegistrationPhase.REGISTERING && e is ApiHttpException && e.statusCode in setOf(400, 403, 409, 422, 429)
                val definiteCompanyRejection = phase in setOf(RegistrationPhase.COMPANY, RegistrationPhase.CHECK_COMPANY) && e is ApiHttpException && e.statusCode in setOf(400, 403, 404, 409, 422, 429)
                val signInRequired = phase == RegistrationPhase.SIGNING_IN || phase == RegistrationPhase.REGISTERING && !definiteRegistrationRejection || e is SetupSignInRequired || e is ApiHttpException && e.statusCode == 401
                mutable.value = state.value.copy(
                    busy = false,
                    phase = when { definiteRegistrationRejection -> RegistrationPhase.EDITING; signInRequired -> RegistrationPhase.SIGN_IN_REQUIRED; definiteCompanyRejection -> RegistrationPhase.COMPANY; else -> RegistrationPhase.CHECK_COMPANY },
                    companyStep = !definiteRegistrationRejection,
                    account = state.value.account.copy(password = "", confirmation = ""),
                    error = when {
                        phase == RegistrationPhase.REGISTERING && e is ApiHttpException && e.statusCode == 409 -> when {
                            e.problem?.userMessage()?.contains("email", ignoreCase = true) == true -> "Email already registered"
                            e.problem?.userMessage()?.contains("username", ignoreCase = true) == true -> "Username taken"
                            else -> "Account with these details exists"
                        }
                        signInRequired -> "Your account may already be created. Sign in to finish company setup."
                        e is CompanySetupUnconfirmed -> e.message
                        e is ApiHttpException -> e.problem?.userMessage() ?: "Could not complete setup. Check your connection and try again."
                        else -> "Could not complete setup. Check your connection and try again."
                    },
                )
            }
        }
    }

    fun verifyAndContinue(complete: (LoginResponse) -> Unit) {
        val current = state.value
        if (current.busy || !current.verificationCode.matches(Regex("\\d{6}"))) {
            if (!current.busy) mutable.value = current.copy(error = "Enter the six-digit verification code.")
            return
        }
        mutable.value = current.copy(busy = true, error = null)
        viewModelScope.launch {
            try {
                api.verifyEmail(current.account.email.trim(), current.verificationCode)
                mutable.value = state.value.copy(phase = RegistrationPhase.SIGNING_IN)
                val identity = api.signIn(current.account.email.trim(), current.account.password)
                check(identity.user.id == current.userId)
                mutable.value = state.value.copy(account = current.account.copy(password = "", confirmation = ""), phase = RegistrationPhase.COMPANY, companyStep = true, busy = false)
            } catch (e: CancellationException) { throw e } catch (e: Exception) {
                mutable.value = state.value.copy(
                    busy = false,
                    phase = RegistrationPhase.VERIFY_EMAIL,
                    error = if (e is ApiHttpException) e.problem?.userMessage() ?: "The code could not be verified. Check it and try again."
                    else "The code could not be verified. Check it and try again.",
                )
            }
        }
    }
}
