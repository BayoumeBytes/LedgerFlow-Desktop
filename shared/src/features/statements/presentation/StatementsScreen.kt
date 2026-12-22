package org.bayoumebytes.ledgerflow.features.statements.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.app.LocalArabic
import org.bayoumebytes.ledgerflow.core.ui.*
import org.bayoumebytes.ledgerflow.features.customers.presentation.selection.CustomerSelector
import org.bayoumebytes.ledgerflow.features.customers.presentation.selection.CustomerPickerState
import org.bayoumebytes.ledgerflow.features.customers.data.dto.CustomerDto
import org.bayoumebytes.ledgerflow.features.customers.presentation.displayAddress
import org.bayoumebytes.ledgerflow.features.statements.presentation.remote.*
import org.bayoumebytes.ledgerflow.core.network.ApiClient
import org.bayoumebytes.ledgerflow.core.network.ApiConfig
import org.bayoumebytes.ledgerflow.features.printing.GeneratedPdf
import org.bayoumebytes.ledgerflow.features.printing.PdfPreviewDialog
import org.bayoumebytes.ledgerflow.features.printing.buildCustomerStatementPdf
import org.bayoumebytes.ledgerflow.features.statements.data.StatementRepository

@Composable
fun StatementsScreen(viewModel: StatementsViewModel) {
    val picker by viewModel.customerPicker.state.collectAsStateWithLifecycle()
    val statement by viewModel.statement.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val repository = remember { StatementRepository(ApiClient.httpClient, ApiConfig.BASE_URL) }
    val isArabic = LocalArabic.current
    var printing by remember { mutableStateOf(false) }
    var printError by remember { mutableStateOf<String?>(null) }
    var previewPdf by remember { mutableStateOf<GeneratedPdf?>(null) }
    LaunchedEffect(viewModel) { viewModel.customerPicker.ensureLoaded() }
    previewPdf?.let { document ->
        PdfPreviewDialog(document) { previewPdf = null }
        return
    }
    StatementsContent(
        picker, statement,
        viewModel.customerPicker::ensureLoaded, viewModel::searchCustomers, viewModel::selectCustomer,
        viewModel.customerPicker::loadMore, viewModel.customerPicker::retry,
        viewModel.statement::applyRange, viewModel.statement::previousPage,
        viewModel.statement::nextPage, viewModel.statement::retry,
        setIncludeVoided = viewModel.statement::setIncludeVoided,
        printStatement = {
            if (!printing && statement.customerId != null) scope.launch {
                printing = true
                printError = null
                try {
                    previewPdf = buildCustomerStatementPdf(repository, statement.customerId!!, statement.from, statement.to, isArabic, statement.includeVoided)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    printError = "Could not prepare or print the customer statement."
                } finally {
                    printing = false
                }
            }
        },
        printing = printing,
        printError = printError,
    )
}

@Composable
private fun StatementsContent(
    picker: CustomerPickerState, state: CustomerStatementState,
    openCustomers: () -> Unit, searchCustomers: (String) -> Unit, selectCustomer: (CustomerDto) -> Unit,
    moreCustomers: () -> Unit, retryCustomers: () -> Unit,
    applyRange: (String, String) -> Unit, previous: () -> Unit, next: () -> Unit, retry: () -> Unit,
    printStatement: () -> Unit, printing: Boolean, printError: String?,
    setIncludeVoided: (Boolean) -> Unit,
) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(if (LocalCompact.current) 18.dp else 30.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item { Heading("Statements", "Account statement · كشف حساب") }
        item { Panel(Modifier.fillMaxWidth()) { StatementDateFilters(state, applyRange, setIncludeVoided) } }
        item {
            CustomerSelector(
                state = picker, onOpen = openCustomers, onSearch = searchCustomers,
                onSelect = selectCustomer, onLoadMore = moreCustomers, onRetry = retryCustomers,
            )
        }
        item {
            Panel(Modifier.fillMaxWidth()) {
                SectionLabel("Account statement · كشف حساب")
                androidx.compose.material3.OutlinedButton(
                    onClick = printStatement,
                    enabled = !printing && !state.loading && state.report != null,
                ) { Text(L(if (printing) "Preparing…" else "Preview / print statement")) }
                printError?.let { ErrorText(it) }
                CustomerStatementContent(state, previous, next, retry, customerAddress = picker.selected?.displayAddress())
            }
        }
        item { Text(L("Statements are loaded from the server."), color = Muted) }
    }
}
