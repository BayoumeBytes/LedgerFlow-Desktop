package org.example.ktckmp.features.products.presentation.detail

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import org.example.ktckmp.core.ui.*
import org.example.ktckmp.core.ui.ApiMoneyFormatting.display
import org.example.ktckmp.features.products.data.dto.ProductListItemDto

/** Read-only server summary. Keep remote UUIDs out of the demo store's editing flows. */
@Composable
fun ServerProductDetailDialog(product: ProductListItemDto, close: () -> Unit) {
    FormDialog("Product details", close) {
        Badge(if (product.isLowStock) "Low stock" else "In stock")
        Text(product.name, style = RecordTextStyle, fontWeight = FontWeight.SemiBold, fontSize = 20.sp)
        InfoRow("SKU", product.sku ?: "—")
        InfoRow("Category", product.category ?: "—")
        InfoRow("Unit", product.unit)
        InfoRow("Selling price", product.unitPrice.display(product.currency))
        InfoRow("Cost", product.costPrice?.display(product.currency) ?: "—")
        InfoRow("Stock on hand", product.quantity.toString(), true)
        InfoRow("Low-stock threshold", product.lowStockThreshold?.toString() ?: "—")
        product.description?.takeIf { it.isNotBlank() }?.let { InfoRow("Description", it) }
    }
}
