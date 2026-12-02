package org.bayoumebytes.ledgerflow.core.model

// Money is always USD cents. Percentage calculations round half up to the nearest cent.
fun money(cents: Long): String {
    val n = kotlin.math.abs(cents)
    val whole = (n / 100).toString().reversed().chunked(3).joinToString(",").reversed()
    return (if (cents < 0) "−" else "") + "$" + whole + "." + (n % 100).toString().padStart(2, '0')
}

fun parseMoney(text: String): Long? {
    if (!text.matches(Regex("[0-9]{1,8}(\\.[0-9]{1,2})?"))) return null
    val parts = text.split('.')
    return parts[0].toLong() * 100 + (parts.getOrNull(1) ?: "").padEnd(2, '0').toLong()
}

fun moneyInput(cents: Long) = "${cents / 100}.${(cents % 100).toString().padStart(2, '0')}"

object DemoDate {
    const val Today = "2026-11-18"
    const val monthStart = "2026-11-01"
    fun valid(value: String): Boolean {
        if (!value.matches(Regex("202[0-9]-[0-9]{2}-[0-9]{2}"))) return false
        val m = value.substring(5, 7).toInt()
        val d = value.substring(8).toInt()
        val days = when (m) {
            2 -> if (value.take(4).toInt() % 4 == 0) 29 else 28; 4, 6, 9, 11 -> 30; in 1..12 -> 31; else -> 0
        }
        return d in 1..days
    }
}

data class Customer(
    val id: Int,
    val name: String,
    val email: String,
    val phone: String,
    val address: String,
    val opening: Long = 0
)

data class Product(
    val id: Int,
    val name: String,
    val sku: String,
    val category: String,
    val unit: String,
    val price: Long,
    val cost: Long,
    val stock: Int,
    val threshold: Int,
    val active: Boolean = true
)

data class InvoiceLine(val productId: Int, val description: String, val quantity: Int, val price: Long) {
    val total get() = quantity * price
}

enum class Lifecycle { Draft, Posted, Void }
data class Invoice(
    val id: Int,
    val customerId: Int,
    val lines: List<InvoiceLine>,
    val issued: String,
    val due: String,
    val discount: Int = 0,
    val tax: Int = 0,
    val notes: String = "",
    val terms: String = "Net 30",
    val lifecycle: Lifecycle = Lifecycle.Draft,
    val voidReason: String = "",
    val voidDate: String = ""
) {
    val number get() = "INV-${2026000 + id}"
    val subtotal get() = lines.sumOf { it.total }
    val discountAmount get() = (subtotal * discount + 50) / 100
    val taxAmount get() = ((subtotal - discountAmount) * tax + 50) / 100
    val total get() = subtotal - discountAmount + taxAmount
}

data class Payment(
    val id: Int,
    val invoiceId: Int,
    val customerId: Int,
    val amount: Long,
    val date: String,
    val method: String,
    val reference: String,
    val notes: String = "",
    val previousBalance: Long = 0
) {
    val number get() = "PAY-${id.toString().padStart(4, '0')}"
}

data class Expense(
    val id: Int,
    val category: String,
    val amount: Long,
    val date: String,
    val method: String,
    val reference: String,
    val notes: String
)

data class Movement(
    val id: Int,
    val productId: Int,
    val date: String,
    val quantity: Int,
    val type: String,
    val reference: String
)

data class StatementEntry(val date: String, val reference: String, val type: String, val debit: Long, val credit: Long)
data class Company(
    val name: String = "Cedar & Co.",
    val email: String = "hello@cedar.example",
    val phone: String = "+961 1 555 010",
    val address: String = "Mar Mikhael, Beirut, Lebanon",
    val footer: String = "Thank you for your business."
)

enum class DemoRole { Owner, Accountant, Salesperson }
enum class ThemeChoice { Light, Dark, System }
data class DemoState(
    val customers: List<Customer>,
    val products: List<Product>,
    val invoices: List<Invoice>,
    val payments: List<Payment>,
    val expenses: List<Expense>,
    val movements: List<Movement>,
    val company: Company = Company(),
    val role: DemoRole = DemoRole.Owner,
    val theme: ThemeChoice = ThemeChoice.System,
    val arabic: Boolean = false,
    val syncRevision: Int = 0
) {
    fun customer(id: Int) = customers.first { it.id == id }
    fun paid(invoiceId: Int) = payments.filter { it.invoiceId == invoiceId }.sumOf { it.amount }
    fun remaining(invoice: Invoice) =
        if (invoice.lifecycle == Lifecycle.Posted) invoice.total - paid(invoice.id) else 0L

    fun balance(customerId: Int) =
        customer(customerId).opening + invoices.filter { it.customerId == customerId && it.lifecycle == Lifecycle.Posted }
            .sumOf { it.total } - payments.filter { it.customerId == customerId }.sumOf { it.amount }

    fun paymentStatus(invoice: Invoice) = when {
        paid(invoice.id) == 0L -> "Unpaid"; paid(invoice.id) < invoice.total -> "Partially paid"; else -> "Paid"
    }

    fun overdue(invoice: Invoice) = invoice.due < DemoDate.Today && remaining(invoice) > 0
    fun entries(customerId: Int): List<StatementEntry> =
        (invoices.filter { it.customerId == customerId && it.lifecycle != Lifecycle.Draft }.flatMap {
            listOf(
                StatementEntry(
                    it.issued,
                    it.number,
                    "Invoice",
                    it.total,
                    0
                )
            ) + if (it.lifecycle == Lifecycle.Void) listOf(
                StatementEntry(
                    it.voidDate.ifBlank { DemoDate.Today },
                    it.number,
                    "Reversal",
                    0,
                    it.total
                )
            ) else emptyList()
        } + payments.filter { it.customerId == customerId }
            .map { StatementEntry(it.date, it.number, "Payment", 0, it.amount) }).sortedWith(
            compareBy(
                { it.date },
                { it.credit > 0 },
                { it.reference })
        )
}
