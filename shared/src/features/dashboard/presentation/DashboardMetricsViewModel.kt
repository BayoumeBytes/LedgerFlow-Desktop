package org.bayoumebytes.ledgerflow.features.dashboard.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.bayoumebytes.ledgerflow.features.reports.data.ReportsRepository
import kotlin.time.Clock

class DashboardMetricsViewModel(private val repository: ReportsRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(DashboardMetricsState())
    val state = mutableState.asStateFlow()
    private var request: Job? = null

    fun load() = loadPeriod(mutableState.value.period)

    fun selectPeriod(index: Int) {
        val period = DashboardPeriod.entries[index]
        if (period != mutableState.value.period) loadPeriod(period)
    }

    private fun loadPeriod(period: DashboardPeriod) {
        request?.cancel()
        mutableState.value = DashboardMetricsState(period = period)
        request = viewModelScope.launch {
            try {
                val (from, to) = period.range(Clock.System.now())
                val report = repository.getReports(from, to)
                mutableState.value = DashboardMetricsState(period = period, loading = false, report = report)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                mutableState.value = DashboardMetricsState(
                    period = period, loading = false, error = "Could not load reports.",
                )
            }
        }
    }

    fun clear() {
        request?.cancel()
        request = null
        mutableState.value = DashboardMetricsState()
    }
}
