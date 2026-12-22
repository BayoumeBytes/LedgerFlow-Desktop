package org.bayoumebytes.ledgerflow.features.dashboard.presentation

import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.app.navigation.Editor
import org.bayoumebytes.ledgerflow.core.ui.*
import org.bayoumebytes.ledgerflow.core.ui.ApiMoneyFormatting.display
import org.bayoumebytes.ledgerflow.features.dashboard.presentation.DashboardMetricsState
import org.bayoumebytes.ledgerflow.features.invoices.data.dto.InvoiceListItemDto
import org.bayoumebytes.ledgerflow.features.invoices.presentation.list.InvoiceListState
import org.bayoumebytes.ledgerflow.features.products.data.dto.ProductListItemDto
import org.bayoumebytes.ledgerflow.features.products.presentation.stock.StockAttentionSection
import org.bayoumebytes.ledgerflow.features.products.presentation.stock.StockAttentionState

@Composable
fun Dashboard(
    edit: (Editor) -> Unit,
    navigate: (String) -> Unit,
    invoiceState: InvoiceListState,
    retryInvoices: () -> Unit,
    onInvoiceClick: (InvoiceListItemDto) -> Unit,
    stockState: StockAttentionState,
    retryStock: () -> Unit,
    onProductClick: (ProductListItemDto) -> Unit,
    metricsState: DashboardMetricsState,
    selectPeriod: (Int) -> Unit,
    retryMetrics: () -> Unit,
) {
    val period = metricsState.period.ordinal
    val compact = LocalCompact.current
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(if (compact) 18.dp else 30.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        item {
            if (compact) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Heading("Business overview", "A clear view of your business, all in one place.")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PeriodSelector(period, selectPeriod, Modifier.weight(1f))
                        Action("New invoice", { edit(Editor("Invoice")) })
                    }
                }
            } else {
                Heading("Business overview", "A clear view of your business, all in one place.") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    ) {
                        metricsState.report?.period?.let {
                            Text(
                                "${it.from} – ${it.to} · ${it.timeZone}",
                                style = LtrRecordTextStyle,
                                color = Muted,
                                fontSize = MaterialTheme.typography.bodySmall.fontSize,
                            )
                        }
                        PeriodSelector(period, selectPeriod, Modifier.width(150.dp))
                        Action("New invoice", { edit(Editor("Invoice")) })
                    }
                }
            }
        }
        item { DashboardMetricsSection(metricsState, retryMetrics) }
        item {
            if (compact) {
                QuickActions(edit)
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = androidx.compose.ui.Alignment.Top) {
                    Box(Modifier.weight(1f)) { QuickActions(edit) }
                    Box(Modifier.weight(2.4f)) {
                        RecentInvoices(invoiceState, retryInvoices, navigate, onInvoiceClick)
                    }
                }
            }
        }
        if (compact) {
            item { RecentInvoices(invoiceState, retryInvoices, navigate, onInvoiceClick) }
        }
        item {
            StockAttentionSection(
                state = stockState,
                retry = retryStock,
                viewInventory = { navigate("Inventory") },
                onProductClick = onProductClick,
            )
        }
    }
}

@Composable
private fun PeriodSelector(period: Int, select: (Int) -> Unit, modifier: Modifier = Modifier) {
    val labels = listOf("This month", "Last 7 days", "This year")
    SelectField("Period", labels[period], labels, select, modifier)
}

@Composable
private fun QuickActions(edit: (Editor) -> Unit) {
    Panel(Modifier.fillMaxWidth()) {
        SectionLabel("Quick actions")
        Text(L("Keep your business moving."), fontSize = MaterialTheme.typography.bodySmall.fontSize, color = Muted, modifier = Modifier.padding(bottom = 17.dp))
        listOf(
            "Create invoice" to "Invoice",
            "Record payment" to "Payment",
            "Add customer" to "Customer",
        ).forEach { (label, kind) ->
            Surface(
                onClick = { edit(Editor(kind)) },
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
            ) {
                Row(
                    Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                ) {
                    Glyph(
                        when (kind) {
                            "Payment" -> "Payments"
                            "Customer" -> "Customers"
                            else -> "Invoices"
                        },
                        Modifier.size(17.dp),
                        MaterialTheme.colorScheme.primary,
                    )
                    Text(L(label), fontSize = MaterialTheme.typography.bodySmall.fontSize, modifier = Modifier.weight(1f))
                    Glyph("Arrow", Modifier.size(15.dp), Muted)
                }
            }
        }
    }
}

@Composable
private fun RecentInvoices(
    state: InvoiceListState,
    retry: () -> Unit,
    navigate: (String) -> Unit,
    onInvoiceClick: (InvoiceListItemDto) -> Unit,
) {
    Panel(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                SectionLabel("Recent invoices")
                Text(
                    L("Your latest activity, at a glance."),
                    fontSize = MaterialTheme.typography.bodySmall.fontSize,
                    color = Muted,
                    modifier = Modifier.padding(bottom = 16.dp),
                )
            }
            TextButton({ navigate("Invoices") }) {
                Text(L("View all invoices"), fontSize = MaterialTheme.typography.bodySmall.fontSize)
                Spacer(Modifier.width(6.dp))
                Glyph("Arrow", Modifier.size(15.dp))
            }
        }
        when {
            state.loading -> CircularProgressIndicator()
            state.error != null -> {
                Text(L(state.error))
                TextButton(onClick = retry) { Text(L("Retry")) }
            }
            state.invoices.isEmpty() -> Text(L("No invoices yet."))
            else -> {
                val recent = state.invoices.take(5)
                DataTable(
                    listOf("Invoice", "Customer", "Issue date", "Amount", "Status"),
                    recent.map { invoice ->
                        listOf(
                            invoice.invoiceNumber ?: "—",
                            invoice.customerName,
                            invoice.issueDate ?: "—",
                            invoice.total.display(invoice.currency),
                            invoice.status,
                        )
                    },
                    { index -> onInvoiceClick(recent[index]) },
                    setOf(4),
                )
            }
        }
    }
}
