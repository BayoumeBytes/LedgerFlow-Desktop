package org.example.ktckmp.features.payments.presentation.list

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.*
import org.example.ktckmp.app.navigation.Editor
import org.example.ktckmp.core.model.*
import org.example.ktckmp.core.ui.*

@Composable
fun PaymentsScreen(s: DemoState, edit: (Editor) -> Unit, detail: (Editor) -> Unit) {
    val filters = rememberRecordListState()
    val options = listOf("All methods", "Cash", "Bank transfer", "Card")
    RecordListLayout(
        page = "Payments", subtitle = "A clear record of every collection.", filters = filters,
        action = "Record payment", onAction = { edit(Editor("Payment")) },
        options = options,
        dates = true,
    ) {
        val q = filters.search.trim().lowercase()
        val records =
            s.payments
                .filter {
                    q in
                            (it.number +
                                    it.reference +
                                    s.customer(it.customerId).name)
                                .lowercase() &&
                            (filters.filter == 0 || it.method == options[filters.filter]) &&
                            it.date in filters.from..filters.to
                }
                .sortedByDescending { it.id }
        CountLabel(records.size, "Payments")
        DataTable(
            listOf("Payment", "Customer", "Date", "Method", "Amount"),
            records.map {
                listOf(
                    it.number,
                    s.customer(it.customerId).name,
                    it.date,
                    it.method,
                    money(it.amount),
                )
            },
            { detail(Editor("Payment", records[it].id)) },
        )
        InfoRow("Payments received", money(records.sumOf { it.amount }), true)
    }
}
