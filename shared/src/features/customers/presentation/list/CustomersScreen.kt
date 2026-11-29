package org.bayoumebytes.ledgerflow.features.customers.presentation.list

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.app.navigation.Editor
import org.bayoumebytes.ledgerflow.core.ui.*
import org.bayoumebytes.ledgerflow.features.customers.data.dto.CustomerDto
import org.bayoumebytes.ledgerflow.features.customers.presentation.displayAddress
import org.bayoumebytes.ledgerflow.features.customers.presentation.displayCurrentBalance

@Composable
fun CustomersScreen(
    state: CustomerListState,
    edit: (Editor) -> Unit,
    detail: (CustomerDto) -> Unit,
    setSearch: (String) -> Unit,
    previousPage: () -> Unit,
    nextPage: () -> Unit,
    retry: () -> Unit,
    offline: Boolean = false,
) {
    val filters = remember { RecordListState().apply { search = state.search } }
    LaunchedEffect(filters.search) { setSearch(filters.search) }
    RecordListLayout(
        page = "Customers", subtitle = "Good relationships start with a clear picture.", filters = filters,
        action = "Add customer", onAction = { edit(Editor("Customer")) },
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
                val records = state.visibleCustomers
                DataTable(
                    listOf("Customer", "Contact", "Location", "Current balance"),
                    records.map { listOf(it.name.detailValue(), it.email.detailValue(), it.displayAddress().takeUnless { address -> address == "—" }.detailValue(), if (offline && it.currentBalance?.amount == null) "—" else it.displayCurrentBalance()) },
                    { detail(records[it]) },
                )
            }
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
