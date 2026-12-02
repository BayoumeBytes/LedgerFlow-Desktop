package org.bayoumebytes.ledgerflow.app.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.*
import org.bayoumebytes.ledgerflow.app.navigation.Editor
import org.bayoumebytes.ledgerflow.core.model.*
import org.bayoumebytes.ledgerflow.core.ui.*
import org.bayoumebytes.ledgerflow.features.expenses.presentation.list.ExpensesScreen
import org.bayoumebytes.ledgerflow.features.expenses.presentation.list.ExpensesListState
import org.bayoumebytes.ledgerflow.features.expenses.presentation.list.ExpensesViewModel
import org.bayoumebytes.ledgerflow.features.reports.presentation.ReportsScreen
import org.bayoumebytes.ledgerflow.features.reports.presentation.ReportsState
import org.bayoumebytes.ledgerflow.features.reports.presentation.ReportsViewModel

@Composable
fun RecordDestination(page: String, state: DemoState, expensesState: ExpensesListState, expensesVm: ExpensesViewModel, reportsState: ReportsState, reportsVm: ReportsViewModel, createExpense: () -> Unit, online: Boolean, edit: (Editor) -> Unit, detail: (Editor) -> Unit) {
    when (page) {
        "Expenses" -> ExpensesScreen(expensesState, expensesVm, createExpense, online)
        "Reports" -> ReportsScreen(reportsState, reportsVm)
    }
}
