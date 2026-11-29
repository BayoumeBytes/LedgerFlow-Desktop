package org.bayoumebytes.ledgerflow.features.payments.presentation.list

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.model.validDateRange
import org.bayoumebytes.ledgerflow.core.ui.*
import org.bayoumebytes.ledgerflow.core.ui.ApiMoneyFormatting.display
import org.bayoumebytes.ledgerflow.features.payments.presentation.paymentMethodLabel
import org.bayoumebytes.ledgerflow.features.payments.presentation.paymentStatusLabel
import org.bayoumebytes.ledgerflow.features.payments.presentation.receivedOnPage

@Composable
fun PaymentsScreen(state: PaymentsListState, viewModel: PaymentsViewModel, create: () -> Unit, detail: (String) -> Unit) {
    val filters = remember { RecordListState().apply { search = state.query.reference; from = state.query.from; to = state.query.to } }
    LaunchedEffect(filters.search) { if (filters.search != state.query.reference) viewModel.reference(filters.search) }
    RecordListLayout(
        page = "Payments", subtitle = "A clear record of every collection.", filters = filters,
        action = "Record payment", onAction = create, footerLabel = "Payments are recorded on the server. No payment processing or bank connection.",
        filterBar = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(L("Search by payment reference"), color = Muted)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    val methods = listOf("", "CASH", "BANK_TRANSFER", "CARD", "OTHER")
                    val labels = listOf("All methods", "Cash", "Bank transfer", "Card", "Other")
                    SelectField("Method", labels[methods.indexOf(state.query.method).coerceAtLeast(0)], labels, { viewModel.method(methods[it]) }, Modifier.weight(1f))
                    val statuses = listOf("", "POSTED", "REVERSED")
                    SelectField("Status", if (state.query.status.isEmpty()) "All statuses" else paymentStatusLabel(state.query.status), listOf("All statuses", "Posted", "Reversed"), { viewModel.status(statuses[it]) }, Modifier.weight(1f))
                }
                Panel(Modifier.fillMaxWidth()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Field("From · YYYY-MM-DD", filters.from, { filters.from = it }, Modifier.weight(1f))
                        Field("To · YYYY-MM-DD", filters.to, { filters.to = it }, Modifier.weight(1f))
                    }
                    val valid = validDateRange(filters.from, filters.to)
                    ErrorText(if (valid) null else "Enter a valid date range.")
                    OutlinedButton({ viewModel.range(filters.from, filters.to) }, enabled = valid && !state.loading) { Text(L("Apply filters")) }
                }
            }
        },
    ) {
        when {
            state.loading && state.result == null -> CircularProgressIndicator()
            state.error != null -> { ErrorText(state.error); TextButton(viewModel::retry) { Text(L("Retry")) } }
            state.result != null -> {
                val result = state.result
                Text("${result.pagination.total} " + L("Payments"), color = Muted)
                DataTable(
                    listOf("Payment", "Customer", "Date", "Method", "Amount", "Status"),
                    result.data.map { listOf(it.reference?.takeIf { ref -> ref.isNotBlank() } ?: it.id, it.customerName.detailValue(), it.paidAt?.substringBefore('T').detailValue(), paymentMethodLabel(it.paymentMethod), moneyOrMissing(it.amount, it.currency), paymentStatusLabel(it.status)) },
                    { detail(result.data[it].id) }, setOf(5),
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(viewModel::previous, enabled = !state.loading && state.page > 1) { Text(L("Previous")) }
                    Text(L("Page") + " ${state.page} " + L("of") + " ${result.pagination.totalPages.coerceAtLeast(1)}")
                    TextButton(viewModel::next, enabled = !state.loading && result.pagination.hasNextPage && state.page < 100_000) { Text(L("Next")) }
                }
            }
        }
        state.result?.let { result ->
            HorizontalDivider()
            SectionLabel("Payments received on this page")
            for (currency in listOf("USD", "LBP")) {
                val amount = result.receivedOnPage(currency)
                InfoRow(currency, amount?.display(currency) ?: "—", true)
            }
        }
    }
}
