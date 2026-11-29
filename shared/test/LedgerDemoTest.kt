package org.bayoumebytes.ledgerflow

import kotlin.test.*
import org.bayoumebytes.ledgerflow.core.demo.*
import org.bayoumebytes.ledgerflow.core.model.*

class LedgerDemoTest {
    @Test
    fun exampleBalancesStayConsistent() {
        val s = seed();
        val invoice = s.invoices.first { it.id == 1 }
        assertEquals(20000, s.customer(1).opening)
        assertEquals(10000, invoice.total)
        assertEquals(5000, s.remaining(invoice))
        assertEquals(25000, s.balance(1))
        assertEquals(s.balance(1), s.customer(1).opening + s.entries(1).sumOf { it.debit - it.credit })
    }

    @Test
    fun postingDraftIsAppliedOnlyOnceAndVoidingReversesIt() {
        val store = DemoStore();
        val before = store.state.value;
        val draft = before.invoices.first { it.lifecycle == Lifecycle.Draft };
        val productId = draft.lines.first().productId;
        val stock = before.products.first { it.id == productId }.stock
        assertNull(store.saveInvoice(draft, true))
        assertEquals(
            stock - draft.lines.sumOf { it.quantity },
            store.state.value.products.first { it.id == productId }.stock
        )
        assertNotNull(store.saveInvoice(draft, true))
        assertNull(store.voidInvoice(draft.id, "Cancelled demo order"))
        assertEquals(stock, store.state.value.products.first { it.id == productId }.stock)
        assertEquals(before.balance(draft.customerId), store.state.value.balance(draft.customerId))
    }

    @Test
    fun paymentsValidateOutstandingAndProtectVoiding() {
        val store = DemoStore();
        val before = store.state.value
        assertNotNull(store.recordPayment(1, 5001, DemoDate.Today, "Cash", "", ""))
        assertEquals(before, store.state.value)
        assertNull(store.recordPayment(1, 5000, DemoDate.Today, "Cash", "DEMO", ""))
        assertEquals(0, store.state.value.remaining(store.state.value.invoices.first { it.id == 1 }))
        assertEquals(20000, store.state.value.balance(1))
        assertNotNull(store.voidInvoice(1, "Cannot void paid invoices"))
    }

    @Test
    fun productEditsPreserveInvoiceSnapshots() {
        val store = DemoStore();
        val invoice = store.state.value.invoices.first();
        val p = store.state.value.products.first()
        store.saveProduct(p.copy(name = "Renamed", price = 99999, stock = 999))
        assertEquals(invoice, store.state.value.invoices.first())
        assertEquals(p.stock, store.state.value.products.first().stock)
    }

    @Test
    fun adjustmentsRequireReasonAndCannotMakeNegativeStock() {
        val store = DemoStore();
        val before = store.state.value
        assertNotNull(store.adjust(1, 3, "")); assertNotNull(store.adjust(1, -999, "Damage")); assertEquals(
            before,
            store.state.value
        )
        assertNull(store.adjust(1, 3, "Stock count")); assertEquals(
            before.products.first().stock + 3,
            store.state.value.products.first().stock
        )
    }

    @Test
    fun moneyAndRoundingAreDeterministic() {
        assertEquals(
            123456,
            parseMoney("1234.56")
        ); assertNull(parseMoney("1.001")); assertNull(parseMoney("NaN")); assertEquals("$1,234.56", money(123456))
        val i = Invoice(0, 1, listOf(InvoiceLine(1, "Example", 1, 105)), DemoDate.Today, DemoDate.Today, 10, 11)
        assertEquals(11, i.discountAmount); assertEquals(10, i.taxAmount); assertEquals(104, i.total)
    }

    @Test
    fun simulatedSyncChangesOnlySharedLocalRecords() {
        val store = DemoStore();
        val count = store.state.value.payments.size
        store.simulateUpdate(); assertEquals(count + 1, store.state.value.payments.size); assertEquals(
            1,
            store.state.value.syncRevision
        )
        val s = store.state.value; s.customers.forEach {
            assertEquals(
                s.balance(it.id),
                it.opening + s.entries(it.id).sumOf { e -> e.debit - e.credit })
        }
    }
}
