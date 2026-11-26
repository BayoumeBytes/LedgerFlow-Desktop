package org.example.ktckmp.features.dashboard.presentation

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import org.example.ktckmp.app.navigation.Editor
import org.example.ktckmp.app.L
import org.example.ktckmp.core.model.*
import org.example.ktckmp.core.ui.*
import org.example.ktckmp.features.invoices.data.dto.InvoiceListItemDto
import org.example.ktckmp.features.invoices.presentation.list.InvoiceListState
import org.example.ktckmp.core.ui.ApiMoneyFormatting.display
import org.example.ktckmp.features.products.data.dto.ProductListItemDto
import org.example.ktckmp.features.products.presentation.stock.StockAttentionState
import org.example.ktckmp.features.products.presentation.stock.StockAttentionSection

@Composable
fun Dashboard(
    s: DemoState,
    edit: (Editor) -> Unit,
    navigate: (String) -> Unit,
    detail: (Editor) -> Unit,
    invoiceState: InvoiceListState,
    retryInvoices: () -> Unit,
    onInvoiceClick: (InvoiceListItemDto?) -> Unit,
    stockState: StockAttentionState,
    retryStock: () -> Unit,
    onProductClick: (ProductListItemDto) -> Unit,
    metricsState: DashboardMetricsState,
    selectPeriod: (Int) -> Unit,
    retryMetrics: () -> Unit,
) {

    val period = metricsState.period.ordinal
    val start =
        when (period) {
            0 -> DemoDate.monthStart
            1 -> "2026-11-12"
            else -> "2026-01-01"
        }
    val invoices =
        s.invoices.filter { it.issued in start..DemoDate.Today && it.lifecycle == Lifecycle.Posted }
    val payments = s.payments.filter { it.date in start..DemoDate.Today }
    val compact = LocalCompact.current
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(if (compact) 18.dp else 30.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        item {
            if (compact)
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Heading("Business overview", "Welcome back, Nadine. Here’s where things stand.")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SelectField(
                            "Period",
                            listOf("This month", "Last 7 days", "This year")[period],
                            listOf("This month", "Last 7 days", "This year"),
                            selectPeriod,
                            Modifier.weight(1f),
                        )
                        Action("New invoice", { edit(Editor("Invoice")) })
                    }
                }
            else
                Heading("Business overview", "Welcome back, Nadine. Here’s where things stand.") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SelectField(
                            "Period",
                            listOf("This month", "Last 7 days", "This year")[period],
                            listOf("This month", "Last 7 days", "This year"),
                            selectPeriod,
                            Modifier.width(150.dp),
                        )
                        Action("New invoice", { edit(Editor("Invoice")) })
                    }
                }
        }
        item {
            DashboardMetricsSection(metricsState, retryMetrics)
        }
        item {
            if (compact)
                Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    SalesChart(invoices, payments, period)
                    QuickActions(edit)
                }
            else
                Row(
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(Modifier.weight(2.4f)) { SalesChart(invoices, payments, period) }
                    Box(Modifier.weight(1f)) { QuickActions(edit) }
                }
        }
        item {
            Panel(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        SectionLabel("Recent invoices")
                        Text(
                            L("Your latest activity, at a glance."),
                            fontSize = 11.sp,
                            color = Muted,
                            modifier = Modifier.padding(bottom = 16.dp),
                        )
                    }
                    TextButton({ navigate("Invoices") }) {
                        Text(L("View all invoices"), fontSize = 11.sp)
                        Spacer(Modifier.width(6.dp))
                        Glyph("Arrow", Modifier.size(15.dp))
                    }
                }
                when {
                    invoiceState.loading -> CircularProgressIndicator()

                    invoiceState.error != null -> {
                        Text(invoiceState.error)
                        TextButton(onClick = retryInvoices) {
                            Text("Retry")
                        }
                    }

                    invoiceState.invoices.isEmpty() -> {
                        Text("No invoices yet.")
                    }

                    else -> {
                        val recent = invoiceState.invoices
                            .take(5)

                        DataTable(
                            listOf(
                                "Invoice", "Customer", "Issue date",
                                "Amount", "Status",
                            ),
                            recent.map { invoice ->
                                val paymentStatusLabel = when (invoice.paymentStatus) {
                                    "UNPAID" -> L("Unpaid")
                                    "PARTIALLY_PAID" -> L("Partially paid")
                                    "PAID" -> L("Paid")
                                    else -> L("Unknown")
                                }
                                val statusLabel = when (invoice.status) {
                                    "DRAFT" -> L("Draft")
                                    "VOIDED", "VOID" -> L("Void")
                                    else -> paymentStatusLabel
                                }
                                listOf(
                                    invoice.invoiceNumber ?: "—",
                                    invoice.customerName,
                                    invoice.issueDate ?: "—",
                                    invoice.total.display(invoice.currency),
                                    statusLabel
                                )
                            },
                            { index ->
                                onInvoiceClick(recent[index])
                            },
                            setOf(4),
                        )
                    }
                }

            }
        }
        item {
            StockAttentionSection(
                state = stockState,
                retry = retryStock,
                viewInventory = { navigate("Inventory") },
                onProductClick = onProductClick,
            )
        }
        item {
            Text(
                L("Sales chart and some quick actions use demo data."),
                fontSize = 10.sp,
                color = Muted,
            )
        }
    }

}

@Composable
private fun QuickActions(edit: (Editor) -> Unit) {
    Panel(Modifier.fillMaxWidth()) {
        SectionLabel("Quick actions")
        Text(
            L("Keep your business moving."),
            fontSize = 11.sp,
            color = Muted,
            modifier = Modifier.padding(bottom = 17.dp),
        )
        listOf(
            "Create invoice" to "Invoice",
            "Record payment" to "Payment",
            "Add customer" to "Customer",
        )
            .forEach { (label, kind) ->
                Surface(
                    onClick = { edit(Editor(kind)) },
                    shape = RoundedCornerShape(7.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                ) {
                    Row(
                        Modifier.padding(13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Glyph(
                            when (kind) {
                                "Payment" -> "Payments"
                                "Customer" -> "Customers"
                                else -> "Invoices"
                            },
                            Modifier.size(17.dp),
                            Teal,
                        )
                        Text(L(label), fontSize = 11.sp, modifier = Modifier.weight(1f))
                        Glyph("Arrow", Modifier.size(15.dp), Muted)
                    }
                }
            }
        Text(
            L("Everything stays in this demo workspace."),
            fontSize = 9.sp,
            color = Muted,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
private fun SalesChart(invoices: List<Invoice>, payments: List<Payment>, period: Int) {
    Panel(Modifier.fillMaxWidth()) {
        val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .65f)
        val salesColor = MaterialTheme.colorScheme.primary
        val cashColor = Color(0xFFBE8542)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                SectionLabel("Sales & collections")
                Text(
                    L(if (period == 2) "2026" else "November 2026"),
                    fontSize = 11.sp,
                    color = Muted,
                )
            }
            Badge("USD")
        }
        val count = if (period == 1) 7 else 6
        fun bucket(date: String): Int =
            when (period) {
                1 -> date.takeLast(2).toInt() - 12
                2 -> (date.substring(5, 7).toInt() - 1) / 2
                else -> ((date.takeLast(2).toInt() - 1) / 5).coerceAtMost(5)
            }

        val sales =
            (0 until count).map { b ->
                invoices.filter { bucket(it.issued) == b }.sumOf { it.total }
            }
        val cash =
            (0 until count).map { b ->
                payments.filter { bucket(it.date) == b }.sumOf { it.amount }
            }
        val max = (sales + cash).maxOrNull()?.coerceAtLeast(10000) ?: 10000
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(
                    Modifier
                        .width(54.dp)
                        .height(150.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    listOf(max, max * 2 / 3, max / 3, 0L).forEach {
                        Text(
                            money(it).substringBefore('.'),
                            style = LtrRecordTextStyle,
                            fontSize = 10.sp,
                            color = Muted,
                        )
                    }
                }
                Canvas(
                    Modifier
                        .weight(1f)
                        .height(150.dp)
                ) {
                    for (i in 0..3) {
                        val y = size.height * i / 3
                        drawLine(
                            gridColor,
                            androidx.compose.ui.geometry.Offset(0f, y),
                            androidx.compose.ui.geometry.Offset(size.width, y),
                            1f,
                        )
                    }
                    val step = size.width / count
                    val bw = step * .24f
                    for (i in 0 until count) {
                        val a = size.height * sales[i].toFloat() / max
                        val b = size.height * cash[i].toFloat() / max
                        drawRoundRect(
                            salesColor,
                            androidx.compose.ui.geometry.Offset(
                                step * i + step * .21f,
                                size.height - a,
                            ),
                            androidx.compose.ui.geometry.Size(bw, a),
                            androidx.compose.ui.geometry.CornerRadius(3f),
                        )
                        drawRoundRect(
                            cashColor,
                            androidx.compose.ui.geometry.Offset(
                                step * i + step * .49f,
                                size.height - b,
                            ),
                            androidx.compose.ui.geometry.Size(bw, b),
                            androidx.compose.ui.geometry.CornerRadius(3f),
                        )
                    }
                }
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 66.dp, top = 10.dp),
                horizontalArrangement = Arrangement.SpaceAround,
            ) {
                (when (period) {
                    1 -> (12..18).map { it.toString() }
                    2 ->
                        listOf("Jan–Feb", "Mar–Apr", "May–Jun", "Jul–Aug", "Sep–Oct", "Nov–Dec")

                    else -> listOf("01–05", "06–10", "11–15", "16–20", "21–25", "26–30")
                })
                    .forEach { Text(it, fontSize = 8.sp, color = Muted) }
            }
        }
        Row(Modifier.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            listOf("Invoiced sales" to salesColor, "Payments received" to cashColor).forEach { (label, color) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(7.dp)
                            .background(color, RoundedCornerShape(2.dp))
                    )
                    Text(
                        L(label),
                        fontSize = 9.sp,
                        color = Muted,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
            }
        }
    }
}
