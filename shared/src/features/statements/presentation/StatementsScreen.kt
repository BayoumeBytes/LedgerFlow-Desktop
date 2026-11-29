package org.bayoumebytes.ledgerflow.features.statements.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.ui.*
import org.bayoumebytes.ledgerflow.features.customers.presentation.selection.CustomerSelector
import org.bayoumebytes.ledgerflow.features.customers.presentation.selection.CustomerPickerState
import org.bayoumebytes.ledgerflow.features.customers.data.dto.CustomerDto
import org.bayoumebytes.ledgerflow.features.customers.presentation.displayAddress
import org.bayoumebytes.ledgerflow.features.statements.presentation.remote.*

@Composable
fun StatementsScreen(viewModel: StatementsViewModel) {
    val picker by viewModel.customerPicker.state.collectAsStateWithLifecycle()
    val statement by viewModel.statement.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.customerPicker.ensureLoaded() }
    StatementsContent(
        picker, statement,
        viewModel.customerPicker::ensureLoaded, viewModel::searchCustomers, viewModel::selectCustomer,
        viewModel.customerPicker::loadMore, viewModel.customerPicker::retry,
        viewModel.statement::applyRange, viewModel.statement::previousPage,
        viewModel.statement::nextPage, viewModel.statement::retry,
    )
}

@Composable
private fun StatementsContent(
    picker: CustomerPickerState, state: CustomerStatementState,
    openCustomers: () -> Unit, searchCustomers: (String) -> Unit, selectCustomer: (CustomerDto) -> Unit,
    moreCustomers: () -> Unit, retryCustomers: () -> Unit,
    applyRange: (String, String) -> Unit, previous: () -> Unit, next: () -> Unit, retry: () -> Unit,
) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(if (LocalCompact.current) 18.dp else 30.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item { Heading("Statements", "Account statement · كشف حساب") }
        item { Panel(Modifier.fillMaxWidth()) { StatementDateFilters(state, applyRange) } }
        item {
            CustomerSelector(
                state = picker, onOpen = openCustomers, onSearch = searchCustomers,
                onSelect = selectCustomer, onLoadMore = moreCustomers, onRetry = retryCustomers,
            )
        }
        item {
            Panel(Modifier.fillMaxWidth()) {
                SectionLabel("Account statement · كشف حساب")
                CustomerStatementContent(state, previous, next, retry, customerAddress = picker.selected?.displayAddress())
            }
        }
        item { Text(L("Statements are loaded from the server."), color = Muted) }
    }
}
