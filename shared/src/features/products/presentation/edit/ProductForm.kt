package org.bayoumebytes.ledgerflow.features.products.presentation.edit

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.*
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.model.*
import org.bayoumebytes.ledgerflow.core.ui.*

@Composable
internal fun ColumnScope.ProductForm(product: Product?, s: DemoState, save: (Product) -> Unit) {
    var name by remember { mutableStateOf(product?.name ?: "") };
    var sku by remember { mutableStateOf(product?.sku ?: "") };
    var category by remember { mutableStateOf(product?.category ?: "Stationery") };
    var unit by remember { mutableStateOf(product?.unit ?: "piece") };
    var price by remember { mutableStateOf(moneyInput(product?.price ?: 0)) };
    var cost by remember { mutableStateOf(moneyInput(product?.cost ?: 0)) };
    var threshold by remember { mutableStateOf((product?.threshold ?: 8).toString()) };
    var active by remember { mutableStateOf(product?.active ?: true) };
    var error by remember { mutableStateOf<String?>(null) }
    Field("Product name", name, { name = it }); Field("SKU", sku, { sku = it }); Field(
        "Category",
        category,
        { category = it }); Field(
        "Unit",
        unit,
        { unit = it }); Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Field(
            "Selling price · USD",
            price,
            { price = it },
            Modifier.weight(1f)
        ); Field("Cost · USD", cost, { cost = it }, Modifier.weight(1f))
    }; Field(
        "Low-stock threshold",
        threshold,
        { threshold = it }); Row(verticalAlignment = Alignment.CenterVertically) {
        Switch(active,
            { active = it }); Text(L(if (active) "Active" else "Archived"), Modifier.padding(start = 12.dp))
    }; Text(
        L("Stock is changed through adjustments. Historical invoice prices and descriptions remain unchanged."),
        fontSize = 11.sp,
        color = Muted
    ); ErrorText(error)
    Action("Save product", {
        val p = parseMoney(price);
        val c = parseMoney(cost);
        val t =
            threshold.toIntOrNull(); if (name.isBlank() || sku.isBlank() || category.isBlank() || unit.isBlank() || p == null || c == null || t == null || t !in 0..100000 || s.products.any {
            it.id != product?.id && it.sku.equals(
                sku,
                true
            )
        }) error = "Check required fields, unique SKU and valid amounts." else save(
        Product(
            product?.id ?: 0,
            name.trim(),
            sku.trim(),
            category.trim(),
            unit.trim(),
            p,
            c,
            product?.stock ?: 0,
            t,
            active
        )
    )
    })
}
