package org.bayoumebytes.ledgerflow.features.dashboard.presentation

import org.bayoumebytes.ledgerflow.features.reports.data.dto.ReportsDto
import kotlin.time.Instant
import kotlin.time.Duration.Companion.days

enum class DashboardPeriod(val label: String) {
    ThisMonth("This month"), LastSevenDays("Last 7 days"), ThisYear("This year");

    /** Reports use UTC calendar dates. Last seven days includes today. */
    fun range(now: Instant): Pair<String, String> {
        val today = now.toString().substringBefore('T')
        val from = when (this) {
            ThisMonth -> today.take(7) + "-01"
            LastSevenDays -> (now - 6.days).toString().substringBefore('T')
            ThisYear -> today.take(4) + "-01-01"
        }
        return from to today
    }
}

data class DashboardMetricsState(
    val period: DashboardPeriod = DashboardPeriod.ThisYear,
    val loading: Boolean = true,
    val report: ReportsDto? = null,
    val balancesLoading: Boolean = true,
    val outstandingBalances: Map<String, String>? = null,
    val balancesError: String? = null,
    val error: String? = null,
)
