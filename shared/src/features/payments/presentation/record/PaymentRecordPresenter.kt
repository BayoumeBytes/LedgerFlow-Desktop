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
    private val payments: PaymentRepository, customers: CustomerRepository, private val scope: CoroutineScope,
    initialCustomer: CustomerDto? = null, private val initialInvoice: PayableInvoice? = null,
) {
    val picker = CustomerPicker(customers, scope).apply { initialCustomer?.let(::select) }
    private val mutableState = MutableStateFlow(PaymentRecordState(invoice = initialInvoice))
    val state = mutableState.asStateFlow()
    private var customerJob: Job? = null
    private var key = newIdempotencyKey()
    private var completed = false

    fun start() { if (initialInvoice == null && picker.state.value.selected != null) reloadInvoices() }

    fun update(form: PaymentRecordState) {
        mutableState.update { current ->
            if (current.locked) current
            else current.copy(amount = form.amount, method = form.method, reference = form.reference, notes = form.notes, error = null)
        }
    }

    fun searchCustomer(value: String) {
        if (state.value.locked || initialInvoice != null) return
        customerJob?.cancel()
        picker.search(value)
        mutableState.update { it.copy(invoices = emptyList(), invoice = null, amount = "", invoicesLoading = false, invoiceError = null, error = null) }
    }

    fun selectCustomer(customer: CustomerDto) {
        if (state.value.locked || initialInvoice != null) return
        picker.select(customer)
        reloadInvoices()
    }

    fun reloadInvoices() {
        val customer = picker.state.value.selected ?: return
        customerJob?.cancel()
        mutableState.update { it.copy(invoicesLoading = true, invoiceError = null, invoices = emptyList(), invoice = null, amount = "", error = null) }
        customerJob = scope.launch {
            try {
                val invoices = payments.eligibleInvoices(customer.id).mapNotNull { PayableInvoice.from(it) }
                ensureActive()
                mutableState.update { it.copy(invoicesLoading = false, invoices = invoices) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                mutableState.update { it.copy(invoicesLoading = false, invoiceError = "Could not load customer invoices.") }
            }
        }
    }

    fun selectInvoice(index: Int) {
        if (state.value.locked || initialInvoice != null) return
        val invoice = state.value.invoices.getOrNull(index) ?: return
        mutableState.update { it.copy(invoice = invoice, amount = "", error = null) }
    }

    fun save(onSaved: (PaymentDetailDto) -> Unit) {
        val form = state.value
        if (form.saving || completed) return
        val customer = picker.state.value.selected ?: return
        val invoice = form.invoice ?: return
        val error = form.validationError()
        if (error != null) {
            mutableState.update { it.copy(error = error) }
            return
        }
        val amount = form.amount.trim()
        val request = CreatePaymentRequest(
            customer.id, invoice.currency, amount, form.method,
            form.reference.trim().takeIf { it.isNotEmpty() },
            form.notes.trim().takeIf { it.isNotEmpty() },
            listOf(PaymentAllocationInput(invoice.id, amount)),
        )
        mutableState.update { it.copy(saving = true, locked = true, error = null) }
        scope.launch {
            try {
                val receipt = payments.create(request, key)
                completed = true
                mutableState.update { it.copy(saving = false) }
                onSaved(receipt)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val rejected = e is ApiHttpException && e.statusCode in 400..499 && e.statusCode != 429
                if (rejected) key = newIdempotencyKey()
                mutableState.update { it.copy(saving = false, locked = !rejected, error = (e as? ApiHttpException)?.problem?.detail ?: e.message ?: "Could not record payment.") }
            }
        }
    }
}
