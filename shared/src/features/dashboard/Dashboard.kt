package org.example.ktckmp.features.dashboard

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import org.example.ktckmp.Editor
import org.example.ktckmp.app.L
import org.example.ktckmp.core.model.*
import org.example.ktckmp.core.ui.*
import org.example.ktckmp.features.invoices.InvoiceDto
import org.example.ktckmp.features.invoices.InvoiceUiState

@Composable
fun Dashboard(
    s: DemoState,
    edit: (Editor) -> Unit,
    navigate: (String) -> Unit,
    detail: (Editor) -> Unit,
    invoiceState: InvoiceUiState,
    retryInvoices: () -> Unit,
    onInvoiceClick: (InvoiceDto?) -> Unit
) {

    var selectedInvoice by remember { mutableStateOf<InvoiceDto?>(null) }


    var period by rememberSaveable { mutableStateOf(0) }
    val start =
        when (period) {
            0 -> DemoDate.monthStart
            1 -> "2026-11-12"
            else -> "2026-01-01"
        }
    val invoices =
        s.invoices.filter { it.issued in start..DemoDate.Today && it.lifecycle == Lifecycle.Posted }
    val payments = s.payments.filter { it.date in start..DemoDate.Today }
    val expenses = s.expenses.filter { it.date in start..DemoDate.Today }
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
                            { period = it },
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
                            { period = it },
                            Modifier.width(150.dp),
                        )
                        Action("New invoice", { edit(Editor("Invoice")) })
                    }
                }
        }
        item {
            val metrics =
                listOf(
                    Triple(
                        "Invoiced sales",
                        money(invoices.sumOf { it.total }),
                        "Posted invoices in period",
                    ),
                    Triple(
                        "Payments received",
                        money(payments.sumOf { it.amount }),
                        "Cash collected in period",
                    ),
                    Triple(
                        "Outstanding balances",
                        money(s.customers.sumOf { s.balance(it.id) }),
                        "All customer balances · today",
                    ),
                    Triple("Expenses", money(expenses.sumOf { it.amount }), "Recorded in period"),
                )
            if (compact)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    metrics.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            pair.forEach {
                                Metric(it.first, it.second, it.third, Modifier.weight(1f))
                            }
                        }
                    }
                }
            else
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    metrics.forEach { Metric(it.first, it.second, it.third, Modifier.weight(1f)) }
                }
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
                /*val recent = s.invoices.sortedByDescending { it.issued }.take(5)*/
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
                                listOf(
                                    invoice.invoiceNumber,
                                    invoice.client.fullName,
                                    invoice.issued,
                                    money(invoice.lineTotal),
                                    paymentStatusLabel
                                )
                            },
                            { index ->
                                onInvoiceClick(recent[index])
                            },
                            setOf(4),
                        )
                    }
                }
//                DataTable(
//                    listOf("Invoice", "Customer", "Issue date", "Amount", "Status"),
//                    recent.map {
//                        listOf(
//                            it.number,
//                            s.customer(it.customerId).name,
//                            it.issued,
//                            money(it.total),
//                            if (it.lifecycle != Lifecycle.Posted) it.lifecycle.name
//                            else s.paymentStatus(it),
//                        )
//                    },
//                    { detail(Editor("Invoice", recent[it].id)) },
//                    setOf(4),
//                )
            }
        }
        item {
            Panel(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        L("Stock needs attention"),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton({ navigate("Inventory") }) {
                        Text(L("View inventory"), fontSize = 11.sp)
                    }
                }
                val low = s.products.filter { it.stock <= it.threshold && it.active }
                DataTable(
                    listOf("Product", "SKU", "Available", "Status"),
                    low.map { listOf(it.name, it.sku, "${it.stock} ${it.unit}", "Low stock") },
                    { detail(Editor("Product", low[it].id)) },
                    setOf(3),
                )
            }
        }
        item {
            Text(
                L("Demo date: 18 November 2026 · All amounts in USD"),
                fontSize = 10.sp,
                color = Muted,
            )
        }
    }

    selectedInvoice?.let { invoice ->
        FormDialog(
            title = "Invoice",
            close = { selectedInvoice = null },
        ) {
            val paymentStatusLabel = when (invoice.paymentStatus) {
                "UNPAID" -> L("Unpaid")
                "PARTIALLY_PAID" -> L("Partially paid")
                "PAID" -> L("Paid")
                else -> L("Unknown")
            }
            InfoRow("Invoice", invoice.invoiceNumber)
            InfoRow("Customer", invoice.client.fullName)
            InfoRow("Phone", invoice.client.phone)
            InfoRow("Issue date", invoice.issued)
            InfoRow("Description", invoice.description)
            InfoRow("Quantity", invoice.quantity.toString())
            InfoRow("Amount", money(invoice.lineTotal))
            InfoRow("Payment status", L(paymentStatusLabel))
        }
    }
}

@Composable
private fun Metric(title: String, value: String, note: String, modifier: Modifier) {
    Panel(modifier) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(L(title), fontSize = 11.sp, color = Muted, modifier = Modifier.weight(1f))
            Glyph(
                when (title) {
                    "Invoiced sales" -> "Reports"
                    "Payments received" -> "Payments"
                    "Expenses" -> "Expenses"
                    else -> "Customers"
                },
                Modifier.size(17.dp),
                Teal,
            )
        }
        Text(
            value,
            style = LtrRecordTextStyle,
            fontSize = if (LocalCompact.current) 21.sp else 25.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 16.dp, bottom = 12.dp),
        )
        Text(L(note), fontSize = 11.sp, color = Muted)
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
