package org.bayoumebytes.ledgerflow.features.inventory.presentation.list

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.ui.*
import org.bayoumebytes.ledgerflow.features.products.data.dto.ProductListItemDto
import org.bayoumebytes.ledgerflow.features.inventory.presentation.stockStatus

@Composable
fun InventoryScreen(
    state: InventoryListState, search: (String) -> Unit, filter: (Int) -> Unit,
    adjust: () -> Unit, detail: (ProductListItemDto) -> Unit,
    previous: () -> Unit, next: () -> Unit, retry: () -> Unit,
) {
    val filters = remember { RecordListState().apply { this.search = state.search; this.filter = state.filter } }
    LaunchedEffect(filters.search) { search(filters.search) }
    LaunchedEffect(filters.filter) { filter(filters.filter) }
    RecordListLayout(
        page = "Inventory", subtitle = "Know what’s on hand and what needs attention.", filters = filters,
        action = "Adjust stock", onAction = adjust,
        options = listOf("All products", "Low stock", "Archived"),
        footerLabel = "Inventory is loaded from the server in pages. Search matches loaded products by name and SKU.",
    ) {
        when {
            state.loading -> CircularProgressIndicator()
            state.error != null -> { ErrorText(state.error); TextButton(retry) { Text(L("Retry")) } }
            else -> {
                CountLabel(state.filtered.size, "Products")
                val rows = state.rows
                DataTable(
                    listOf("Product", "SKU", "Stock on hand", "Threshold", "Status"),
                    rows.map { product ->
                        listOf(
                            product.name,
                            product.sku.detailValue(),
                            "${product.quantity} · ${product.unit}",
                            product.lowStockThreshold?.toString() ?: "—",
                            stockStatus(product.isActive, product.tracksStock, product.quantity, product.isLowStock),
                        )
                    },
                    { detail(rows[it]) }, setOf(4),
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(previous, enabled = state.page > 1) { Text(L("Previous")) }
                    Text(L("Page") + " ${state.page} " + L("of") + " ${state.totalPages}")
                    TextButton(
                        next,
                        enabled = state.page < state.totalPages || state.canLoadMore,
                    ) {
                        Text(L(if (state.page < state.totalPages) "Next" else "Load more products"))
                    }
                }
            }
        }
    }
}
