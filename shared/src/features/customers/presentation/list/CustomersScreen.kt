package org.example.ktckmp.features.customers.presentation.list

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.*
import org.example.ktckmp.app.navigation.Editor
import org.example.ktckmp.core.model.*
import org.example.ktckmp.core.ui.*

@Composable
fun CustomersScreen(s: DemoState, edit: (Editor) -> Unit, detail: (Editor) -> Unit) {
    val filters = rememberRecordListState()
    val options = emptyList<String>()
    RecordListLayout(
        page = "Customers", subtitle = "Good relationships start with a clear picture.", filters = filters,
        action = "Add customer", onAction = { edit(Editor("Customer")) },
        options = options,
    ) {
        val q = filters.search.trim().lowercase()
        val records =
            s.customers.filter {
                q in (it.name + it.email + it.phone).lowercase()
            }
        CountLabel(records.size, "Customers")
        DataTable(
            listOf("Customer", "Contact", "Location", "Current balance"),
            records.map {
                listOf(it.name, it.email, it.address, money(s.balance(it.id)))
            },
            { detail(Editor("Customer", records[it].id)) },
        )
    }
}
