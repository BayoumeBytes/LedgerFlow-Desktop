package org.example.ktckmp.app.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.*
import org.example.ktckmp.app.navigation.Editor
import org.example.ktckmp.core.model.*
import org.example.ktckmp.core.ui.*
import org.example.ktckmp.features.customers.presentation.list.CustomersScreen
import org.example.ktckmp.features.products.presentation.list.ProductsScreen
import org.example.ktckmp.features.inventory.presentation.list.InventoryScreen
import org.example.ktckmp.features.invoices.presentation.list.InvoicesScreen
import org.example.ktckmp.features.payments.presentation.list.PaymentsScreen
import org.example.ktckmp.features.expenses.presentation.list.ExpensesScreen
import org.example.ktckmp.features.statements.presentation.StatementsScreen
import org.example.ktckmp.features.reports.presentation.ReportsScreen

@Composable
fun RecordDestination(page: String, state: DemoState, edit: (Editor) -> Unit, detail: (Editor) -> Unit) {
    when (page) {
        "Customers" -> CustomersScreen(state, edit, detail)
        "Products" -> ProductsScreen(state, edit, detail)
        "Inventory" -> InventoryScreen(state, edit, detail)
        "Invoices" -> InvoicesScreen(state, edit, detail)
        "Payments" -> PaymentsScreen(state, edit, detail)
        "Expenses" -> ExpensesScreen(state, edit, detail)
        "Statements" -> StatementsScreen(state)
        "Reports" -> ReportsScreen(state)
    }
}
