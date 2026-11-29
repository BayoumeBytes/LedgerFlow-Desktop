package org.bayoumebytes.ledgerflow.features.payments.presentation.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.bayoumebytes.ledgerflow.core.model.validDateRange
import org.bayoumebytes.ledgerflow.features.payments.data.PaymentListQuery
import org.bayoumebytes.ledgerflow.features.payments.data.PaymentRepository
import kotlin.time.Clock

class PaymentsViewModel(private val payments: PaymentRepository) : ViewModel() {
    private val today = Clock.System.now().toString().substringBefore('T')
    private fun initial() = PaymentsListState(PaymentListQuery(today.take(4) + "-01-01", today))
    private val mutableState = MutableStateFlow(initial())
    val state = mutableState.asStateFlow()
    private var listJob: Job? = null
    private var initialized = false

    fun ensureLoaded() { if (!initialized) load(1) }
    fun reference(value: String) { mutableState.update { it.copy(query = it.query.copy(reference = value)) }; load(1, true) }
    fun method(value: String) { mutableState.update { it.copy(query = it.query.copy(method = value)) }; load(1) }
    fun status(value: String) { mutableState.update { it.copy(query = it.query.copy(status = value)) }; load(1) }
    fun range(from: String, to: String) {
        if (!validDateRange(from, to)) return
        mutableState.update { it.copy(query = it.query.copy(from = from, to = to)) }
        load(1)
    }
    fun previous() { if (!state.value.loading && state.value.page > 1) load(state.value.page - 1) }
    fun next() { if (!state.value.loading && state.value.result?.pagination?.hasNextPage == true && state.value.page < 100_000) load(state.value.page + 1) }
    fun refresh() { if (listJob?.isActive != true) load(state.value.page, keepRows = true) }
    fun retry() { load(state.value.page) }

    private fun load(page: Int, debounce: Boolean = false, keepRows: Boolean = false) {
        initialized = true
        listJob?.cancel()
        val query = state.value.query
        mutableState.update { it.copy(page = page, loading = true, result = it.result.takeIf { keepRows }, error = null) }
        listJob = viewModelScope.launch {
            try {
                if (debounce) delay(300)
                val rows = payments.list(query, page)
                ensureActive()
                mutableState.update { it.copy(loading = false, result = rows) }
            } catch (e: CancellationException) { throw e } catch (_: Exception) {
                ensureActive()
                mutableState.update { it.copy(loading = false, error = "Could not load payments.") }
            }
        }
    }
    fun clear() { listJob?.cancel(); initialized = false; mutableState.value = initial() }
}
