package org.bayoumebytes.ledgerflow.features.products.presentation.detail

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import org.bayoumebytes.ledgerflow.app.navigation.Editor
import org.bayoumebytes.ledgerflow.core.model.*
import org.bayoumebytes.ledgerflow.core.ui.*

@Composable
internal fun ColumnScope.ProductDetail(editor: Editor, s: DemoState, edit: (Editor) -> Unit) {
    s.products
        .firstOrNull { it.id == editor.id }
        ?.let { p ->
            Badge(if (p.active) "Active" else "Archived")
            Text(
                p.name,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            InfoRow("SKU", p.sku)
            InfoRow("Category", p.category)
            InfoRow("Unit", p.unit)
            InfoRow("Selling price", money(p.price))
            InfoRow("Cost", money(p.cost))
            InfoRow("Stock on hand", p.stock.toString(), true)
            InfoRow("Low-stock threshold", p.threshold.toString())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Action("Edit product", { edit(Editor("Product", p.id)) }, false)
                Action("Adjust stock", { edit(Editor("Adjustment", p.id)) })
            }
            SectionLabel("Stock movement history")
            val moves =
                s.movements.filter { it.productId == p.id }.sortedByDescending { it.id }
            DataTable(
                listOf("Date", "Quantity", "Type", "Reference"),
                moves.map {
                    listOf(
                        it.date,
                        if (it.quantity > 0) "+${it.quantity}"
                        else it.quantity.toString(),
                        it.type,
                        it.reference,
                    )
                },
                {},
            )
        }
}
