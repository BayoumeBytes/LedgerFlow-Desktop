package org.bayoumebytes.ledgerflow.features.payments.presentation.record

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.bayoumebytes.ledgerflow.core.network.ApiHttpException
import org.bayoumebytes.ledgerflow.core.network.newIdempotencyKey
import org.bayoumebytes.ledgerflow.features.customers.data.CustomerRepository
import org.bayoumebytes.ledgerflow.features.customers.data.isCustomerArchivedConflict
import org.bayoumebytes.ledgerflow.features.customers.data.dto.CustomerDto
import org.bayoumebytes.ledgerflow.features.customers.presentation.selection.CustomerPicker
import org.bayoumebytes.ledgerflow.features.payments.data.PaymentRepository
import org.bayoumebytes.ledgerflow.features.payments.data.dto.PaymentDetailDto
import org.bayoumebytes.ledgerflow.features.payments.data.dto.PaymentAllocationInput
import org.bayoumebytes.ledgerflow.features.customers.data.dto.OpeningBalanceDto

class PaymentRecordPresenter(
    private val payments: PaymentRepository, customers: CustomerRepository, private val scope: CoroutineScope,
    initialCustomer: CustomerDto? = null, private val initialInvoice: PayableInvoice? = null,
    private val unallocatedOnly: Boolean = false, defaultCurrency: String? = null, openingBalance: OpeningBalanceDto? = null,
) {
    val picker = CustomerPicker(customers, scope).apply { initialCustomer?.let(::select) }
    private val mutableState = MutableStateFlow(
        PaymentRecordState(
            invoice = initialInvoice,
            unallocatedOnly = unallocatedOnly,
            opening = openingBalance?.takeIf { unallocatedOnly && it.payable },
            tenderCurrency = defaultCurrency?.takeIf { unallocatedOnly && it in listOf("USD", "LBP") },
        ),
    )
    val state = mutableState.asStateFlow()
    private var customerJob: Job? = null
    private var key = newIdempotencyKey()
    private var completed = false

    fun start() {
        if (!unallocatedOnly && initialInvoice == null && picker.state.value.selected != null) reloadInvoices()
    }

    fun update(change: (PaymentRecordState) -> PaymentRecordState) {
        mutableState.update { current ->
            if (current.locked) current else change(current).copy(error = null)
        }
    }

    fun searchCustomer(value: String) {
        if (state.value.locked || initialInvoice != null) return
        customerJob?.cancel()
        picker.search(value)
        mutableState.update { it.copy(invoices = emptyList(), invoice = null, amount = "", tenderCurrency = null, secondAmount = null, invoicesLoading = false, invoiceError = null, error = null) }
    }

    fun selectCustomer(customer: CustomerDto) {
        if (state.value.locked || initialInvoice != null) return
        picker.select(customer)
        reloadInvoices()
    }

    fun reloadInvoices() {
        val customer = picker.state.value.selected ?: return
        customerJob?.cancel()
        mutableState.update { it.copy(invoicesLoading = true, invoiceError = null, invoices = emptyList(), invoice = null, amount = "", tenderCurrency = null, secondAmount = null, error = null) }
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
        mutableState.update { it.copy(invoice = invoice, amount = "", tenderCurrency = null, secondAmount = null, error = null) }
    }

    fun save(onSaved: (List<PaymentDetailDto>) -> Unit) {
        val form = state.value
        if (form.saving || completed) return
        val customer = picker.state.value.selected ?: return
        if (picker.state.value.selectedArchived) return
        val error = form.validationError()
        if (error != null) {
            mutableState.update { it.copy(error = error) }
            return
        }
        if (unallocatedOnly) {
            val request = org.bayoumebytes.ledgerflow.features.payments.data.dto.CreatePaymentRequest(
                customerId = customer.id,
                currency = form.currency,
                amount = form.amount.trim(),
                paymentMethod = form.method,
                // Money left as customer credit is an advance; the canonical value is translated where it is shown.
                reference = form.reference.trim().ifEmpty { ADVANCE_PAYMENT_REFERENCE.takeUnless { form.applyOpening } },
                notes = form.notes.trim().takeIf { it.isNotEmpty() },
                allocations = if (form.applyOpening) listOf(PaymentAllocationInput.toOpeningBalance(form.effectiveOpeningAmount.trim())) else emptyList(),
            )
            mutableState.update { it.copy(saving = true, locked = true, error = null) }
            scope.launch {
                try {
                    val payment = payments.create(request, key)
                    completed = true
                    mutableState.update { it.copy(saving = false) }
                    onSaved(listOf(payment))
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    val rejected = e is ApiHttpException && e.statusCode in 400..499 && e.statusCode != 429
                    if (rejected) key = newIdempotencyKey()
                    val archived = e.isCustomerArchivedConflict()
                    if (archived) picker.markArchivedConflict()
                    mutableState.update {
                        it.copy(
                            saving = false,
                            locked = !rejected,
                            error = if (archived) null else customerPaymentError(e),
                        )
                    }
                }
            }
            return
        }
        val invoice = form.invoice ?: return
        val request = form.toRequest()
        mutableState.update { it.copy(saving = true, locked = true, error = null) }
        scope.launch {
            try {
                val maxAllocation = invoice.amountDue.takeIf { invoice.currency == form.currency }
                val result = payments.recordInvoicePayment(invoice.id, customer.id, request, key, maxAllocation)
                completed = true
                mutableState.update { it.copy(saving = false) }
                onSaved(result.payments)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val rejected = e is ApiHttpException && e.statusCode in 400..499 && e.statusCode != 429
                if (rejected) key = newIdempotencyKey()
                val problem = (e as? ApiHttpException)?.problem
                val splitRouteMissing = request.tenders.size == 2 && e is ApiHttpException &&
                    (e.statusCode == 405 || e.statusCode == 404 && (problem == null || problem.detail.startsWith("Cannot POST ")))
                val archived = e.isCustomerArchivedConflict()
                if (archived) picker.markArchivedConflict()
                val message = if (archived) null else if (splitRouteMissing) "This server does not support split payments yet."
                    else problem?.detail ?: e.message ?: "Could not record payment."
                mutableState.update { it.copy(saving = false, locked = !rejected, error = message) }
            }
        }
    }
}

internal const val ADVANCE_PAYMENT_REFERENCE = "Advance payment"

/** Clear text for the failures of a customer payment; a lost response keeps the key so a retry can't duplicate. */
internal fun customerPaymentError(e: Exception): String {
    val http = e as? ApiHttpException ?: return "Network error. Check your connection and retry; the payment will not be recorded twice."
    val problem = http.problem
    return when {
        problem?.code == "LEDGER_NOT_AUTHORITATIVE" ->
            "This company has not completed its ledger cutover yet, so customer payments can't be recorded."
        http.statusCode == 404 && problem?.detail?.contains("opening balance", ignoreCase = true) == true ->
            "This customer has no payable opening balance. Refresh and try again."
        http.statusCode == 409 && problem?.detail?.contains("outstanding opening balance", ignoreCase = true) == true ->
            "The amount applied exceeds the outstanding opening balance."
        http.statusCode == 409 && problem?.detail?.contains("available payment funds", ignoreCase = true) == true ->
            "The amount applied exceeds the available payment funds."
        http.statusCode == 400 -> problem?.detail?.takeIf { it.isNotBlank() } ?: "Check the payment amount and currency."
        else -> problem?.detail?.takeIf { it.isNotBlank() } ?: e.message ?: "Could not record payment."
    }
}
