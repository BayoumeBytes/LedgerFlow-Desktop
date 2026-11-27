package org.example.ktckmp.features.statements.presentation.remote

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.example.ktckmp.app.L
import org.example.ktckmp.core.network.ApiClient
import org.example.ktckmp.core.network.ApiConfig
import org.example.ktckmp.core.ui.*
import org.example.ktckmp.features.statements.data.StatementRepository

@Composable
fun CustomerStatementRoute(customerId: String, close: () -> Unit) {
    val scope = rememberCoroutineScope()
    val presenter = remember(customerId, scope) {
        CustomerStatementPresenter(StatementRepository(ApiClient.httpClient, ApiConfig.BASE_URL), customerId, scope)
    }
    val state by presenter.state.collectAsStateWithLifecycle()
    LaunchedEffect(presenter) { presenter.retry() }
    DisposableEffect(presenter) { onDispose { presenter.cancel() } }
    CustomerStatementDialog(state, presenter::applyRange, presenter::previousPage, presenter::nextPage, presenter::retry, close)
}

@Composable
private fun CustomerStatementDialog(
    state: CustomerStatementState, applyRange: (String, String) -> Unit,
    previousPage: () -> Unit, nextPage: () -> Unit, retry: () -> Unit, close: () -> Unit,
) {
    var from by remember { mutableStateOf(state.from) }
    var to by remember { mutableStateOf(state.to) }
    FormDialog("Account statement · كشف حساب", close) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Field("From · YYYY-MM-DD", from, { from = it }, Modifier.weight(1f))
            Field("To · YYYY-MM-DD", to, { to = it }, Modifier.weight(1f))
        }
        val valid = validStatementRange(from.trim(), to.trim())
        ErrorText(if (valid) null else "Enter a valid date range.")
        OutlinedButton({ applyRange(from.trim(), to.trim()) }, enabled = valid && !state.loading) { Text(L("Apply filters")) }
        when {
            state.loading -> CircularProgressIndicator()
            state.error != null -> {
                ErrorText(state.error)
                TextButton(retry) { Text(L("Retry")) }
            }
            state.report != null -> {
                val report = state.report
                val currency = report.accountingCurrency
                Text(L(report.customer?.name.detailValue()), style = MaterialTheme.typography.titleLarge.merge(RecordTextStyle))
                Text(
                    "${report.period?.from.detailValue()} – ${report.period?.to.detailValue()} · ${report.period?.timezone.detailValue()}",
                    style = LtrRecordTextStyle, color = Muted,
                )
                InfoRow("Opening balance", balanceOrZero(report.summary?.openingBalance, currency), true)
                InfoRow("Total debits", moneyOrMissing(report.summary?.totalDebits, currency))
                InfoRow("Total credits", moneyOrMissing(report.summary?.totalCredits, currency))
                DataTable(
                    listOf("Date", "Reference", "Type", "Debit", "Credit", "Running balance"),
                    report.entries.map { entry ->
                        listOf(
                            (entry.date ?: entry.effectiveAt?.substringBefore('T')).detailValue(),
                            (entry.reference?.takeIf { it.isNotBlank() } ?: entry.sourceId).detailValue(),
                            when (entry.type) {
                                "INVOICE" -> "Invoice"
                                "PAYMENT" -> "Payment"
                                "OPENING_BALANCE" -> "Opening balance"
                                "REVERSAL" -> "Reversal"
                                else -> entry.type.detailValue()
                            }, moneyOrMissing(entry.debit, currency),
                            moneyOrMissing(entry.credit, currency), balanceOrZero(entry.balance, currency),
                        )
                    }, null,
                )
                InfoRow("Closing balance", balanceOrZero(report.summary?.closingBalance, currency), true)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(previousPage, enabled = state.page > 1) { Text(L("Previous")) }
                    Text(L("Page") + " ${state.page} " + L("of") + " ${report.pagination?.totalPages?.coerceAtLeast(1) ?: MissingFieldValue}")
                    TextButton(nextPage, enabled = report.pagination?.hasNextPage == true && state.page < 100_000) { Text(L("Next")) }
                }
            }
        }
    }
}
