package org.example.ktckmp.features.invoices.presentation.list

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.*
import org.example.ktckmp.app.L
import org.example.ktckmp.core.model.*
import org.example.ktckmp.core.ui.*

@Composable
internal fun InvoiceFilters(s: DemoState, filters: RecordListState) {
    var showInvoiceFilters by remember { mutableStateOf(false) }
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
                selected = filters.filter == index,
                onClick = { filters.filter = index },
                label = { Text(L(status)) },
            )
        }
        item {
            val count =
                listOf(
                    filters.paymentFilter != 0,
                    filters.customerFilter != 0,
                    filters.from != "2026-01-01" || filters.to != DemoDate.Today,
                )
                    .count { it }
            OutlinedButton(onClick = { showInvoiceFilters = true }) {
                Text(L("Filter") + if (count > 0) " ($count)" else "")
            }
        }
    }
    if (showInvoiceFilters)
        FormDialog("Filter", { showInvoiceFilters = false }) {
            var stagedPayment by remember { mutableStateOf(filters.paymentFilter) }
            var stagedCustomer by remember { mutableStateOf(filters.customerFilter) }
            var stagedFrom by remember { mutableStateOf(filters.from) }
            var stagedTo by remember { mutableStateOf(filters.to) }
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
                    filters.paymentFilter = stagedPayment
                    filters.customerFilter = stagedCustomer
                    filters.from = stagedFrom
                    filters.to = stagedTo
                    showInvoiceFilters = false
                },
            ) {
                Text(L("Apply filters"))
            }
        }
}
