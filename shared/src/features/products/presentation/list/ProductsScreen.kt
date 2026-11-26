package org.example.ktckmp.features.products.presentation.list

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.*
import org.example.ktckmp.app.navigation.Editor
import org.example.ktckmp.core.model.*
import org.example.ktckmp.core.ui.*

@Composable
fun ProductsScreen(s: DemoState, edit: (Editor) -> Unit, detail: (Editor) -> Unit) {
    val filters = rememberRecordListState()
    val options = listOf("All categories") + s.products.map { it.category }.distinct()
    RecordListLayout(
        page = "Products", subtitle = "Your catalogue, thoughtfully organised.", filters = filters,
        action = "Add product", onAction = { edit(Editor("Product")) },
        options = options,
    ) {
        val q = filters.search.trim().lowercase()
        val records =
            s.products.filter {
                q in (it.name + it.sku).lowercase() &&
                        (filters.filter == 0 || it.category == options[filters.filter])
            }
        CountLabel(records.size, "Products")
        DataTable(
            listOf(
                "Product",
                "SKU / category",
                "Selling price",
                "Cost",
                "Status",
            ),
            records.map {
                listOf(
                    it.name,
                    it.sku + " · " + it.category,
                    money(it.price),
                    money(it.cost),
                    if (it.active) "Active" else "Archived",
                )
            },
            { detail(Editor("Product", records[it].id)) },
            setOf(4),
        )
    }
}
