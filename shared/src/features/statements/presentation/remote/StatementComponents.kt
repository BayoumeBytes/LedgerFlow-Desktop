package org.bayoumebytes.ledgerflow.features.statements.presentation.remote

import androidx.compose.material3.MaterialTheme
import org.bayoumebytes.ledgerflow.core.model.validDateRange
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.ui.*
import org.bayoumebytes.ledgerflow.features.statements.data.dto.StatementEntryDto

@Composable
internal fun StatementDateFilters(
    state: CustomerStatementState, applyRange: (String, String) -> Unit, setIncludeVoided: (Boolean) -> Unit,
) {
    var from by rememberSaveable(state.from, state.to) { mutableStateOf(state.from) }
    var to by rememberSaveable(state.from, state.to) { mutableStateOf(state.to) }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Field("From · YYYY-MM-DD", from, { from = it }, Modifier.weight(1f))
        Field("To · YYYY-MM-DD", to, { to = it }, Modifier.weight(1f))
    }
    val valid = validDateRange(from.trim(), to.trim())
    ErrorText(if (valid) null else "Enter a valid date range.")
    OutlinedButton({ applyRange(from.trim(), to.trim()) }, enabled = valid && !state.loading) { Text(L("Apply filters")) }
    FilterChip(
        selected = state.includeVoided,
        onClick = { setIncludeVoided(!state.includeVoided) },
        label = { Text(L("Show voided")) },
    )
}

@Composable
internal fun CustomerStatementContent(
    state: CustomerStatementState, previousPage: () -> Unit, nextPage: () -> Unit, retry: () -> Unit,
    customerAddress: String? = null,
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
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
                Text(customerAddress.detailValue(), style = RecordTextStyle, fontSize = MaterialTheme.typography.bodyMedium.fontSize, color = Muted)
                Text(
                    "${report.period?.from.detailValue()} – ${report.period?.to.detailValue()} · ${report.period?.timezone.detailValue()}",
                    style = LtrRecordTextStyle, color = Muted,
                )
                InfoRow("Opening balance", balanceOrZero(report.summary?.openingBalance, currency), true)
                InfoRow("Total debits", moneyOrMissing(report.summary?.totalDebits, currency))
                InfoRow("Total credits", moneyOrMissing(report.summary?.totalCredits, currency))
                val voided = voidedSourceIds(report.entries)
                DataTable(
                    listOf("Date", "Reference", "Type", "Debit", "Credit", "Running balance"),
                    report.entries.map { entry ->
                        listOf(
                            (entry.date ?: entry.effectiveAt?.substringBefore('T')).detailValue(),
                            (entry.reference?.takeIf { it.isNotBlank() } ?: entry.sourceId).detailValue(),
                            if (entry.isVoidPosting()) L("Invoice voided")
                                else if (entry.sourceId in voided) L(statementEntryTypeLabel(entry.type, entry.reference)) + " · " + L("VOIDED")
                                else L(statementEntryTypeLabel(entry.type, entry.reference)), moneyOrMissing(entry.debit, currency),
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

            else -> Text(L("Select a customer to view their statement."), color = Muted)
        }
    }
}

private fun StatementEntryDto.isVoidPosting() = sourceType == "INVOICE_VOID" || type == "INVOICE_VOID"

/** Invoices whose void posting is on the same page. The server returns no voided flag on the invoice entry itself. */
private fun voidedSourceIds(entries: List<StatementEntryDto>): Set<String> =
    entries.filter { it.isVoidPosting() }.mapNotNull { it.sourceId }.toSet()

internal fun statementEntryTypeLabel(type: String?, reference: String?): String = when {
    type == "PAYMENT" && reference == "Advance payment" -> "Advance payment"
    type == "INVOICE" -> "Invoice"
    type == "PAYMENT" -> "Payment"
    type == "OPENING_BALANCE" -> "Opening balance"
    type == "REVERSAL" -> "Reversal"
    else -> type.detailValue()
}
