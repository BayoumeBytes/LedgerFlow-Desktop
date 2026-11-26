package org.example.ktckmp.features.invoices

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import org.example.ktckmp.Editor
import org.example.ktckmp.app.L
import org.example.ktckmp.core.demo.DemoStore
import org.example.ktckmp.core.model.*
import org.example.ktckmp.core.ui.*

data class LineDraft(val key: Int, val productId: Int, val description: String, val quantity: String, val price: String)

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

@Composable
fun ColumnScope.PaymentForm(editor: Editor, s: DemoState, store: DemoStore, done: () -> Unit) {
    val candidates = s.invoices.filter { s.remaining(it) > 0 }
    var customerId by remember {
        mutableStateOf(
            editor.customerId.takeIf { it != 0 } ?: candidates.firstOrNull { it.id == editor.id }?.customerId
            ?: candidates.firstOrNull()?.customerId ?: 1
        )
    }
    var invoiceId by remember {
        mutableStateOf(editor.id.takeIf { id -> candidates.any { it.id == id } }
            ?: candidates.firstOrNull { it.customerId == customerId }?.id ?: 0)
    }
    var amount by remember { mutableStateOf("") };
    var date by remember { mutableStateOf(DemoDate.Today) };
    var method by remember { mutableStateOf("Cash") };
    var reference by remember { mutableStateOf("") };
    var notes by remember { mutableStateOf("") };
    var error by remember { mutableStateOf<String?>(null) };
    var submitted by remember { mutableStateOf(false) }
    SelectField(
        "Customer",
        s.customer(customerId).name,
        s.customers.map { it.name },
        {
            customerId = s.customers[it].id; invoiceId = candidates.firstOrNull { it.customerId == customerId }?.id ?: 0
        })
    val invoices = candidates.filter { it.customerId == customerId };
    val invoice = invoices.firstOrNull { it.id == invoiceId }
    if (invoices.isEmpty()) {
        Text(L("This customer has no outstanding posted invoices."), color = Muted); return
    }
    SelectField(
        "Invoice",
        invoice?.number ?: "Select an invoice",
        invoices.map { it.number + " · " + money(s.remaining(it)) },
        { invoiceId = invoices[it].id })
    Field("Amount · USD", amount, { amount = it }); Field("Date · YYYY-MM-DD", date, { date = it });
    val methods = listOf("Cash", "Bank transfer", "Card"); SelectField(
        "Method",
        method,
        methods,
        { method = methods[it] }); Field("Reference", reference, { reference = it }); Field(
        "Notes",
        notes,
        { notes = it },
        single = false
    )
    if (invoice != null) Panel {
        val received = parseMoney(amount) ?: 0; InfoRow(
        "Previous customer balance",
        money(s.balance(customerId) - s.remaining(invoice))
    ); InfoRow("Invoice total", money(invoice.total)); InfoRow(
        "Already received",
        money(s.paid(invoice.id))
    ); InfoRow("Payment received", money(received)); InfoRow(
        "Remaining invoice balance",
        money(s.remaining(invoice) - received)
    ); HorizontalDivider(); InfoRow("Current balance · الرصيد الحالي", money(s.balance(customerId) - received), true)
    }
    Text(L("Recording categories only. No money is moved or processed."), fontSize = 11.sp, color = Muted); ErrorText(
        error
    )
    Action("Confirm payment", {
        if (!submitted) {
            val value = parseMoney(amount); if (value == null) error = "Enter a valid amount." else {
                submitted = true; error = store.recordPayment(
                    invoiceId,
                    value,
                    date,
                    method,
                    reference.trim(),
                    notes.trim()
                ); if (error == null) done() else submitted = false
            }
        }
    }, enabled = !submitted && invoice != null)
}
