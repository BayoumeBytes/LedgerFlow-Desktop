package org.example.ktckmp.features.inventory.presentation.list

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.*
import org.example.ktckmp.app.navigation.Editor
import org.example.ktckmp.core.model.*
import org.example.ktckmp.core.ui.*

@Composable
fun InventoryScreen(s: DemoState, edit: (Editor) -> Unit, detail: (Editor) -> Unit) {
    val filters = rememberRecordListState()
    val options = listOf("All products", "Low stock", "Archived")
    RecordListLayout(
        page = "Inventory", subtitle = "Know what’s on hand and what needs attention.", filters = filters,
        action = "Adjust stock", onAction = { edit(Editor("Adjustment")) },
        options = options,
    ) {
        val q = filters.search.trim().lowercase()
        val records =
            s.products.filter {
                q in (it.name + it.sku).lowercase() &&
                        when (filters.filter) {
                            1 -> it.stock <= it.threshold && it.active
                            2 -> !it.active
                            else -> true
                        }
            }
        CountLabel(records.size, "Products")
        DataTable(
            listOf("Product", "SKU", "Stock on hand", "Threshold", "Status"),
            records.map {
                listOf(
                    it.name,
                    it.sku,
                    "${it.stock} · ${it.unit}",
                    it.threshold.toString(),
                    if (!it.active) "Archived"
                    else if (it.stock <= it.threshold) "Low stock"
                    else "In stock",
                )
            },
            { detail(Editor("Product", records[it].id)) },
            setOf(4),
        )
    }
}
