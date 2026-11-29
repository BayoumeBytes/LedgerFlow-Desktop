package org.bayoumebytes.ledgerflow.features.inventory.presentation.adjustment

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.*
import org.bayoumebytes.ledgerflow.core.demo.DemoStore
import org.bayoumebytes.ledgerflow.core.model.*
import org.bayoumebytes.ledgerflow.core.ui.*

@Composable
internal fun ColumnScope.AdjustmentForm(id: Int, s: DemoState, store: DemoStore, done: () -> Unit) {
    var selected by remember { mutableStateOf(if (id == 0) s.products.first().id else id) };
    var quantity by remember { mutableStateOf("") };
    var reason by remember { mutableStateOf("") };
    var error by remember { mutableStateOf<String?>(null) };
    val product = s.products.first { it.id == selected }
    SelectField(
        "Product",
        product.name,
        s.products.map { it.name },
        { selected = s.products[it].id }); InfoRow("Current stock", product.stock.toString()); Field(
        "Quantity change · e.g. 10 or -2",
        quantity,
        { quantity = it }); Field(
        "Adjustment reason",
        reason,
        { reason = it },
        single = false
    ); ErrorText(error); Action("Confirm adjustment",
        {
            val q = quantity.toIntOrNull(); if (q == null || q !in -100000..100000) error =
            "Enter a valid quantity." else {
            error = store.adjust(selected, q, reason); if (error == null) done()
        }
        })
}
