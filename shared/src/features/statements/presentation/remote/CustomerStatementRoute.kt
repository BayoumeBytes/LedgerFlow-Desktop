package org.bayoumebytes.ledgerflow.features.statements.presentation.remote

import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.app.LocalArabic
import org.bayoumebytes.ledgerflow.core.network.ApiClient
import org.bayoumebytes.ledgerflow.core.network.ApiConfig
import org.bayoumebytes.ledgerflow.core.ui.ErrorText
import org.bayoumebytes.ledgerflow.core.ui.FormDialog
import org.bayoumebytes.ledgerflow.features.statements.data.StatementRepository
import org.bayoumebytes.ledgerflow.features.printing.GeneratedPdf
import org.bayoumebytes.ledgerflow.features.printing.PdfPreviewDialog
import org.bayoumebytes.ledgerflow.features.printing.buildCustomerStatementPdf

@Composable
fun CustomerStatementRoute(customerId: String, close: () -> Unit) {
    val scope = rememberCoroutineScope()
    val presenter = remember(customerId, scope) {
        CustomerStatementPresenter(StatementRepository(ApiClient.httpClient, ApiConfig.BASE_URL), customerId, scope)
    }
    val state by presenter.state.collectAsStateWithLifecycle()
    val repository = remember { StatementRepository(ApiClient.httpClient, ApiConfig.BASE_URL) }
    val isArabic = LocalArabic.current
    var printing by remember(customerId) { mutableStateOf(false) }
    var printError by remember(customerId) { mutableStateOf<String?>(null) }
    var previewPdf by remember(customerId) { mutableStateOf<GeneratedPdf?>(null) }
    LaunchedEffect(presenter) { presenter.retry() }
    DisposableEffect(presenter) { onDispose { presenter.cancel() } }
    previewPdf?.let { document ->
        PdfPreviewDialog(document) { previewPdf = null }
        return
    }
    FormDialog("Account statement · كشف حساب", close) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    if (!printing) scope.launch {
                        printing = true
                        printError = null
                        try {
                            previewPdf = buildCustomerStatementPdf(repository, customerId, state.from, state.to, isArabic, state.includeVoided)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            printError = "Could not prepare or print the customer statement."
                        } finally {
                            printing = false
                        }
                    }
                },
                enabled = !printing && !state.loading && state.report != null,
            ) { Text(L(if (printing) "Preparing…" else "Preview / print statement")) }
            if (printing) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
        }
        printError?.let { ErrorText(it) }
        StatementDateFilters(state, presenter::applyRange, presenter::setIncludeVoided)
        CustomerStatementContent(state, presenter::previousPage, presenter::nextPage, presenter::retry)
    }
}
