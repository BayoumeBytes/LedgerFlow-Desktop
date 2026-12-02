package org.bayoumebytes.ledgerflow.core.demo

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.bayoumebytes.ledgerflow.core.model.*
import org.bayoumebytes.ledgerflow.core.preferences.LocalAppPreferences

class DemoStore {
    private val mutable = MutableStateFlow(
        seed().copy(
            theme = ThemeChoice.entries.firstOrNull { it.name == LocalAppPreferences.theme() }
                ?: ThemeChoice.System,
            arabic = LocalAppPreferences.isArabic(),
        )
    )
    val state = mutable.asStateFlow()
    private fun change(block: (DemoState) -> DemoState) {
        mutable.value = block(mutable.value)
    }

    fun preferences(
        role: DemoRole = state.value.role,
        theme: ThemeChoice = state.value.theme,
        arabic: Boolean = state.value.arabic
    ) = change {
        val updated = it.copy(role = role, theme = theme, arabic = arabic)
        LocalAppPreferences.setArabic(updated.arabic)
        LocalAppPreferences.setTheme(updated.theme.name)
        updated
    }

    fun company(company: Company) = change { it.copy(company = company) }
    fun saveCustomer(customer: Customer) = change { s ->
        s.copy(customers = if (customer.id == 0) s.customers + customer.copy(id = (s.customers.maxOfOrNull { it.id }
            ?: 0) + 1) else s.customers.map { if (it.id == customer.id) customer else it })
    }

    fun saveProduct(product: Product) = change { s ->
        s.copy(products = if (product.id == 0) s.products + product.copy(id = (s.products.maxOfOrNull { it.id }
            ?: 0) + 1) else s.products.map { if (it.id == product.id) product.copy(stock = it.stock) else it })
    }

    fun saveExpense(expense: Expense) = change { s ->
        s.copy(expenses = if (expense.id == 0) s.expenses + expense.copy(id = (s.expenses.maxOfOrNull { it.id }
            ?: 0) + 1) else s.expenses.map { if (it.id == expense.id) expense else it })
    }

    fun adjust(productId: Int, quantity: Int, reason: String): String? {
        val s = state.value;
        val p = s.products.first { it.id == productId }
        if (reason.isBlank() || quantity == 0 || p.stock + quantity < 0) return "Enter a reason and a valid non-zero quantity."
        change {
            it.copy(
                products = it.products.map { p -> if (p.id == productId) p.copy(stock = p.stock + quantity) else p },
                movements = it.movements + Movement(
                    it.movements.size + 1,
                    productId,
                    DemoDate.Today,
                    quantity,
                    "Adjustment",
                    reason.trim()
                )
            )
        }; return null
    }

    fun saveInvoice(invoice: Invoice, post: Boolean): String? {
        val s = state.value
        if (invoice.id != 0 && s.invoices.firstOrNull { it.id == invoice.id }?.lifecycle != Lifecycle.Draft) return "Only drafts can be edited."
        if (invoice.lines.isEmpty() || invoice.lines.any { it.quantity <= 0 || it.price < 0 } || invoice.discount !in 0..100 || invoice.tax !in 0..100) return "Check invoice lines, discount and tax."
        if (!DemoDate.valid(invoice.issued) || !DemoDate.valid(invoice.due) || invoice.due < invoice.issued) return "Enter valid dates; due date must follow issue date."
        if (post && invoice.lines.groupBy { it.productId }.any { (id, lines) ->
                s.products.first { it.id == id }.let { !it.active || it.stock < lines.sumOf { l -> l.quantity } }
            }) return "Not enough active stock to post this invoice."
        val saved = invoice.copy(id = if (invoice.id == 0) (s.invoices.maxOfOrNull { it.id } ?: 0) + 1 else invoice.id,
            lifecycle = if (post) Lifecycle.Posted else Lifecycle.Draft)
        change {
            it.copy(
                invoices = if (invoice.id == 0) it.invoices + saved else it.invoices.map { old -> if (old.id == invoice.id) saved else old },
                products = if (post) it.products.map { p ->
                    p.copy(stock = p.stock - saved.lines.filter { l -> l.productId == p.id }.sumOf { l -> l.quantity })
                } else it.products,
                movements = it.movements + if (post) saved.lines.mapIndexed { i, l ->
                    Movement(
                        it.movements.size + i + 1,
                        l.productId,
                        DemoDate.Today,
                        -l.quantity,
                        "Invoice",
                        saved.number
                    )
                } else emptyList())
        }
        return null
    }

    fun voidInvoice(id: Int, reason: String): String? {
        val s = state.value;
        val invoice = s.invoices.first { it.id == id }
        if (invoice.lifecycle != Lifecycle.Posted || s.paid(id) > 0) return "Demo limitation: invoices with payments cannot be voided."
        if (reason.isBlank()) return "A reason is required."
        change {
            it.copy(
                invoices = it.invoices.map { i ->
                    if (i.id == id) i.copy(
                        lifecycle = Lifecycle.Void,
                        voidReason = reason,
                        voidDate = DemoDate.Today
                    ) else i
                },
                products = it.products.map { p ->
                    p.copy(stock = p.stock + invoice.lines.filter { l -> l.productId == p.id }
                        .sumOf { l -> l.quantity })
                },
                movements = it.movements + invoice.lines.mapIndexed { i, l ->
                    Movement(
                        it.movements.size + i + 1,
                        l.productId,
                        DemoDate.Today,
                        l.quantity,
                        "Reversal",
                        invoice.number
                    )
                })
        }; return null
    }

    fun recordPayment(
        invoiceId: Int,
        amount: Long,
        date: String,
        method: String,
        reference: String,
        notes: String
    ): String? {
        val s = state.value;
        val invoice = s.invoices.firstOrNull { it.id == invoiceId } ?: return "Select an invoice."
        if (amount <= 0 || amount > s.remaining(invoice)) return "Amount must be positive and no more than the invoice balance."
        if (!DemoDate.valid(date) || date < invoice.issued || date > DemoDate.Today) return "Payment date must be between issue date and demo today."
        change {
            it.copy(payments = it.payments + Payment((it.payments.maxOfOrNull { p -> p.id } ?: 0) + 1,
                invoice.id,
                invoice.customerId,
                amount,
                date,
                method,
                reference,
                notes,
                it.balance(invoice.customerId)))
        }; return null
    }

    fun simulateUpdate(): String {
        val s = state.value;
        val invoice = s.invoices.firstOrNull { s.remaining(it) >= 1000 }
        if (invoice != null) recordPayment(
            invoice.id,
            minOf(5000, s.remaining(invoice)),
            DemoDate.Today,
            "Bank transfer",
            "DEMO-${s.syncRevision + 1}",
            "Simulated device update"
        )
        else adjust(s.products.first().id, 5, "Simulated device replenishment")
        change { it.copy(syncRevision = it.syncRevision + 1) }; return "Local demo records updated."
    }
}

fun seed(): DemoState {
    val names = listOf(
        "Nadine Khoury",
        "Karim Haddad",
        "Maya Saad",
        "Rami Nassar",
        "Lina Mansour",
        "Jad Farah",
        "Rana Daher",
        "Omar Saliba",
        "Yara El Hage",
        "Fadi Hanna",
        "Sara Azar",
        "Ziad Khalil",
        "Dalia Bitar",
        "Walid Sfeir",
        "Layla Mouawad"
    )
    val customers = names.mapIndexed { i, n ->
        Customer(
            i + 1,
            n,
            n.lowercase().replace(' ', '.') + "@example.com",
            "+961 70 555 ${i.toString().padStart(3, '0')}",
            listOf("Achrafieh, Beirut", "Hamra, Beirut", "Jounieh, Mount Lebanon", "Byblos, Lebanon")[i % 4],
            if (i == 0) 20000 else if (i % 4 == 0) 15000 else 0
        )
    }
    val items = listOf(
        "A5 linen notebook",
        "Ceramic desk organiser",
        "Brass ballpoint pen",
        "Oak document tray",
        "Weekly planner",
        "Recycled paper · A4",
        "Canvas laptop sleeve",
        "Adjustable desk lamp",
        "Glass water carafe",
        "Cork desk mat",
        "Black ink refill",
        "Archive box set",
        "Business card holder",
        "Walnut pen stand",
        "Cotton tote bag",
        "Meeting journal",
        "Sticky note collection",
        "Stapler · graphite",
        "Binder clips · 24 pack",
        "Desk calendar",
        "Felt cable organiser",
        "Travel coffee cup",
        "Document folder",
        "Packing tape",
        "Gift wrapping set"
    )
    val products = items.mapIndexed { i, n ->
        Product(
            i + 1,
            n,
            "CD-${(i + 1).toString().padStart(3, '0')}",
            listOf("Stationery", "Office essentials", "Accessories")[i % 3],
            "piece",
            if (i == 0) 10000 else (i + 2) * 450L,
            (i + 1) * 210L,
            if (i % 6 == 0) 4 else 30 + i * 3,
            8,
            i != 24
        )
    }
    val invoices = (1..21).map { i ->
        val p = products[(i - 1) % products.size]
        Invoice(
            i,
            if (i == 1) 1 else (i % 15) + 1,
            listOf(InvoiceLine(p.id, p.name, if (i == 1) 1 else 2 + i % 4, p.price)),
            "2026-${if (i > 16) "10" else "11"}-${(if (i > 16) i else i.coerceAtMost(18)).toString().padStart(2, '0')}",
            if (i % 3 == 0) "2026-11-12" else "2026-12-01",
            notes = "Please reference the invoice number when recording payment.",
            lifecycle = when {
                i == 20 -> Lifecycle.Void; i % 5 == 0 -> Lifecycle.Draft; else -> Lifecycle.Posted
            },
            voidReason = if (i == 20) "Order cancelled" else "",
            voidDate = if (i == 20) "2026-11-15" else ""
        )
    }
    val payments = listOf(
        Payment(
            1,
            1,
            1,
            5000,
            "2026-11-02",
            "Cash",
            "RCPT-001",
            "Partial payment",
            30000
        )
    ) + invoices.filter { it.lifecycle == Lifecycle.Posted && it.id % 3 == 0 }.mapIndexed { i, inv ->
        Payment(
            i + 2,
            inv.id,
            inv.customerId,
            inv.total,
            "2026-11-18",
            "Bank transfer",
            "TRF-${i + 102}",
            previousBalance = inv.total
        )
    }
    val expenses = (1..12).map {
        Expense(
            it,
            listOf("Office supplies", "Rent", "Utilities", "Transport")[it % 4],
            (it * 32 + 48) * 100L,
            "2026-11-${it.toString().padStart(2, '0')}",
            if (it % 2 == 0) "Cash" else "Bank transfer",
            "EXP-${it.toString().padStart(3, '0')}",
            listOf("Monthly workspace services", "Beirut delivery route", "Office essentials restock")[it % 3]
        )
    }
    val movements = products.map { p ->
        Movement(
            p.id,
            p.id,
            "2026-10-01",
            p.stock + invoices.filter { it.lifecycle == Lifecycle.Posted }.flatMap { it.lines }
                .filter { it.productId == p.id }.sumOf { it.quantity },
            "Opening stock",
            "DEMO-OPEN"
        )
    }.toMutableList()
    invoices.filter { it.lifecycle != Lifecycle.Draft }.forEach { invoice ->
        invoice.lines.forEach { line ->
            movements += Movement(
                movements.size + 1,
                line.productId,
                invoice.issued,
                -line.quantity,
                "Invoice",
                invoice.number
            )
            if (invoice.lifecycle == Lifecycle.Void) movements += Movement(
                movements.size + 1,
                line.productId,
                invoice.voidDate,
                line.quantity,
                "Reversal",
                invoice.number
            )
        }
    }
    return DemoState(customers, products, invoices, payments, expenses, movements)
}
