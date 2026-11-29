package org.bayoumebytes.ledgerflow.features.corrections.presentation.refund

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.bayoumebytes.ledgerflow.core.network.newIdempotencyKey
import org.bayoumebytes.ledgerflow.features.corrections.data.CorrectionRepository
import org.bayoumebytes.ledgerflow.features.corrections.data.dto.CreateRefundRequest
import org.bayoumebytes.ledgerflow.features.corrections.presentation.components.*
import org.bayoumebytes.ledgerflow.features.customers.data.CustomerRepository
import org.bayoumebytes.ledgerflow.features.customers.data.dto.CustomerDto
import org.bayoumebytes.ledgerflow.features.customers.presentation.selection.CustomerPicker
import org.bayoumebytes.ledgerflow.features.payments.data.PaymentRepository
import org.bayoumebytes.ledgerflow.features.payments.data.dto.PaymentDetailDto

class RefundEditorPresenter(
    private val repository: CorrectionRepository, private val payments: PaymentRepository,
    customers: CustomerRepository, private val scope: CoroutineScope,
    private val initial: PaymentDetailDto?,
) {
    val customerPicker = CustomerPicker(customers, scope)
    private val mutableState = MutableStateFlow(RefundEditorState())
    val state = mutableState.asStateFlow()
    private var listRequest: Job? = null
    private var paymentRequest: Job? = null
    private var submitRequest: Job? = null
    private var key = newIdempotencyKey()
    private val editable get() = !state.value.locked && !state.value.submitting && !state.value.completed
    fun start() { if (initial != null) selectPayment(initial.id) else customerPicker.ensureLoaded() }
    fun searchCustomer(value: String) {
        if (!editable || initial != null) return
        clearPayments()
        customerPicker.search(value)
    }
    fun selectCustomer(value: CustomerDto) {
        if (!editable || initial != null) return
        clearPayments()
        customerPicker.select(value)
        loadPayments()
    }
    private fun clearPayments() {
        listRequest?.cancel(); paymentRequest?.cancel()
        mutableState.value = state.value.copy(payment = null, payments = emptyList(), pagination = null, loading = false, loadingPayment = false, error = null)
    }
    fun loadPayments(more: Boolean = false) {
        if (!editable || initial != null) return
        val customerId = customerPicker.state.value.selected?.id ?: return
        if (more && (state.value.loading || state.value.pagination?.hasNextPage != true)) return
        listRequest?.cancel()
        val page = if (more) (state.value.pagination?.page ?: 0) + 1 else 1
        mutableState.value = state.value.copy(loading = true, error = null)
        listRequest = scope.launch {
            try {
                val result = repository.customerPayments(customerId, page)
                val eligible = result.data.filter { row ->
                    row.status == "POSTED" && (row.currency?.let { availableCreditUnits(row.unallocatedAmount, it) } ?: 0L) > 0
                }
                val previous = if (more) state.value.payments else emptyList()
                mutableState.value = state.value.copy(loading = false, payments = (previous + eligible).distinctBy { it.id }, pagination = result.pagination)
            } catch (e: CancellationException) { throw e } catch (e: Exception) {
                mutableState.value = state.value.copy(loading = false, error = e.correctionMessage())
            }
        }
    }
    fun selectPayment(id: String) {
        if (!editable) return
        paymentRequest?.cancel()
        mutableState.value = state.value.copy(loadingPayment = true, payment = null, error = null)
        paymentRequest = scope.launch {
            try {
                val payment = payments.detail(id)
                check(payment.status == "POSTED" && payment.accounting != null &&
                    (availableCreditUnits(payment.unallocatedAmount, payment.currency) ?: 0L) > 0) { "This receipt has no eligible available credit." }
                check(initial != null || payment.customerId == customerPicker.state.value.selected?.id) { "Payment customer changed. Select the customer again." }
                mutableState.value = state.value.copy(loadingPayment = false, payment = payment)
            } catch (e: CancellationException) { throw e } catch (e: Exception) {
                mutableState.value = state.value.copy(loadingPayment = false, error = e.correctionMessage())
            }
        }
    }
    fun amount(value: String) { if (editable) mutableState.value = state.value.copy(amount = value.take(24), error = null) }
    fun method(value: String) { if (editable && value in listOf("CASH", "BANK_TRANSFER", "CARD", "OTHER")) mutableState.value = state.value.copy(method = value) }
    fun reference(value: String) { if (editable) mutableState.value = state.value.copy(reference = value.take(255)) }
    fun reason(value: String) { if (editable) mutableState.value = state.value.copy(reason = value.take(1000), error = null) }
    fun save(onSaved: () -> Unit) {
        val current = state.value
        val payment = current.payment ?: return
        if (current.submitting || current.completed) return
        val error = current.validationError()
        if (error != null) {
            mutableState.value = current.copy(error = error)
            return
        }
        val body = CreateRefundRequest(payment.id, payment.customerId, payment.currency, current.amount.trim(), current.method,
            current.reason.trim(), current.reference.trim().ifBlank { null }, reasonCode = "CUSTOMER_REFUND")
        mutableState.value = current.copy(submitting = true, locked = true, error = null)
        submitRequest = scope.launch {
            try {
                repository.createRefund(body, key)
            } catch (e: CancellationException) { throw e } catch (e: Exception) {
                val rejected = e.isDefiniteRejection()
                if (rejected) key = newIdempotencyKey()
                mutableState.value = state.value.copy(submitting = false, locked = !rejected, error = e.correctionMessage())
                return@launch
            }
            mutableState.value = state.value.copy(submitting = false, completed = true)
            onSaved()
        }
    }
    fun cancel() { customerPicker.clear(); listRequest?.cancel(); paymentRequest?.cancel(); submitRequest?.cancel() }
}
