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
import org.bayoumebytes.ledgerflow.features.reports.data.ReportsRepository
import kotlin.time.Clock

class PaymentsViewModel(private val payments: PaymentRepository, private val reports: ReportsRepository) : ViewModel() {
    private val today = Clock.System.now().toString().substringBefore('T')
    private fun initial() = PaymentsListState(PaymentListQuery(today.take(4) + "-01-01", today))
    private val mutableState = MutableStateFlow(initial())
    val state = mutableState.asStateFlow()
    private var listJob: Job? = null
    private var totalsJob: Job? = null
    private var initialized = false

    fun ensureLoaded() { if (!initialized) refresh() }
    fun reference(value: String) { mutableState.update { it.copy(query = it.query.copy(reference = value)) }; load(1, true) }
    fun method(value: String) { mutableState.update { it.copy(query = it.query.copy(method = value)) }; load(1) }
    fun status(value: String) { mutableState.update { it.copy(query = it.query.copy(status = value)) }; load(1) }
    fun range(from: String, to: String) {
        if (!validDateRange(from, to)) return
        mutableState.update { it.copy(query = it.query.copy(from = from, to = to)) }
        refresh()
    }
    fun previous() { if (!state.value.loading && state.value.page > 1) load(state.value.page - 1) }
    fun next() { if (!state.value.loading && state.value.result?.pagination?.hasNextPage == true && state.value.page < 100_000) load(state.value.page + 1) }
    fun refresh() { load(1); loadTotals() }
    fun retry() { load(state.value.page) }

    fun loadTotals() {
        totalsJob?.cancel()
        val query = state.value.query
        mutableState.update { it.copy(totalsLoading = true, totalsError = null, totals = null) }
        totalsJob = viewModelScope.launch {
            try {
                val report = reports.getReports(query.from, query.to)
                ensureActive()
                mutableState.update { it.copy(totalsLoading = false, totals = report.collections.totalReceived) }
            } catch (e: CancellationException) { throw e } catch (_: Exception) {
                ensureActive()
                mutableState.update { it.copy(totalsLoading = false, totalsError = "Could not load payment totals.") }
            }
        }
    }
    private fun load(page: Int, debounce: Boolean = false) {
        initialized = true
        listJob?.cancel()
        val query = state.value.query
        mutableState.update { it.copy(page = page, loading = true, result = null, error = null) }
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
    fun clear() { listJob?.cancel(); totalsJob?.cancel(); initialized = false; mutableState.value = initial() }
}
