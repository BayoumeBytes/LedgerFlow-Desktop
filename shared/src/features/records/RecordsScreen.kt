package org.example.ktckmp.features.records

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import org.example.ktckmp.Editor
import org.example.ktckmp.app.L
import org.example.ktckmp.core.model.*
import org.example.ktckmp.core.ui.*

val statementCustomer = mutableStateOf(1)

@Composable
fun RecordsScreen(page: String, s: DemoState, edit: (Editor) -> Unit, detail: (Editor) -> Unit) {
    var search by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(0) }
    var paymentFilter by rememberSaveable { mutableStateOf(0) }
    var customerFilter by rememberSaveable { mutableStateOf(0) }
    var from by rememberSaveable { mutableStateOf("2026-01-01") }
    var to by rememberSaveable { mutableStateOf(DemoDate.Today) }
    val kind =
        when (page) {
            "Customers" -> "Customer"
            "Products" -> "Product"
            "Inventory" -> "Adjustment"
            "Invoices" -> "Invoice"
            "Payments" -> "Payment"
            "Expenses" -> "Expense"
            else -> ""
        }
    val action =
        when (page) {
            "Customers" -> "Add customer"
            "Products" -> "Add product"
            "Inventory" -> "Adjust stock"
            "Invoices" -> "New invoice"
            "Payments" -> "Record payment"
            "Expenses" -> "Add expense"
            else -> ""
        }
    val options =
        when (page) {
            "Products" -> listOf("All categories") + s.products.map { it.category }.distinct()
            "Inventory" -> listOf("All products", "Low stock", "Archived")
            "Invoices" -> listOf("All lifecycles", "Draft", "Posted", "Void")
            "Payments",
            "Expenses" -> listOf("All methods", "Cash", "Bank transfer", "Card")

            else -> emptyList()
        }
    val dates = page in listOf("Payments", "Expenses", "Statements", "Reports")
    val compact = LocalCompact.current
    var showInvoiceFilters by remember { mutableStateOf(false) }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(if (compact) 18.dp else 30.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            Heading(
                page,
                when (page) {
                    "Customers" -> "Good relationships start with a clear picture."
                    "Products" -> "Your catalogue, thoughtfully organised."
                    "Inventory" -> "Know what’s on hand and what needs attention."
                    "Invoices" -> "From the first draft to the final payment."
                    "Payments" -> "A clear record of every collection."
                    "Statements" -> "Account statement · كشف حساب"
                    "Reports" -> "A practical view of your business numbers."
                    else -> "Keep everyday business costs in view."
                },
            )
        }
        if (kind.isNotEmpty())
            item {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SearchField(search, { search = it }, modifier = Modifier.weight(1f))
                    if (!compact)
                        Action(
                            action,
                            { edit(Editor(kind)) },
                            enabled = page != "Expenses" || s.role != DemoRole.Salesperson,
                        )
                }
                if (compact) Action(action, { edit(Editor(kind)) })
            }
        if (page == "Invoices")
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    items(listOf("All lifecycles", "Draft", "Posted", "Void", "Overdue")) { status
                        ->
                        val index =
                            listOf("All lifecycles", "Draft", "Posted", "Void", "Overdue")
                                .indexOf(status)
                        FilterChip(
                            selected = filter == index,
                            onClick = { filter = index },
                            label = { Text(L(status)) },
                        )
                    }
                    item {
                        val count =
                            listOf(
                                paymentFilter != 0,
                                customerFilter != 0,
                                from != "2026-01-01" || to != DemoDate.Today,
                            )
                                .count { it }
                        OutlinedButton(onClick = { showInvoiceFilters = true }) {
                            Text(L("Filter") + if (count > 0) " ($count)" else "")
                        }
                    }
                }
            }
        else if (options.isNotEmpty())
            item {
                SelectField(
                    "Filter",
                    options[filter],
                    options,
                    { filter = it },
                    if (compact) Modifier.fillMaxWidth() else Modifier.width(190.dp),
                )
            }
        if (dates)
            item {
                Panel {
                    Text(
                        L("Date range"),
                        fontSize = 11.sp,
                        color = Muted,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Field("From · YYYY-MM-DD", from, { from = it }, Modifier.weight(1f))
                        Field("To · YYYY-MM-DD", to, { to = it }, Modifier.weight(1f))
                    }
                    ErrorText(
                        if (!DemoDate.valid(from) || !DemoDate.valid(to) || from > to)
                            "Enter a valid date range."
                        else null
                    )
                }
            }
        if (page == "Statements") item { Statement(s, from, to) }
        else if (page == "Reports") item { Reports(s, from, to) }
        else
            item {
                Panel(Modifier.fillMaxWidth()) {
                    val q = search.trim().lowercase()
                    when (page) {
                        "Customers" -> {
                            val records =
                                s.customers.filter {
                                    q in (it.name + it.email + it.phone).lowercase()
                                }
                            CountLabel(records.size, "Customers")
                            DataTable(
                                listOf("Customer", "Contact", "Location", "Current balance"),
                                records.map {
                                    listOf(it.name, it.email, it.address, money(s.balance(it.id)))
                                },
                                { detail(Editor("Customer", records[it].id)) },
                            )
                        }

                        "Products" -> {
                            val records =
                                s.products.filter {
                                    q in (it.name + it.sku).lowercase() &&
                                            (filter == 0 || it.category == options[filter])
                                }
                            CountLabel(records.size, "Products")
                            DataTable(
                                listOf(
                                    "Product",
                                    "SKU / category",
                                    "Selling price",
                                    "Cost",
                                    "Status",
                                ),
                                records.map {
                                    listOf(
                                        it.name,
                                        it.sku + " · " + it.category,
                                        money(it.price),
                                        money(it.cost),
                                        if (it.active) "Active" else "Archived",
                                    )
                                },
                                { detail(Editor("Product", records[it].id)) },
                                setOf(4),
                            )
                        }

                        "Inventory" -> {
                            val records =
                                s.products.filter {
                                    q in (it.name + it.sku).lowercase() &&
                                            when (filter) {
                                                1 -> it.stock <= it.threshold && it.active
                                                2 -> !it.active
                                                else -> true
                                            }
                                }
                            CountLabel(records.size, "Products")
                            DataTable(
                                listOf("Product", "SKU", "Stock on hand", "Threshold", "Status"),
                                records.map {
                                    listOf(
                                        it.name,
                                        it.sku,
                                        "${it.stock} · ${it.unit}",
                                        it.threshold.toString(),
                                        if (!it.active) "Archived"
                                        else if (it.stock <= it.threshold) "Low stock"
                                        else "In stock",
                                    )
                                },
                                { detail(Editor("Product", records[it].id)) },
                                setOf(4),
                            )
                        }

                        "Invoices" -> {
                            val records =
                                s.invoices
                                    .filter {
                                        q in
                                                (it.number + s.customer(it.customerId).name)
                                                    .lowercase() &&
                                                (filter == 0 ||
                                                        if (filter == 4) s.overdue(it)
                                                        else it.lifecycle.name == options[filter]) &&
                                                (paymentFilter == 0 ||
                                                        it.lifecycle == Lifecycle.Posted &&
                                                        s.paymentStatus(it) ==
                                                        listOf(
                                                            "All payment statuses",
                                                            "Unpaid",
                                                            "Partially paid",
                                                            "Paid",
                                                        )[paymentFilter]) &&
                                                (customerFilter == 0 ||
                                                        it.customerId ==
                                                        s.customers[customerFilter - 1].id) &&
                                                it.issued in from..to
                                    }
                                    .sortedByDescending { it.id }
                            CountLabel(records.size, "Invoices")
                            DataTable(
                                listOf(
                                    "Invoice",
                                    "Customer",
                                    "Issue / due date",
                                    "Total",
                                    "Lifecycle",
                                    "Payment status",
                                    "Status",
                                ),
                                records.map {
                                    listOf(
                                        it.number,
                                        s.customer(it.customerId).name,
                                        it.issued + "\n" + it.due,
                                        money(it.total),
                                        it.lifecycle.name,
                                        if (it.lifecycle == Lifecycle.Posted) s.paymentStatus(it)
                                        else "—",
                                        if (s.overdue(it)) "Overdue" else "—",
                                    )
                                },
                                { detail(Editor("Invoice", records[it].id)) },
                                setOf(4, 5, 6),
                            )
                        }

                        "Payments" -> {
                            val records =
                                s.payments
                                    .filter {
                                        q in
                                                (it.number +
                                                        it.reference +
                                                        s.customer(it.customerId).name)
                                                    .lowercase() &&
                                                (filter == 0 || it.method == options[filter]) &&
                                                it.date in from..to
                                    }
                                    .sortedByDescending { it.id }
                            CountLabel(records.size, "Payments")
                            DataTable(
                                listOf("Payment", "Customer", "Date", "Method", "Amount"),
                                records.map {
                                    listOf(
                                        it.number,
                                        s.customer(it.customerId).name,
                                        it.date,
                                        it.method,
                                        money(it.amount),
                                    )
                                },
                                { detail(Editor("Payment", records[it].id)) },
                            )
                            InfoRow("Payments received", money(records.sumOf { it.amount }), true)
                        }

                        "Expenses" -> {
                            val records =
                                s.expenses
                                    .filter {
                                        q in (it.category + it.notes + it.reference).lowercase() &&
                                                (filter == 0 || it.method == options[filter]) &&
                                                it.date in from..to
                                    }
                                    .sortedByDescending { it.date }
                            CountLabel(records.size, "Expenses")
                            DataTable(
                                listOf("Reference", "Category", "Date", "Method", "Amount"),
                                records.map {
                                    listOf(
                                        it.reference,
                                        it.category,
                                        it.date,
                                        it.method,
                                        money(it.amount),
                                    )
                                },
                                { edit(Editor("Expense", records[it].id)) },
                            )
                            InfoRow("Expenses", money(records.sumOf { it.amount }), true)
                        }
                    }
                }
            }
        item {
            Text(
                L("Local demo · USD only · changes reset on restart"),
                fontSize = 10.sp,
                color = Muted,
            )
        }
    }
    if (showInvoiceFilters)
        FormDialog("Filter", { showInvoiceFilters = false }) {
            var stagedPayment by remember { mutableStateOf(paymentFilter) }
            var stagedCustomer by remember { mutableStateOf(customerFilter) }
            var stagedFrom by remember { mutableStateOf(from) }
            var stagedTo by remember { mutableStateOf(to) }
            val statuses = listOf("All payment statuses", "Unpaid", "Partially paid", "Paid")
            val names = listOf("All customers") + s.customers.map { it.name }
            SelectField("Payment status", statuses[stagedPayment], statuses, { stagedPayment = it })
            SelectField("Customer", names[stagedCustomer], names, { stagedCustomer = it })
            SectionLabel("Date range")
            Field("From · YYYY-MM-DD", stagedFrom, { stagedFrom = it })
            Field("To · YYYY-MM-DD", stagedTo, { stagedTo = it })
            val valid =
                DemoDate.valid(stagedFrom) && DemoDate.valid(stagedTo) && stagedFrom <= stagedTo
            ErrorText(if (valid) null else "Enter a valid date range.")
            OutlinedButton(
                enabled = valid,
                onClick = {
                    paymentFilter = stagedPayment
                    customerFilter = stagedCustomer
                    from = stagedFrom
                    to = stagedTo
                    showInvoiceFilters = false
                },
            ) {
                Text(L("Apply filters"))
            }
        }
}

@Composable
private fun CountLabel(count: Int, label: String) {
    Row(
        Modifier.padding(bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(L(label), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        Badge(count.toString())
    }
}

@Composable
fun Statement(s: DemoState, from: String, to: String) {
    val selected = statementCustomer.value
    val c = s.customers.firstOrNull { it.id == selected } ?: s.customers.first()
    val all = s.entries(c.id)
    val opening = c.opening + all.filter { it.date < from }.sumOf { it.debit - it.credit }
    val entries = all.filter { it.date in from..to }
    var running = opening
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        SelectField(
            "Customer",
            c.name,
            s.customers.map { it.name },
            { statementCustomer.value = s.customers[it].id },
        )
        Panel {
            SectionLabel("Account statement · كشف حساب")
            Text(c.name, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            Text(
                c.address,
                fontSize = 12.sp,
                color = Muted,
                modifier = Modifier.padding(top = 6.dp, bottom = 16.dp),
            )
            InfoRow("Opening balance", money(opening), true)
            val rows =
                entries.map {
                    running += it.debit - it.credit
                    listOf(
                        it.date,
                        it.reference,
                        it.type,
                        if (it.debit == 0L) "—" else money(it.debit),
                        if (it.credit == 0L) "—" else money(it.credit),
                        money(running),
                    )
                }
            DataTable(
                listOf("Date", "Reference", "Type", "Debit", "Credit", "Running balance"),
                rows,
                {},
            )
            InfoRow("Closing balance", money(running), true)
            Text(
                L("Opening balance includes transactions before the selected start date."),
                fontSize = 10.sp,
                color = Muted,
            )
        }
    }
}

@Composable
private fun Reports(s: DemoState, from: String, to: String) {
    val invoices = s.invoices.filter { it.lifecycle != Lifecycle.Draft && it.issued in from..to }
    val sales =
        invoices.sumOf { it.total } -
                s.invoices
                    .filter { it.lifecycle == Lifecycle.Void && it.voidDate in from..to }
                    .sumOf { it.total }
    val collected = s.payments.filter { it.date in from..to }
    val expenses = s.expenses.filter { it.date in from..to }
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Panel {
            SectionLabel("Sales report")
            InfoRow("Invoiced sales", money(sales), true)
            InfoRow("Posted invoice count", invoices.size.toString())
            Text(
                L("Sales include posted invoices less reversals in the selected period."),
                fontSize = 11.sp,
                color = Muted,
            )
        }
        Panel {
            SectionLabel("Collections report")
            DataTable(
                listOf("Method", "Payments received"),
                listOf("Cash", "Bank transfer", "Card").map { m ->
                    listOf(m, money(collected.filter { it.method == m }.sumOf { it.amount }))
                },
                {},
            )
            InfoRow("Total collections", money(collected.sumOf { it.amount }), true)
        }
        Panel {
            SectionLabel("Outstanding receivables")
            Text(
                L("As of demo today · opening balances included"),
                color = Muted,
                fontSize = 11.sp,
                modifier = Modifier.padding(bottom = 12.dp),
            )
            val customers = s.customers.filter { s.balance(it.id) > 0 }
            DataTable(
                listOf("Customer", "Current balance"),
                customers.map { listOf(it.name, money(s.balance(it.id))) },
                {},
            )
            InfoRow("Total receivables", money(customers.sumOf { s.balance(it.id) }), true)
        }
        Panel {
            SectionLabel("Expense summary")
            DataTable(
                listOf("Category", "Amount"),
                expenses
                    .groupBy { it.category }
                    .map { (category, items) ->
                        listOf(category, money(items.sumOf { it.amount }))
                    },
                {},
            )
            InfoRow("Total expenses", money(expenses.sumOf { it.amount }), true)
        }
        Panel {
            SectionLabel("Inventory valuation")
            InfoRow(
                "Current stock at catalogue cost",
                money(s.products.sumOf { it.stock * it.cost }),
                true,
            )
            Text(
                L(
                    "Current snapshot, including archived stock. Simplified catalogue cost; no FIFO, tax accounting or profit calculation."
                ),
                fontSize = 11.sp,
                color = Muted,
            )
        }
    }
}
