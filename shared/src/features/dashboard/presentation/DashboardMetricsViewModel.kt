package org.bayoumebytes.ledgerflow.features.dashboard.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.bayoumebytes.ledgerflow.features.customers.data.CustomerRepository
import org.bayoumebytes.ledgerflow.features.reports.presentation.addDecimalStrings
import org.bayoumebytes.ledgerflow.features.reports.presentation.isPositiveDecimal
import org.bayoumebytes.ledgerflow.features.reports.data.ReportsRepository
import kotlin.time.Clock

class DashboardMetricsViewModel(
    private val repository: ReportsRepository,
    private val customers: CustomerRepository,
) : ViewModel() {
    private val mutableState = MutableStateFlow(DashboardMetricsState())
    val state = mutableState.asStateFlow()
    private var request: Job? = null
    private var balancesRequest: Job? = null

    fun load() = loadPeriod(mutableState.value.period)

    fun selectPeriod(index: Int) {
        val period = DashboardPeriod.entries[index]
        if (period != mutableState.value.period) loadPeriod(period)
    }

    private fun loadPeriod(period: DashboardPeriod) {
        request?.cancel()
        balancesRequest?.cancel()
        mutableState.value = DashboardMetricsState(period = period)
        request = viewModelScope.launch {
            try {
                val (from, to) = period.range(Clock.System.now())
                val report = repository.getReports(from, to)
                mutableState.update { it.copy(loading = false, report = report) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                mutableState.update { it.copy(loading = false, error = "Could not load reports.") }
            }
        }
        balancesRequest = viewModelScope.launch {
            try {
                val balances = loadOutstandingBalances()
                mutableState.update { it.copy(balancesLoading = false, outstandingBalances = balances) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                mutableState.update { it.copy(balancesLoading = false, balancesError = "Could not load customer balances.") }
            }
        }
    }

    private suspend fun loadOutstandingBalances(): Map<String, String> {
        val totals = mutableMapOf<String, String>()
        var page = 1
        var hasNext = true
        while (hasNext && page <= 100_000) {
            val result = customers.getCustomers(page = page, pageSize = 25)
            result.data.forEach { customer ->
                val balance = customer.currentBalance ?: return@forEach
                val currency = balance.currency ?: return@forEach
                val amount = balance.amount ?: return@forEach
                if (!isPositiveDecimal(amount)) return@forEach
                totals[currency] = addDecimalStrings(totals[currency] ?: "0", amount)
            }
            hasNext = result.pagination.hasNextPage
            page++
        }
        return totals.toMap()
    }

    fun clear() {
        request?.cancel()
        balancesRequest?.cancel()
        request = null
        mutableState.value = DashboardMetricsState()
    }
}
