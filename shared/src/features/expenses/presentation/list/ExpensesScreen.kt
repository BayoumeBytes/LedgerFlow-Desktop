package org.bayoumebytes.ledgerflow.features.expenses.presentation.list

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.*
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.model.validDateRange
import org.bayoumebytes.ledgerflow.core.ui.*

@Composable
fun ExpensesScreen(
    state: ExpensesListState,
    viewModel: ExpensesViewModel,
    create: () -> Unit,
    online: Boolean,
) {
    val filters = rememberRecordListState()
    var category by remember(state.category) { mutableStateOf(state.category) }
    var method by remember(state.method) { mutableStateOf(state.method) }
    val methods = listOf("", "CASH", "BANK_TRANSFER", "CARD", "OTHER")
    val methodLabels = listOf("All methods", "Cash", "Bank transfer", "Card", "Other")
    LaunchedEffect(Unit) {
        filters.from = state.from
        filters.to = state.to
    }
    RecordListLayout(
        page = "Expenses",
        subtitle = "Keep everyday business costs in view.",
        filters = filters,
        action = "Add expense",
        onAction = create,
        actionEnabled = online,
        filterBar = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SelectField(
                    "Payment method",
                    methodLabels[methods.indexOf(method).coerceAtLeast(0)],
                    methodLabels,
                    { index -> method = methods[index] },
                )
                Field("Category", category, { category = it })
                Panel(Modifier.fillMaxWidth()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Field("From · YYYY-MM-DD", filters.from, { filters.from = it }, Modifier.weight(1f))
                        Field("To · YYYY-MM-DD", filters.to, { filters.to = it }, Modifier.weight(1f))
                    }
                    val valid = validDateRange(filters.from, filters.to)
                    ErrorText(if (valid) null else "Enter a valid date range.")
                    OutlinedButton(
                        onClick = { viewModel.applyFilters(filters.from, filters.to, method, category.trim()) },
                        enabled = valid && !state.loading,
                    ) { Text(L("Apply filters")) }
                }
            }
        },
        footerLabel = "Expenses are loaded from your company account. A connection is required to add an expense.",
    ) {
        val result = state.result
        val search = filters.search.trim().lowercase()
        val records = result?.data.orEmpty().filter { expense ->
            search.isBlank() || listOfNotNull(expense.reference, expense.category, expense.notes)
                .any { search in it.lowercase() }
        }
        when {
            result?.data?.isEmpty() == true -> {
                if (state.error != null) ErrorText(state.error)
                Text(
                    L("No expenses recorded"),
                    Modifier.fillMaxWidth().padding(vertical = 36.dp),
                    color = Muted,
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
            state.loading && result == null -> CircularProgressIndicator()
            state.error != null && result == null -> {
                ErrorText(state.error)
                TextButton(viewModel::retry) { Text(L("Retry")) }
            }
            result != null -> {
                if (state.error != null) ErrorText(state.error)
                CountLabel(result.pagination.total.toInt(), "Expenses")
                if (records.isEmpty()) {
                    Text(L("No expenses match your search."), color = Muted)
                }
                DataTable(
                    listOf("Reference", "Category", "Date", "Method", "Amount"),
                    records.map { expense ->
                        listOf(
                            expense.reference?.takeIf { it.isNotBlank() } ?: expense.id,
                            expense.category.orEmpty(),
                            expense.date.orEmpty(),
                            expenseMethodLabel(expense.paymentMethod),
                            moneyOrMissing(expense.amount, expense.currency),
                        )
                    },
                    onRow = null,
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(viewModel::previous, enabled = !state.loading && state.page > 1) {
                        Text(L("Previous"))
                    }
                    Text(L("Page") + " ${state.page} " + L("of") + " ${result.pagination.totalPages.coerceAtLeast(1)}")
                    TextButton(
                        viewModel::next,
                        enabled = !state.loading && result.pagination.hasNextPage && state.page < 100_000,
                    ) { Text(L("Next")) }
                }
            }
            else -> ErrorText("Could not load expenses.")
        }
    }
}

private fun expenseMethodLabel(method: String?): String = when (method) {
    "CASH" -> "Cash"
    "BANK_TRANSFER" -> "Bank transfer"
    "CARD" -> "Card"
    "OTHER" -> "Other"
    else -> method ?: "—"
}
