package org.bayoumebytes.ledgerflow.features.products.presentation.stock

import androidx.compose.material3.MaterialTheme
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
                fontSize = MaterialTheme.typography.titleMedium.fontSize,
                modifier = Modifier.weight(1f),
            )
            TextButton(viewInventory) { Text(L("View inventory"), fontSize = MaterialTheme.typography.bodySmall.fontSize) }
        }
        when {
            state.loading -> CircularProgressIndicator()
            state.error != null -> {
                Text(L(state.error), color = MaterialTheme.colorScheme.error)
                TextButton(retry) { Text(L("Retry")) }
            }
            state.products.isEmpty() -> Text(L("No low-stock products."), color = Muted)
            else -> {
                DataTable(
                    headers = listOf("Product", "SKU", "Available", "Status"),
                    rows = state.products.map { product ->
                        listOf(
                            product.name, product.sku ?: "—", "${product.quantity} ${product.unit}",
                            if (product.quantity.isNegative) "Negative stock" else "Low stock",
                        )
                    },
                    onRow = { onProductClick(state.products[it]) },
                    badges = setOf(3),
                )
            }
        }
    }
}
