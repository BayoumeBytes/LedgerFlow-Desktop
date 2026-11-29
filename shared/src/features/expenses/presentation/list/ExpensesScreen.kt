package org.bayoumebytes.ledgerflow.features.expenses.presentation.list

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.*
import org.bayoumebytes.ledgerflow.app.navigation.Editor
import org.bayoumebytes.ledgerflow.core.model.*
import org.bayoumebytes.ledgerflow.core.ui.*

@Composable
fun ExpensesScreen(s: DemoState, edit: (Editor) -> Unit, detail: (Editor) -> Unit) {
    val filters = rememberRecordListState()
    val options = listOf("All methods", "Cash", "Bank transfer", "Card")
    RecordListLayout(
        page = "Expenses", subtitle = "Keep everyday business costs in view.", filters = filters,
        action = "Add expense", onAction = { edit(Editor("Expense")) },
        options = options,
        actionEnabled = s.role != DemoRole.Salesperson,
        dates = true,
    ) {
        val q = filters.search.trim().lowercase()
        val records =
            s.expenses
                .filter {
                    q in (it.category + it.notes + it.reference).lowercase() &&
                            (filters.filter == 0 || it.method == options[filters.filter]) &&
                            it.date in filters.from..filters.to
                }
                .sortedByDescending { it.date }
        CountLabel(records.size, "Expenses")
        DataTable(
            listOf("Reference", "Category", "Date", "Method", "Amount"),
            records.map {
                listOf(
                    it.reference,
                    it.category,
                    it.date,
                    it.method,
                    money(it.amount),
                )
            },
            { edit(Editor("Expense", records[it].id)) },
        )
        InfoRow("Expenses", money(records.sumOf { it.amount }), true)
    }
}
