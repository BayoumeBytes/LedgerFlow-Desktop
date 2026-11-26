package org.example.ktckmp.features.invoices.presentation.list

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.*
import org.example.ktckmp.app.navigation.Editor
import org.example.ktckmp.core.model.*
import org.example.ktckmp.core.ui.*

@Composable
fun InvoicesScreen(s: DemoState, edit: (Editor) -> Unit, detail: (Editor) -> Unit) {
    val filters = rememberRecordListState()
    val options = listOf("All lifecycles", "Draft", "Posted", "Void")
    RecordListLayout(
        page = "Invoices", subtitle = "From the first draft to the final payment.", filters = filters,
        action = "New invoice", onAction = { edit(Editor("Invoice")) },
        options = options,
        filterBar = { InvoiceFilters(s, filters) },
    ) {
        val q = filters.search.trim().lowercase()
        val records =
            s.invoices
                .filter {
                    q in
                            (it.number + s.customer(it.customerId).name)
                                .lowercase() &&
                            (filters.filter == 0 ||
                                    if (filters.filter == 4) s.overdue(it)
                                    else it.lifecycle.name == options[filters.filter]) &&
                            (filters.paymentFilter == 0 ||
                                    it.lifecycle == Lifecycle.Posted &&
                                    s.paymentStatus(it) ==
                                    listOf(
                                        "All payment statuses",
                                        "Unpaid",
                                        "Partially paid",
                                        "Paid",
                                    )[filters.paymentFilter]) &&
                            (filters.customerFilter == 0 ||
                                    it.customerId ==
                                    s.customers[filters.customerFilter - 1].id) &&
                            it.issued in filters.from..filters.to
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
}
