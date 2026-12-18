package org.bayoumebytes.ledgerflow.features.products.presentation.stock

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.ui.*
import org.bayoumebytes.ledgerflow.features.products.data.dto.ProductListItemDto
import org.bayoumebytes.ledgerflow.features.inventory.presentation.colorLabel

@Composable
fun StockAttentionSection(
    state: StockAttentionState,
    retry: () -> Unit,
    viewInventory: () -> Unit,
    onProductClick: (ProductListItemDto) -> Unit,
) {
    Panel(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                L("Stock needs attention"),
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                modifier = Modifier.weight(1f),
            )
            TextButton(viewInventory) { Text(L("View inventory"), fontSize = 11.sp) }
        }
        when {
            state.loading -> CircularProgressIndicator()
            state.error != null -> {
                Text(L(state.error), color = MaterialTheme.colorScheme.error)
                TextButton(retry) { Text(L("Retry")) }
            }
            state.products.isEmpty() -> Text(L("No low-stock products."), color = Muted)
            else -> {
                ErrorText(state.colorError)
                val rows = state.rows
                val colored = rows.any { it.second != null }
                DataTable(
                    headers = listOfNotNull("Product", "SKU", "Color".takeIf { colored }, "Available", "Status"),
                    rows = rows.map { (product, variant) ->
                        val quantity = variant?.quantity ?: product.quantity
                        listOfNotNull(
                            product.name, variant?.variant?.sku ?: product.sku ?: "—",
                            (variant?.colorLabel() ?: "—").takeIf { colored },
                            "$quantity ${product.unit}", if (quantity.isNegative) "Negative stock" else "Low stock",
                        )
                    },
                    onRow = { onProductClick(rows[it].first) },
                    badges = setOf(if (colored) 4 else 3),
                )
            }
        }
    }
}
