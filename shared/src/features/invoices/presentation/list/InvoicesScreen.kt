package org.example.ktckmp.features.invoices.presentation.list

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.example.ktckmp.app.L
import org.example.ktckmp.app.navigation.Editor
import org.example.ktckmp.core.ui.*
import org.example.ktckmp.core.ui.ApiMoneyFormatting.display
import org.example.ktckmp.features.invoices.data.InvoiceListQuery
import org.example.ktckmp.features.invoices.data.dto.InvoiceListItemDto
import org.example.ktckmp.features.invoices.presentation.invoiceLifecycleLabel
import org.example.ktckmp.features.invoices.presentation.invoicePaymentLabel

@Composable
fun InvoicesScreen(
    state: InvoiceBrowserState,
    edit: (Editor) -> Unit,
    detail: (InvoiceListItemDto) -> Unit,
    updateQuery: (InvoiceListQuery) -> Unit,
    previousPage: () -> Unit,
    nextPage: () -> Unit,
    retry: () -> Unit,
) {
    val filters = remember { RecordListState().apply { search = state.query.invoiceNumber } }
    LaunchedEffect(filters.search) { updateQuery(state.query.copy(invoiceNumber = filters.search)) }
    RecordListLayout(
        page = "Invoices", subtitle = "From the first draft to the final payment.", filters = filters,
        action = "New invoice", onAction = { edit(Editor("Invoice")) },
        footerLabel = "Invoice list uses server data. New invoice uses demo data.",
        filterBar = { InvoiceFilters(state.query, updateQuery) },
    ) {
        Text(L("Search by invoice number"), color = Muted)
        val result = state.result
        when {
            result.loading -> CircularProgressIndicator()
            result.error != null -> {
                ErrorText(result.error)
                TextButton(retry) { Text(L("Retry")) }
            }
            else -> {
                Text("${result.pagination?.total ?: 0} " + L("Invoices"), color = Muted)
                DataTable(
                    listOf("Invoice", "Customer", "Issue / due date", "Total", "Lifecycle", "Payment status", "Status"),
                    result.invoices.map {
                        listOf(
                            it.invoiceNumber ?: "—", it.customerName,
                            (it.issueDate ?: "—") + "\n" + it.dueDate,
                            it.total.display(it.currency), invoiceLifecycleLabel(it.status),
                            if (it.status == "ISSUED") invoicePaymentLabel(it.paymentStatus) else "—",
                            if (it.isOverdue) "Overdue" else "—",
                        )
                    },
                    { detail(result.invoices[it]) }, setOf(4, 5, 6),
                )
            }
        }
        val pagination = result.pagination
        Row(
            Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(previousPage, enabled = !result.loading && result.error == null && state.requestedPage > 1) {
                Text(L("Previous"))
            }
            Text(
                L("Page") + " ${state.requestedPage} " + L("of") + " ${pagination?.totalPages?.coerceAtLeast(1) ?: "—"}",
                style = LtrRecordTextStyle,
            )
            TextButton(nextPage, enabled = !result.loading && result.error == null && pagination?.hasNextPage == true && state.requestedPage < 100_000) {
                Text(L("Next"))
            }
        }
    }
}
