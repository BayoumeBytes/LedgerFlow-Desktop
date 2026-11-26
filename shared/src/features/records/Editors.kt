package org.example.ktckmp.features.records

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.*
import org.example.ktckmp.Editor
import org.example.ktckmp.app.L
import org.example.ktckmp.core.demo.DemoStore
import org.example.ktckmp.core.model.*
import org.example.ktckmp.core.ui.*
import org.example.ktckmp.features.invoices.InvoiceForm
import org.example.ktckmp.features.invoices.PaymentForm

@Composable
fun EditorDialog(editor: Editor, s: DemoState, store: DemoStore, close: () -> Unit, notify: (String) -> Unit) {
    FormDialog(
        when (editor.kind) {
            "Invoice" -> if (editor.id == 0) "Create invoice" else "Edit draft"; "Customer" -> if (editor.id == 0) "Add customer" else "Edit customer"; "Product" -> if (editor.id == 0) "Add product" else "Edit product"; "Expense" -> if (editor.id == 0) "Add expense" else "Edit expense"; "Payment" -> "Record payment"; else -> "Adjust stock"
        }, close
    ) {
        when (editor.kind) {
            "Customer" -> CustomerForm(s.customers.firstOrNull { it.id == editor.id },
                { store.saveCustomer(it); close(); notify("Customer saved.") })

            "Product" -> ProductForm(
                s.products.firstOrNull { it.id == editor.id },
                s,
                { store.saveProduct(it); close(); notify("Product saved.") })

            "Expense" -> ExpenseForm(s.expenses.firstOrNull { it.id == editor.id },
                { store.saveExpense(it); close(); notify("Expense saved.") })

            "Adjustment" -> AdjustmentForm(editor.id, s, store, { close(); notify("Stock adjusted.") })
            "Invoice" -> InvoiceForm(editor, s, store, { close(); notify("Invoice saved.") })
            "Payment" -> PaymentForm(editor, s, store, { close(); notify("Payment recorded.") })
        }
    }
}

@Composable
private fun ColumnScope.CustomerForm(customer: Customer?, save: (Customer) -> Unit) {
    var name by remember { mutableStateOf(customer?.name ?: "") };
    var email by remember { mutableStateOf(customer?.email ?: "") };
    var phone by remember { mutableStateOf(customer?.phone ?: "") };
    var address by remember { mutableStateOf(customer?.address ?: "") };
    var opening by remember { mutableStateOf(moneyInput(customer?.opening ?: 0)) };
    var error by remember { mutableStateOf<String?>(null) }
    Field("Customer name", name, { name = it }); Field("Email", email, { email = it }); Field(
        "Phone",
        phone,
        { phone = it }); Field("Address", address, { address = it }, single = false); Field(
        "Opening balance · USD",
        opening,
        { opening = it }); Text(
        L("Opening balance is a demo amount owed before recorded invoices."),
        fontSize = 11.sp,
        color = Muted
    ); ErrorText(error)
    Action("Save customer",
        {
            val amount =
                parseMoney(opening); if (name.isBlank() || !email.matches(Regex("[^@ ]+@[^@ ]+\\.[^@ ]+")) || phone.isBlank() || amount == null) {
            error = "Enter a name, valid email, phone and opening balance."
        } else save(Customer(customer?.id ?: 0, name.trim(), email.trim(), phone.trim(), address.trim(), amount))
        })
}

@Composable
private fun ColumnScope.ProductForm(product: Product?, s: DemoState, save: (Product) -> Unit) {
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

@Composable
private fun ColumnScope.ExpenseForm(expense: Expense?, save: (Expense) -> Unit) {
    var category by remember { mutableStateOf(expense?.category ?: "Office supplies") };
    var amount by remember { mutableStateOf(expense?.let { moneyInput(it.amount) } ?: "") };
    var date by remember { mutableStateOf(expense?.date ?: DemoDate.Today) };
    var method by remember { mutableStateOf(expense?.method ?: "Cash") };
    var reference by remember { mutableStateOf(expense?.reference ?: "") };
    var notes by remember { mutableStateOf(expense?.notes ?: "") };
    var error by remember { mutableStateOf<String?>(null) }
    Field("Category", category, { category = it }); Field(
        "Amount · USD",
        amount,
        { amount = it }); Field("Date · YYYY-MM-DD", date, { date = it });
    val methods = listOf("Cash", "Bank transfer", "Card"); SelectField(
        "Method",
        method,
        methods,
        { method = methods[it] }); Field("Reference", reference, { reference = it }); Field(
        "Notes",
        notes,
        { notes = it },
        single = false
    ); ErrorText(error); Action("Save expense",
        {
            val a =
                parseMoney(amount); if (category.isBlank() || a == null || a <= 0 || !DemoDate.valid(date) || date > DemoDate.Today) error =
            "Enter a category, positive amount and valid date." else save(
            Expense(
                expense?.id ?: 0,
                category.trim(),
                a,
                date,
                method,
                reference.trim(),
                notes.trim()
            )
        )
        })
}

@Composable
private fun ColumnScope.AdjustmentForm(id: Int, s: DemoState, store: DemoStore, done: () -> Unit) {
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
