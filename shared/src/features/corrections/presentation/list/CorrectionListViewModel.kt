package org.bayoumebytes.ledgerflow.features.corrections.presentation.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.bayoumebytes.ledgerflow.core.model.validDateRange
import org.bayoumebytes.ledgerflow.features.corrections.data.CorrectionRepository
import org.bayoumebytes.ledgerflow.features.corrections.presentation.components.correctionMessage

class CorrectionListViewModel(private val repository: CorrectionRepository, private val refunds: Boolean) : ViewModel() {
    private val mutableState = MutableStateFlow(CorrectionListState())
    val state = mutableState.asStateFlow()
    private var request: Job? = null
    fun ensureLoaded() { if (mutableState.value.records == null && !mutableState.value.loading) refresh() }
    fun filter(status: String, returnsOnly: Boolean, from: String, to: String) {
        if ((from.isNotBlank() || to.isNotBlank()) && !validDateRange(from, to)) {
            mutableState.value = mutableState.value.copy(error = "Enter a valid date range.")
            return
        }
        mutableState.value = mutableState.value.copy(status = status, returnsOnly = returnsOnly, from = from, to = to)
        load(1)
    }
    fun refresh() = load(mutableState.value.page)
    fun previous() { if (mutableState.value.page > 1 && !mutableState.value.loading) load(mutableState.value.page - 1) }
    fun next() { if (mutableState.value.records?.pagination?.hasNextPage == true && !mutableState.value.loading) load(mutableState.value.page + 1) }
    private fun load(page: Int) {
        request?.cancel()
        val query = mutableState.value
        mutableState.value = query.copy(loading = true, error = null, records = null, page = page)
        request = viewModelScope.launch {
            try {
                val result = repository.list(refunds, page, query.status, query.returnsOnly, query.from, query.to)
                if (page > 1 && result.pagination.totalPages < page) {
                    request = null
                    load(result.pagination.totalPages.coerceAtLeast(1))
                    return@launch
                }
                mutableState.value = mutableState.value.copy(records = result, loading = false)
            } catch (e: CancellationException) { throw e } catch (e: Exception) {
                mutableState.value = mutableState.value.copy(loading = false, error = e.correctionMessage())
            }
        }
    }
}
