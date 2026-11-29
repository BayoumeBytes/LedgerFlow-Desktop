package org.bayoumebytes.ledgerflow.features.invoices.presentation.edit

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import org.bayoumebytes.ledgerflow.app.navigation.Editor
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.demo.DemoStore
import org.bayoumebytes.ledgerflow.core.model.*
import org.bayoumebytes.ledgerflow.core.ui.*
import org.bayoumebytes.ledgerflow.features.invoices.presentation.edit.LineDraft

@Composable
fun ColumnScope.InvoiceForm(editor: Editor, s: DemoState, store: DemoStore, done: () -> Unit) {
    val original = s.invoices.firstOrNull { it.id == editor.id }
    var customerId by remember {
        mutableStateOf(original?.customerId ?: editor.customerId.takeIf { it != 0 } ?: s.customers.first().id)
    }
    var lines by remember {
        mutableStateOf(original?.lines?.mapIndexed { i, l ->
            LineDraft(
                i,
                l.productId,
                l.description,
                l.quantity.toString(),
                moneyInput(l.price)
            )
        } ?: emptyList())
    }
    var nextKey by remember { mutableStateOf(lines.size) }
    var issued by remember { mutableStateOf(original?.issued ?: DemoDate.Today) };
    var due by remember { mutableStateOf(original?.due ?: "2026-12-18") };
    var discount by remember { mutableStateOf((original?.discount ?: 0).toString()) };
    var tax by remember { mutableStateOf((original?.tax ?: 0).toString()) };
    var notes by remember { mutableStateOf(original?.notes ?: "") };
    var terms by remember { mutableStateOf(original?.terms ?: "Net 30") };
    var error by remember { mutableStateOf<String?>(null) };
    var submitted by remember { mutableStateOf(false) }
    val active = s.products.filter { it.active }
    Text(L("Drafts do not affect stock or balances. Posting applies changes locally."), fontSize = 11.sp, color = Muted)
    SelectField(
        "Customer",
        s.customer(customerId).name,
        s.customers.map { it.name },
        { customerId = s.customers[it].id })
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Field(
            "Issue date · YYYY-MM-DD",
            issued,
            { issued = it },
            Modifier.weight(1f)
        ); Field("Due date · YYYY-MM-DD", due, { due = it }, Modifier.weight(1f))
    }
    SectionLabel("Invoice items")
    SelectField(
        "Add product",
        "Select a product to add",
        active.map { it.name + " · " + money(it.price) },
        { index ->
            val p = active[index]; lines = lines + LineDraft(nextKey++, p.id, p.name, "1", moneyInput(p.price))
        })
    lines.forEach { line ->
        key(line.key) {
            Panel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        line.description,
                        Modifier.weight(1f),
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp
                    ); TextButton({ lines = lines.filter { it.key != line.key } }) {
                    Text(
                        L("Remove"),
                        fontSize = 11.sp
                    )
                }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Field(
                        "Quantity",
                        line.quantity,
                        { v -> lines = lines.map { if (it.key == line.key) it.copy(quantity = v) else it } },
                        Modifier.weight(1f)
                    ); Field(
                    "Unit price · USD",
                    line.price,
                    { v -> lines = lines.map { if (it.key == line.key) it.copy(price = v) else it } },
                    Modifier.weight(1f)
                )
                }; InfoRow(
                "Line total",
                money((line.quantity.toIntOrNull()?.coerceIn(0, 10000) ?: 0) * (parseMoney(line.price) ?: 0))
            )
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Field(
            "Invoice discount · %",
            discount,
            { discount = it },
            Modifier.weight(1f)
        ); Field("Tax · %", tax, { tax = it }, Modifier.weight(1f))
    }
    val validLines = lines.mapNotNull { l ->
        val q = l.quantity.toIntOrNull();
        val p = parseMoney(l.price); if (q != null && q in 1..10000 && p != null) InvoiceLine(
        l.productId,
        l.description,
        q,
        p
    ) else null
    }
    val preview = Invoice(
        original?.id ?: 0,
        customerId,
        validLines,
        issued,
        due,
        discount.toIntOrNull()?.coerceIn(0, 100) ?: 0,
        tax.toIntOrNull()?.coerceIn(0, 100) ?: 0,
        notes,
        terms
    )
    Panel {
        InfoRow("Subtotal", money(preview.subtotal)); InfoRow(
        "Discount",
        money(preview.discountAmount)
    ); InfoRow("Tax", money(preview.taxAmount)); HorizontalDivider(); InfoRow(
        "Invoice total",
        money(preview.total),
        true
    )
    }
    Field("Payment terms", terms, { terms = it }); Field("Notes", notes, { notes = it }, single = false); ErrorText(
        error
    )
    fun submit(post: Boolean) {
        if (submitted) return; if (validLines.size != lines.size || lines.isEmpty() || discount.toIntOrNull() !in 0..100 || tax.toIntOrNull() !in 0..100) {
            error = "Check invoice lines, discount and tax."; return
        }; submitted = true; error = store.saveInvoice(preview, post); if (error == null) done() else submitted = false
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Action(
            "Save draft",
            { submit(false) },
            primary = false,
            enabled = !submitted
        ); Action("Post invoice", { submit(true) }, enabled = !submitted)
    }
    Text(
        L("USD only. Discount is applied before tax; percentages round half up to one cent."),
        fontSize = 10.sp,
        color = Muted
    )
}
