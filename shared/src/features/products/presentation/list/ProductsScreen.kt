package org.bayoumebytes.ledgerflow.features.products.presentation.list

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.ui.*
import org.bayoumebytes.ledgerflow.core.ui.ApiMoneyFormatting.display
import org.bayoumebytes.ledgerflow.features.products.data.dto.ProductListItemDto

@Composable
fun ProductsScreen(
    state: ProductsListState, search: (String) -> Unit, category: (String?) -> Unit,
    add: () -> Unit, detail: (ProductListItemDto) -> Unit,
    previous: () -> Unit, next: () -> Unit, retry: () -> Unit,
) {
    val filters = remember { RecordListState().apply { this.search = state.search } }
    LaunchedEffect(filters.search) { search(filters.search) }
    RecordListLayout(
        page = "Products", subtitle = "Your catalogue, thoughtfully organised.", filters = filters,
        action = "Add product", onAction = add,
        footerLabel = "Products are loaded and saved on the server. Search matches name and SKU locally.",
        filterBar = {
            val options = listOf("All categories") + state.categories
            SelectField("Category", state.category ?: "All categories", options, { category(if (it == 0) null else options[it]) })
        },
    ) {
        when {
            state.loading -> CircularProgressIndicator()
            state.error != null -> { ErrorText(state.error); TextButton(retry) { Text(L("Retry")) } }
            else -> {
                CountLabel(state.filtered.size, "Products")
                val rows = state.rows
                DataTable(
                    listOf("Product", "SKU / category", "Selling price", "Cost", "Status"),
                    rows.map { listOf(
                        it.name, it.sku.detailValue() + " · " + it.category.detailValue(),
                        it.unitPrice.display(it.currency), it.costPrice?.display(it.currency) ?: "—",
                        if (it.isActive) "Active" else "Archived",
                    ) }, { detail(rows[it]) }, setOf(4),
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(previous, enabled = state.page > 1) { Text(L("Previous")) }
                    Text(L("Page") + " ${state.page} " + L("of") + " ${state.totalPages}")
                    TextButton(
                        next,
                        enabled = !state.loading && state.error == null && (state.page < state.totalPages || state.canLoadMore),
                    ) {
                        Text(L(if (state.page < state.totalPages) "Next" else "Load more products"))
                    }
                }
            }
        }
    }
}
