package org.bayoumebytes.ledgerflow.features.company.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.bayoumebytes.ledgerflow.core.network.serverMessage
import org.bayoumebytes.ledgerflow.features.company.data.CompanyMembersRepository
import org.bayoumebytes.ledgerflow.features.company.data.dto.*

class MembersViewModel(private val members: CompanyMembersRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(MembersState())
    val state = mutableState.asStateFlow()
    private var listJob: Job? = null
    private var saveJob: Job? = null
    private var initialized = false

    fun ensureLoaded() { if (!initialized) load(1) }
    fun retry() = load(state.value.page)
    fun previous() { if (!state.value.loading && state.value.page > 1) load(state.value.page - 1) }
    fun next() {
        val current = state.value
        if (!current.loading && current.result?.pagination?.hasNextPage == true) load(current.page + 1)
    }

    fun setColorCreate(member: CompanyMemberDto, granted: Boolean) {
        if (state.value.savingUserId != null || !colorCreateToggle(member).enabled) return
        mutableState.update { it.copy(savingUserId = member.userId, saveError = null) }
        saveJob = viewModelScope.launch {
            try {
                val request = UpdatePermissionsRequest(permissionsWithColorCreate(member.permissions, granted))
                val updated = members.updatePermissions(member.userId, request)
                mutableState.update { current ->
                    current.copy(savingUserId = null, result = current.result?.let { page ->
                        page.copy(data = page.data.map { if (it.userId == updated.userId) updated else it })
                    })
                }
            } catch (e: CancellationException) { throw e } catch (e: Exception) {
                mutableState.update { it.copy(savingUserId = null, saveError = e.serverMessage("Could not update permissions.")) }
            }
        }
    }

    private fun load(page: Int) {
        initialized = true
        listJob?.cancel()
        mutableState.update { it.copy(page = page, loading = true, error = null, saveError = null) }
        listJob = viewModelScope.launch {
            try {
                val result = members.getMembers(page)
                ensureActive()
                mutableState.update { it.copy(loading = false, result = result) }
            } catch (e: CancellationException) { throw e } catch (e: Exception) {
                ensureActive()
                mutableState.update { it.copy(loading = false, error = e.serverMessage("Could not load members.")) }
            }
        }
    }

    fun clear() {
        listJob?.cancel(); saveJob?.cancel()
        initialized = false
        mutableState.value = MembersState()
    }
}
