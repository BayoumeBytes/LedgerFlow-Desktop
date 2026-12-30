package org.bayoumebytes.ledgerflow.features.settings.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.bayoumebytes.ledgerflow.core.network.ApiHttpException
import org.bayoumebytes.ledgerflow.features.settings.data.SettingsRepository
import org.bayoumebytes.ledgerflow.features.settings.data.dto.UpdateCompanyProfileRequest
import org.bayoumebytes.ledgerflow.features.settings.data.dto.UpdateFinanceSettingsRequest
import org.bayoumebytes.ledgerflow.features.settings.data.dto.UpdateUserProfileRequest

class SettingsViewModel(
    private val repository: SettingsRepository,
    private val updateChecker: UpdateChecker,
    private val currentVersion: String,
) : ViewModel() {
    private val mutableState = MutableStateFlow(SettingsState())
    val state = mutableState.asStateFlow()
    private var initializedCompany: String? = null

    fun ensureLoaded(companyId: String) {
        if (initializedCompany == companyId && (mutableState.value.loading || mutableState.value.error == null)) return
        load(companyId)
    }

    fun retry() {
        mutableState.value.companyId?.let(::load)
    }

    private fun load(companyId: String) {
        if (companyId.isBlank()) return
        initializedCompany = companyId
        mutableState.value = SettingsState(loading = true, companyId = companyId)
        viewModelScope.launch {
            try {
                val (user, company, finance) = coroutineScope {
                    val userRequest = async { repository.getUserProfile() }
                    val companyRequest = async { repository.getCompany(companyId) }
                    val financeRequest = async { repository.getFinanceSettings(companyId) }
                    Triple(userRequest.await(), companyRequest.await(), financeRequest.await())
                }
                val logoBytes = company.logo?.takeIf(String::isNotBlank)?.let {
                    runCatching { repository.getCompanyLogo(companyId) }.getOrNull()
                }
                mutableState.value = mutableState.value.copy(
                    loading = false,
                    user = user,
                    company = company,
                    finance = finance,
                    logoBytes = logoBytes,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutableState.value = mutableState.value.copy(
                    loading = false,
                    error = "Could not load settings: ${e.detail()}",
                )
            }
        }
    }

    fun saveUser(request: UpdateUserProfileRequest) {
        val current = mutableState.value
        if (current.userSaving) return
        mutableState.value = current.copy(userSaving = true, userError = null, message = null)
        viewModelScope.launch {
            try {
                val user = repository.updateUserProfile(request)
                mutableState.value = mutableState.value.copy(
                    user = user,
                    userSaving = false,
                    message = "Profile updated.",
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutableState.value = mutableState.value.copy(
                    userSaving = false,
                    userError = "Could not update your profile: ${e.detail()}",
                )
            }
        }
    }

    fun saveCompany(request: UpdateCompanyProfileRequest) {
        val current = mutableState.value
        val companyId = current.companyId ?: return
        if (current.companySaving) return
        mutableState.value = current.copy(companySaving = true, companyError = null, message = null)
        viewModelScope.launch {
            try {
                val company = repository.updateCompany(companyId, request)
                mutableState.value = mutableState.value.copy(
                    company = company,
                    logoBytes = company.logo?.let { runCatching { repository.getCompanyLogo(companyId) }.getOrNull() },
                    companySaving = false,
                    message = "Company profile updated.",
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutableState.value = mutableState.value.copy(
                    companySaving = false,
                    companyError = "Could not update company settings: ${e.detail()}",
                )
            }
        }
    }

    fun uploadCompanyLogo(dataUri: String) {
        val current = mutableState.value
        val companyId = current.companyId ?: return
        if (current.logoUploading) return
        mutableState.value = current.copy(logoUploading = true, logoError = null, message = null)
        viewModelScope.launch {
            try {
                val company = repository.updateCompanyLogo(companyId, dataUri)
                mutableState.value = mutableState.value.copy(
                    company = company,
                    logoBytes = runCatching { repository.getCompanyLogo(companyId) }.getOrNull(),
                    logoUploading = false,
                    message = "Company logo updated.",
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutableState.value = mutableState.value.copy(
                    logoUploading = false,
                    logoError = "Could not upload company logo: ${e.detail()}",
                )
            }
        }
    }

    fun saveFinance(request: UpdateFinanceSettingsRequest) {
        val current = mutableState.value
        val companyId = current.companyId ?: return
        if (current.financeSaving) return
        mutableState.value = current.copy(financeSaving = true, financeError = null, message = null)
        viewModelScope.launch {
            try {
                val finance = repository.updateFinanceSettings(companyId, request)
                mutableState.value = mutableState.value.copy(
                    finance = finance,
                    financeSaving = false,
                    message = "Financial settings updated.",
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutableState.value = mutableState.value.copy(
                    financeSaving = false,
                    financeError = "Could not update financial settings: ${e.detail()}",
                )
            }
        }
    }

    fun checkForUpdates() {
        val current = mutableState.value
        if (current.updateChecking || current.updatePercent != null) return
        mutableState.value = current.copy(updateChecking = true, updateError = null, updateInfo = null)
        viewModelScope.launch {
            try {
                val info = updateChecker.checkForUpdates()
                if (info != null) {
                    mutableState.value = mutableState.value.copy(
                        updateChecking = false,
                        updateInfo = info,
                    )
                } else {
                    mutableState.value = mutableState.value.copy(updateChecking = false)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutableState.value = mutableState.value.copy(
                    updateChecking = false,
                    updateError = "Could not check for updates: ${e.detail()}",
                )
            }
        }
    }

    fun installUpdate() {
        val current = mutableState.value
        if (current.updateInfo == null || current.updatePercent != null) return
        mutableState.value = current.copy(updatePercent = 0, updateError = null)
        viewModelScope.launch {
            try {
                updateChecker.installUpdate { percent ->
                    mutableState.update { it.copy(updatePercent = percent) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutableState.update { it.copy(updateError = "Could not install the update: ${e.detail()}") }
            }
            mutableState.update { it.copy(updatePercent = null) }
        }
    }

    fun dismissUpdate() {
        mutableState.value = mutableState.value.copy(updateInfo = null, updateError = null)
    }
}

private fun Exception.detail(): String =
    (this as? ApiHttpException)?.problem?.detail?.takeIf(String::isNotBlank)
        ?: message?.takeIf(String::isNotBlank)
        ?: this::class.simpleName
        ?: "Unknown error"
