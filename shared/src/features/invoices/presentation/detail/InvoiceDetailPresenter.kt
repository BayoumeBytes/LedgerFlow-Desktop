package org.bayoumebytes.ledgerflow.features.invoices.presentation.detail

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.bayoumebytes.ledgerflow.core.network.ApiHttpException
import org.bayoumebytes.ledgerflow.features.invoices.data.InvoiceRepository
import org.bayoumebytes.ledgerflow.features.invoices.data.isCatalogPriceConflict
import org.bayoumebytes.ledgerflow.features.invoices.data.dto.InvoiceDetailDto
import org.bayoumebytes.ledgerflow.features.invoices.data.dto.InvoiceMutationReceipt
import org.bayoumebytes.ledgerflow.features.invoices.data.dto.VoidInvoiceRequest
import org.bayoumebytes.ledgerflow.features.payments.data.PaymentRepository
import kotlin.random.Random

/** Detail reads and confirmed versioned issue/void actions share a dialog lifetime. */
class InvoiceDetailPresenter(
    private val repository: InvoiceRepository,
    private val payments: PaymentRepository,
    private val scope: CoroutineScope,
) {
    private val mutableState = MutableStateFlow(InvoiceDetailState())
    val state = mutableState.asStateFlow()
    private var request: Job? = null
    private var key = newKey()
    private val allocationKeys = mutableMapOf<String, String>()

    fun load(id: String) {
        if (mutableState.value.voidSubmitting || mutableState.value.issueSubmitting) return
        request?.cancel()
        mutableState.value = InvoiceDetailState()
        request = scope.launch {
            try {
                val invoice = repository.getInvoiceById(id)
                ensureActive()
                mutableState.value = InvoiceDetailState(loading = false, invoice = invoice)
            } catch (e: CancellationException) { throw e } catch (_: Exception) {
                ensureActive()
                mutableState.value = InvoiceDetailState(loading = false, error = "Could not load invoice details.")
            }
        }
    }

    fun beginVoid() {
        if (!mutableState.value.canVoid || mutableState.value.voidSubmitting) return
        key = newKey()
        mutableState.value = mutableState.value.copy(voidConfirming = true, voidError = null, voidLocked = false)
    }

    fun changeReason(value: String) {
        val current = mutableState.value
        if (!current.voidLocked && !current.voidSubmitting)
            mutableState.value = current.copy(voidReason = value, voidError = null)
    }

    fun cancelVoid() {
        val current = mutableState.value
        if (!current.voidLocked && !current.voidSubmitting)
            mutableState.value = current.copy(voidConfirming = false, voidError = null)
    }

    fun confirmVoid(onVoided: () -> Unit) {
        val current = mutableState.value
        if (!current.canVoid || !current.voidConfirming || current.voidSubmitting) return
        val invoice = current.invoice ?: return
        val reason = current.voidReason.trim()
        if (reason.length !in 3..1000) {
            mutableState.value = current.copy(voidError = "Enter a void reason of 3 to 1000 characters.")
            return
        }
        val body = VoidInvoiceRequest(invoice.version, reason)
        mutableState.value = current.copy(voidSubmitting = true, voidLocked = true, voidError = null)
        request = scope.launch {
            try {
                repository.voidInvoice(invoice.id, body, key)
            } catch (e: CancellationException) { throw e } catch (e: Exception) {
                val conflict = e is ApiHttpException && e.statusCode in listOf(404, 409)
                val editable = e is ApiHttpException && e.statusCode in 400..499
                if (editable) key = newKey()
                mutableState.value = mutableState.value.copy(
                    voidSubmitting = false, voidLocked = !editable,
                    voidBlocked = conflict, voidConfirming = !conflict,
                    voidError = if (conflict) "This invoice changed or is no longer eligible to void. Reload its details."
                        else (e as? ApiHttpException)?.problem?.detail ?: e.message ?: "Could not void invoice.",
                )
                return@launch
            }
            // Mutation succeeded. Refresh authoritative totals instead of calculating reversals locally.
            mutableState.value = InvoiceDetailState(loading = true, voided = true)
            onVoided()
            try {
                val updated = repository.getInvoiceById(invoice.id)
                ensureActive()
                mutableState.value = InvoiceDetailState(loading = false, invoice = updated, voided = true)
            } catch (e: CancellationException) { throw e } catch (_: Exception) {
                mutableState.value = InvoiceDetailState(loading = false, voided = true, error = "Invoice voided, but updated details could not load.")
            }
        }
    }

    fun beginIssue() {
        val current = mutableState.value
        if (!current.canIssue || current.issueSubmitting) return
        key = newKey()
        mutableState.value = current.copy(issueConfirming = true, issueError = null)
    }

    fun cancelIssue() {
        val current = mutableState.value
        if (!current.issueSubmitting && !current.issueLocked)
            mutableState.value = current.copy(issueConfirming = false)
    }

    fun confirmIssue(onIssued: () -> Unit) {
        val current = mutableState.value
        val invoice = current.invoice ?: return
        if (!current.canIssue || !current.issueConfirming || current.issueSubmitting) return
        mutableState.value = current.copy(issueSubmitting = true, issueLocked = true, issueError = null, issuePriceConflict = false)
        request = scope.launch {
            var issuedInvoice: InvoiceDetailDto? = null
            try {
                repository.issueInvoice(InvoiceMutationReceipt(invoice.id, invoice.version, "DRAFT"), key)
                issuedInvoice = repository.getInvoiceById(invoice.id)
                onIssued()
                applyAvailableBalance(issuedInvoice)
            } catch (e: CancellationException) { throw e } catch (e: Exception) {
                if (issuedInvoice != null) {
                    mutableState.value = InvoiceDetailState(
                        loading = false,
                        invoice = issuedInvoice,
                        issueError = "Invoice issued, but customer balance could not be applied: " +
                            ((e as? ApiHttpException)?.problem?.detail ?: e.message ?: "Unknown error."),
                        balanceApplicationFailed = true,
                    )
                    return@launch
                }
                val rejected = e is ApiHttpException && e.statusCode in 400..499
                val priceConflict = e.isCatalogPriceConflict()
                val conflict = !priceConflict && e is ApiHttpException && e.statusCode in listOf(404, 409)
                if (rejected) key = newKey()
                mutableState.value = mutableState.value.copy(issueSubmitting = false, issueLocked = !rejected,
                    issueBlocked = conflict, issueConfirming = !conflict && !priceConflict, issuePriceConflict = priceConflict,
                    issueError = (e as? ApiHttpException)?.problem?.detail ?: e.message ?: "Could not issue invoice.")
                return@launch
            }
            mutableState.value = InvoiceDetailState(loading = false, invoice = issuedInvoice)
        }
    }

    fun retryBalanceApplication() {
        val current = mutableState.value
        val invoice = current.invoice ?: return
        if (!current.balanceApplicationFailed || current.issueSubmitting) return
        mutableState.value = current.copy(issueSubmitting = true, issueError = null)
        request = scope.launch {
            try {
                    val latest = repository.getInvoiceById(invoice.id)
                    applyAvailableBalance(latest)
                    mutableState.value = InvoiceDetailState(loading = false, invoice = latest)
            } catch (e: CancellationException) {
                    throw e
            } catch (e: Exception) {
                    mutableState.value = mutableState.value.copy(
                        issueSubmitting = false,
                        issueError = "Invoice issued, but customer balance could not be applied: " +
                            ((e as? ApiHttpException)?.problem?.detail ?: e.message ?: "Unknown error."),
                        balanceApplicationFailed = true,
                    )
            }
        }
    }

    private suspend fun applyAvailableBalance(invoice: InvoiceDetailDto) {
        val customerId = checkNotNull(invoice.customer?.id) {
            "The invoice's customer could not be read."
        }
        val amountDue = checkNotNull(invoice.totals.amountDue) {
            "The invoice balance due could not be read."
        }
        payments.allocateAvailableCreditsToInvoice(
            customerId = customerId,
            invoiceId = invoice.id,
            currency = invoice.currency,
            amountDue = amountDue,
            idempotencyKey = { paymentId -> allocationKeys.getOrPut(paymentId, ::newKey) },
        )
    }

    fun cancel() { request?.cancel() }
    private fun newKey(): String = List(32) { Random.nextInt(16).toString(16) }.joinToString("")
}
