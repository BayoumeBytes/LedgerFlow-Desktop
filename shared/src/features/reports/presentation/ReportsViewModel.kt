package org.bayoumebytes.ledgerflow.features.reports.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.bayoumebytes.ledgerflow.core.model.validDateRange
import org.bayoumebytes.ledgerflow.features.reports.data.ReportsRepository
import org.bayoumebytes.ledgerflow.features.customers.data.CustomerRepository
import org.bayoumebytes.ledgerflow.features.customers.data.dto.CustomerDto
import kotlin.time.Clock

class ReportsViewModel(
    private val repository: ReportsRepository,
    private val customers: CustomerRepository,
) : ViewModel() {
    private val today = Clock.System.now().toString().substringBefore('T')
    private val initialFrom = today.take(4) + "-01-01"
    private val mutableState = MutableStateFlow(ReportsState(initialFrom, today))
    val state = mutableState.asStateFlow()
    private var request: Job? = null
    private var initialized = false

    fun ensureLoaded() {
        if (!initialized) load(state.value.from, state.value.to)
    }

    fun applyRange(from: String, to: String) {
        if (!validDateRange(from, to)) return
        if (from == state.value.from && to == state.value.to && state.value.report != null) return
        load(from, to)
    }

    fun refresh() {
        if (request?.isActive != true) load(state.value.from, state.value.to, keepReport = true)
    }

    fun retry() = load(state.value.from, state.value.to)

    private fun load(from: String, to: String, keepReport: Boolean = false) {
        initialized = true
        request?.cancel()
        val previous = state.value.report.takeIf { keepReport }
        val previousCustomers = state.value.receivablesCustomers.takeIf { keepReport }
        mutableState.value = ReportsState(from, to, loading = true, report = previous, receivablesCustomers = previousCustomers)
        request = viewModelScope.launch {
            try {
                val report = repository.getReports(from, to)
                val receivablesResult = runCatching { loadReceivablesCustomers() }
                ensureActive()
                mutableState.value = ReportsState(
                    from = from,
                    to = to,
                    loading = false,
                    report = report,
                    receivablesCustomers = receivablesResult.getOrNull(),
                    receivablesError = if (receivablesResult.isFailure) "Could not load outstanding receivables." else null,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                ensureActive()
                mutableState.update { it.copy(loading = false, error = "Could not load reports.") }
            }
        }
    }

    private suspend fun loadReceivablesCustomers(): List<CustomerDto> {
        val all = mutableListOf<CustomerDto>()
        var page = 1
        var hasNext = true
        while (hasNext && page <= 100_000) {
            val result = customers.getCustomers(page = page, pageSize = 25)
            all += result.data
            hasNext = result.pagination.hasNextPage
            page++
        }
        return all
    }

    fun clear() {
        request?.cancel()
        request = null
        initialized = false
        mutableState.value = ReportsState(initialFrom, today)
    }
}
