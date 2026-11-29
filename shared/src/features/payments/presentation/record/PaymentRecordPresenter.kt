package org.bayoumebytes.ledgerflow.features.payments.presentation.record

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.bayoumebytes.ledgerflow.core.network.ApiHttpException
import org.bayoumebytes.ledgerflow.core.network.newIdempotencyKey
import org.bayoumebytes.ledgerflow.features.customers.data.CustomerRepository
import org.bayoumebytes.ledgerflow.features.customers.data.dto.CustomerDto
import org.bayoumebytes.ledgerflow.features.customers.presentation.selection.CustomerPicker
import org.bayoumebytes.ledgerflow.features.payments.data.PaymentRepository
import org.bayoumebytes.ledgerflow.features.payments.data.dto.*

class PaymentRecordPresenter(
    private val payments: PaymentRepository, private val customers: CustomerRepository,
    private val scope: CoroutineScope, val existing: PaymentDetailDto? = null, initialCustomer: CustomerDto? = null,
) {
    val picker = CustomerPicker(customers, scope).apply { (initialCustomer ?: existing?.let { CustomerDto(it.customerId) })?.let { select(it) } }
    private val mutableState = MutableStateFlow(PaymentRecordState(currency = existing?.currency ?: "USD", amount = existing?.unallocatedAmount.orEmpty()))
    val state = mutableState.asStateFlow()
    private var customerJob: Job? = null
    private var key = newIdempotencyKey()
    private var completed = false
    fun start() { if (picker.state.value.selected != null) reloadInvoices() }
    fun update(form: PaymentRecordState) {
        val current = state.value
        if (!current.locked) mutableState.value = current.copy(amount = form.amount, method = form.method, reference = form.reference, notes = form.notes, error = null)
    }
    fun searchCustomer(value: String) {
        if (state.value.locked || existing != null) return
        customerJob?.cancel(); picker.search(value)
        mutableState.update { it.copy(invoices = emptyList(), allocations = emptyList(), balance = null, invoicesLoading = false) }
    }
    fun selectCustomer(customer: CustomerDto) { if (!state.value.locked && existing == null) { picker.select(customer); reloadInvoices() } }
    fun currency(value: String) { if (!state.value.locked && existing == null) { mutableState.update { it.copy(currency = value, allocations = emptyList()) }; reloadInvoices() } }
    fun reloadInvoices() {
        val customer = picker.state.value.selected ?: return
        customerJob?.cancel()
        val currency = state.value.currency
        mutableState.update { it.copy(invoicesLoading = true, invoiceError = null, invoices = emptyList(), allocations = emptyList(), balance = null) }
        customerJob = scope.launch {
            launch {
                try { val balance = customers.getBalance(customer.id); ensureActive(); mutableState.update { it.copy(balance = balance) } }
                catch (e: CancellationException) { throw e } catch (_: Exception) { /* Profile balances remain unknown on read failure. */ }
            }
            try {
                val invoices = payments.eligibleInvoices(customer.id, currency)
                ensureActive(); mutableState.update { it.copy(invoicesLoading = false, invoices = invoices) }
            } catch (e: CancellationException) { throw e } catch (_: Exception) {
                mutableState.update { it.copy(invoicesLoading = false, invoiceError = "Could not load customer invoices.") }
            }
        }
    }
    fun addInvoice(index: Int) {
        if (state.value.locked) return
        val invoice = state.value.invoices.getOrNull(index) ?: return
        if (state.value.allocations.none { it.invoice.id == invoice.id }) mutableState.update { it.copy(allocations = it.allocations + PaymentAllocationDraft(invoice)) }
    }
    fun allocationAmount(id: String, value: String) { if (!state.value.locked) mutableState.update { it.copy(allocations = it.allocations.map { row -> if (row.invoice.id == id) row.copy(amount = value) else row }, error = null) } }
    fun remove(id: String) { if (!state.value.locked) mutableState.update { it.copy(allocations = it.allocations.filterNot { it.invoice.id == id }) } }
    fun save(onSaved: (PaymentDetailDto) -> Unit) {
        val form = state.value
        if (form.saving || form.blocked || completed) return
        val customer = picker.state.value.selected
        val error = form.validationError(customer != null, existing != null)
        if (error != null) { mutableState.update { it.copy(error = error) }; return }
        val allocations = form.allocations.map { PaymentAllocationInput(it.invoice.id, it.amount.trim()) }
        mutableState.update { it.copy(saving = true, locked = true, error = null) }
        scope.launch {
            try {
                val receipt = if (existing == null) payments.create(CreatePaymentRequest(customer!!.id, form.currency, form.amount.trim(), form.method, form.reference.trim().takeIf { it.isNotEmpty() }, form.notes.trim().takeIf { it.isNotEmpty() }, allocations), key)
                    else payments.allocate(existing.id, AllocatePaymentRequest(existing.version, allocations), key)
                completed = true; mutableState.update { it.copy(saving = false) }; onSaved(receipt)
            } catch (e: CancellationException) { throw e } catch (e: Exception) {
                val known = e is ApiHttpException && e.statusCode in 400..499
                val blocked = existing != null && e is ApiHttpException && e.statusCode == 409
                if (known) key = newIdempotencyKey()
                mutableState.update { it.copy(saving = false, locked = !known || blocked, blocked = blocked, error = if (blocked) "Payment changed. Close this form and reload the receipt." else (e as? ApiHttpException)?.problem?.detail ?: e.message ?: "Could not record payment.") }
            }
        }
    }
}
