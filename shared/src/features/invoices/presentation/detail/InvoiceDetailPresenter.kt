package org.example.ktckmp.features.invoices.presentation.detail

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.example.ktckmp.core.network.ApiHttpException
import org.example.ktckmp.features.invoices.data.InvoiceRepository
import org.example.ktckmp.features.invoices.data.dto.VoidInvoiceRequest
import kotlin.random.Random

/** Detail reads and confirmed versioned voiding share a dialog lifetime. */
class InvoiceDetailPresenter(private val repository: InvoiceRepository, private val scope: CoroutineScope) {
    private val mutableState = MutableStateFlow(InvoiceDetailState())
    val state = mutableState.asStateFlow()
    private var request: Job? = null
    private var key = newKey()

    fun load(id: String) {
        if (mutableState.value.voidSubmitting) return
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

    fun cancel() { request?.cancel() }
    private fun newKey(): String = List(32) { Random.nextInt(16).toString(16) }.joinToString("")
}
