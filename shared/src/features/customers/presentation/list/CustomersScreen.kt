package org.bayoumebytes.ledgerflow.features.customers.presentation.list

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.app.navigation.Editor
import org.bayoumebytes.ledgerflow.core.ui.*
import org.bayoumebytes.ledgerflow.features.customers.data.dto.CustomerDto
import org.bayoumebytes.ledgerflow.features.customers.presentation.displayAddress
import org.bayoumebytes.ledgerflow.features.customers.presentation.displayCurrentBalance

@Composable
fun CustomersScreen(
    state: CustomerListState,
    showArchived: Boolean,
    setShowArchived: (Boolean) -> Unit,
    archive: (CustomerDto) -> Unit,
    restore: (CustomerDto) -> Unit,
    edit: (Editor) -> Unit,
    detail: (CustomerDto) -> Unit,
    setSearch: (String) -> Unit,
    previousPage: () -> Unit,
    nextPage: () -> Unit,
    retry: () -> Unit,
) {
    // Each tab has its own list state, so search restarts from that list's own value.
    val filters = remember(showArchived) { RecordListState().apply { search = state.search } }
    LaunchedEffect(filters.search) { setSearch(filters.search) }
    var confirming by remember(showArchived) { mutableStateOf<CustomerDto?>(null) }
    RecordListLayout(
        page = "Customers", subtitle = "Good relationships start with a clear picture.", filters = filters,
        action = "Add customer", onAction = { edit(Editor("Customer")) },
        filterBar = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(!showArchived, { setShowArchived(false) }, { Text(L("Active")) })
                FilterChip(showArchived, { setShowArchived(true) }, { Text(L("Archived")) })
            }
        },
        footerLabel = "Customers are loaded and created on the server.",
    ) {
        Text(L("Search this page by name, email or phone"), color = Muted)
        when {
            state.loading && state.pagination == null -> CircularProgressIndicator()
            state.error != null -> {
                ErrorText(state.error)
                TextButton(retry) { Text(L("Retry")) }
            }
            else -> {
                Text("${state.pagination?.total ?: 0} " + L("Customers"), color = Muted)
                ErrorText(state.actionError)
                val records = state.visibleCustomers
                DataTable(
                    listOf("Customer", "Contact", "Location", "Current balance"),
                    records.map { listOf(it.name.detailValue(), it.email.detailValue(), it.displayAddress().takeUnless { address -> address == "—" }.detailValue(), it.displayCurrentBalance()) },
                    { detail(records[it]) },
                    trailing = { index ->
                        val customer = records[index]
                        OutlinedButton(
                            { if (showArchived) restore(customer) else confirming = customer },
                            enabled = customer.id !in state.busyIds,
                        ) { Text(L(if (showArchived) "Restore" else "Archive")) }
                    },
                    emptyTitle = if (showArchived && state.search.isBlank()) "No archived customers" else "No matching records",
                    emptyHint = if (showArchived && state.search.isBlank()) "Archived customers appear here and can be restored." else "Try another search or adjust your filters.",
                )
            }
        }
        confirming?.let { customer ->
            ConfirmDialog(
                title = "Archive customer",
                message = ArchiveConfirmMessage,
                confirmLabel = "Archive",
                onConfirm = { confirming = null; archive(customer) },
                onDismiss = { confirming = null },
            )
        }
        Row(
            Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(previousPage, enabled = !state.loading && state.error == null && state.requestedPage > 1) {
                Text(L("Previous"))
            }
            Text(
                L("Page") + " ${state.requestedPage} " + L("of") + " ${state.pagination?.totalPages?.coerceAtLeast(1) ?: "—"}",
                style = LtrRecordTextStyle,
            )
            TextButton(nextPage, enabled = !state.loading && state.error == null && state.pagination?.hasNextPage == true && state.requestedPage < 100_000) {
                Text(L("Next"))
            }
        }
    }
}

/** Shown before archiving, from the list and from the customer detail. */
const val ArchiveConfirmMessage =
    "Invoices and payments for this customer are kept. New invoices and payments are blocked until the customer is restored."
