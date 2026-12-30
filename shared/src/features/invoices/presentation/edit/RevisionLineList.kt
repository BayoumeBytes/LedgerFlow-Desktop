package org.bayoumebytes.ledgerflow.features.invoices.presentation.edit

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.ui.*
import org.bayoumebytes.ledgerflow.core.ui.ApiMoneyFormatting.display

/** The lines of a revision, laid out like a new invoice: one panel per product, one per manual line. */
@Composable
internal fun RevisionLineList(
    lines: List<DraftLine>,
    currency: String,
    locked: Boolean,
    change: (List<DraftLine>) -> Unit,
    addRow: (DraftLine) -> Unit,
    pickCatalog: (DraftLine) -> Unit,
    catalogPicker: @Composable (DraftLine) -> Unit,
) {
    var collapsed by remember { mutableStateOf(setOf<String>()) }
    fun edit(line: DraftLine, edited: (ServerInvoiceLine) -> ServerInvoiceLine) {
        change(lines.map { if (it.id == line.id) it.apply(edited(it.asFormLine(currency))) else it })
    }
    fun remove(ids: List<String>) = change(lines.filterNot { it.id in ids })

    lines.groupBy { it.body.text("productId").ifEmpty { "line#${it.id}" } }.forEach { (group, rows) ->
        key(group) {
            val first = rows.first()
            val productId = first.body.text("productId")
            if (productId.isEmpty()) {
                NewItemPanel(
                    first.asFormLine(currency), locked,
                    change = { edit(first, it) },
                    switchToCatalog = { pickCatalog(first) },
                    remove = { remove(listOf(first.id)) },
                    isNew = first.body.text(NEW_LINE) == "true",
                )
                catalogPicker(first)
            } else Panel(Modifier.fillMaxWidth()) {
                val open = group !in collapsed
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton({ collapsed = if (open) collapsed + group else collapsed - group }) { Text(if (open) "▴" else "▾") }
                    Column(Modifier.weight(1f)) {
                        Text(first.body.text("description").ifBlank { first.body.text(LINE_LABEL, productId) }, style = RecordTextStyle)
                        Text(first.body.text("unitPrice").display(currency) + if (rows.size > 1) " · ${rows.size} ${L("rows")}" else "", color = Muted)
                    }
                    TextButton({ remove(rows.map { it.id }) }, enabled = !locked) { Text(L("Remove")) }
                }
                if (open) {
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    rows.forEach { line ->
                        key(line.id) {
                            InvoiceLineRow(line.asFormLine(currency), rows.size > 1, locked,
                                change = { edit(line, it) },
                                remove = { remove(listOf(line.id)) })
                        }
                    }
                    TextButton({ addRow(rows.last()) }, enabled = !locked && lines.size < 100) { Text("+ " + L("Add")) }
                }
            }
        }
    }
}

/** The new-invoice inputs edit a [ServerInvoiceLine]; a revision always sends the price shown in its field. */
private fun DraftLine.asFormLine(currency: String): ServerInvoiceLine {
    val productId = body.text("productId")
    return ServerInvoiceLine(
        productId = productId,
        name = body.text("description"),
        unitPrice = "",
        currency = currency,
        quantity = body.text("quantity"),
        colorCode = body.text("colorCode"),
        colorName = body.text("colorName"),
        hex = body.text("hex"),
        savedColor = savedColor,
        key = id,
        customPrice = body.text("unitPrice"),
        newItem = productId.isEmpty(),
        unit = body.text("unit", DEFAULT_NEW_ITEM_UNIT),
    )
}

private fun DraftLine.apply(edited: ServerInvoiceLine): DraftLine {
    val fields = buildMap {
        put("quantity", edited.quantity)
        put("unitPrice", edited.customPrice)
        if (edited.productId.isEmpty()) {
            put("description", edited.name)
            // The default unit is only shown; editing another field must not write it onto an invoiced line.
            if (edited.unit != body.text("unit", DEFAULT_NEW_ITEM_UNIT)) put("unit", edited.unit)
        } else {
            put("colorCode", edited.colorCode)
            put("colorName", edited.colorName)
            put("hex", edited.hex)
        }
    }
    return copy(body = JsonObject(body + fields.mapValues { JsonPrimitive(it.value) }), savedColor = edited.savedColor)
}
