package org.bayoumebytes.ledgerflow.features.dashboard.presentation

import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.ui.*
import org.bayoumebytes.ledgerflow.core.ui.ApiMoneyFormatting.display

private data class DashboardMetric(
    val title: String,
    val amounts: Map<String, String>?,
    val note: String,
    val loading: Boolean = false,
    val unavailable: Boolean = false,
    val showZero: Boolean = false,
)

@Composable
fun DashboardMetricsSection(state: DashboardMetricsState, retry: () -> Unit) {
    val report = state.report
    val metrics = listOf(
        DashboardMetric("Invoiced sales", report?.sales?.invoicedSales, "Posted invoices in period"),
        DashboardMetric("Payments received", report?.collections?.totalReceived, "Cash collected in period"),
        DashboardMetric(
            "Outstanding balances",
            state.outstandingBalances,
            when {
                state.balancesError != null -> state.balancesError
                state.balancesLoading -> "Loading customer balances"
                else -> "Positive customer balances due"
            },
            loading = state.balancesLoading,
            unavailable = state.balancesError != null,
            showZero = !state.balancesLoading && state.balancesError == null,
        ),
        DashboardMetric("Expenses", report?.expenses?.totalExpenses, "Recorded in period"),
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (LocalCompact.current) {
            metrics.chunked(2).forEach { pair ->
                Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { Metric(it, Modifier.weight(1f).fillMaxHeight()) }
                }
            }
        } else {
            Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                metrics.forEach { Metric(it, Modifier.weight(1f).fillMaxHeight()) }
            }
        }
        when {
            state.loading -> LinearProgressIndicator(Modifier.fillMaxWidth())
            state.error != null -> Row(verticalAlignment = Alignment.CenterVertically) {
                Text(L(state.error), color = MaterialTheme.colorScheme.error, modifier = Modifier.weight(1f))
                TextButton(retry) { Text(L("Retry")) }
            }
            report != null && LocalCompact.current -> Text(
                "${report.period.from} – ${report.period.to} · ${report.period.timeZone}",
                style = LtrRecordTextStyle, color = Muted, fontSize = MaterialTheme.typography.bodyMedium.fontSize,
            )
        }
    }
}

@Composable
private fun Metric(metric: DashboardMetric, modifier: Modifier) {
    Panel(modifier) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(L(metric.title), fontSize = MaterialTheme.typography.bodySmall.fontSize, color = Muted, modifier = Modifier.weight(1f))
            Glyph(
                when (metric.title) {
                    "Invoiced sales" -> "Reports"
                    "Payments received" -> "Payments"
                    "Expenses" -> "Expenses"
                    else -> "Customers"
                }, Modifier.size(17.dp), MaterialTheme.colorScheme.primary,
            )
        }
        val amounts = metric.amounts?.entries?.sortedWith(
            compareBy<Map.Entry<String, String>> { if (it.key == "USD") 0 else 1 }.thenBy { it.key },
        ).orEmpty()
        Column(Modifier.padding(top = 16.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (amounts.isEmpty()) Text(
                when {
                    metric.loading -> "Loading…"
                    metric.unavailable -> "Unavailable"
                    metric.showZero -> "0.00".display("USD")
                    else -> "—"
                }, style = LtrRecordTextStyle, fontSize = 25.sp, fontWeight = FontWeight.SemiBold,
            )
            amounts.forEachIndexed { index, (currency, amount) ->
                Text(
                    amount.display(currency), style = LtrRecordTextStyle,
                    fontSize = if (index == 0) { if (LocalCompact.current) 21.sp else 25.sp } else 13.sp,
                    fontWeight = if (index == 0) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (index == 0) MaterialTheme.colorScheme.onSurface else Muted,
                )
            }
        }
        Text(L(metric.note), fontSize = MaterialTheme.typography.bodySmall.fontSize, color = Muted)
    }
}
