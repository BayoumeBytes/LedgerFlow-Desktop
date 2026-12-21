package org.bayoumebytes.ledgerflow.features.payments.presentation.detail

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.network.*
import org.bayoumebytes.ledgerflow.core.ui.*
import org.bayoumebytes.ledgerflow.features.customers.data.dto.OpeningBalanceDto
import org.bayoumebytes.ledgerflow.features.payments.data.PaymentRepository
import org.bayoumebytes.ledgerflow.features.payments.data.dto.AllocatePaymentRequest
import org.bayoumebytes.ledgerflow.features.payments.data.dto.PaymentAllocationInput
import org.bayoumebytes.ledgerflow.features.payments.data.dto.PaymentDetailDto
import org.bayoumebytes.ledgerflow.features.payments.presentation.defaultOpeningAllocation
import org.bayoumebytes.ledgerflow.features.payments.presentation.openingAllocationError
import org.bayoumebytes.ledgerflow.features.payments.presentation.paymentUnits

/** Apply a payment's available credit to the customer's opening balance via POST /payments/:id/allocations. */
@Composable
internal fun ApplyToOpeningDialog(
    payment: PaymentDetailDto, opening: OpeningBalanceDto,
    close: () -> Unit, onSaved: () -> Unit, onStale: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val repository = remember { PaymentRepository(ApiClient.httpClient, ApiConfig.BASE_URL) }
    val available = paymentUnits(payment.unallocatedAmount, payment.currency, enforceReceiptMaximum = false) ?: 0L
    val availableText = payment.unallocatedAmount ?: "0"
    var amount by remember { mutableStateOf(defaultOpeningAllocation(availableText, payment.currency, opening)) }
    var busy by remember { mutableStateOf(false) }
    var locked by remember { mutableStateOf(false) }
    var completed by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var key by remember { mutableStateOf(newIdempotencyKey()) }
    val validation = openingAllocationError(amount, payment.currency, available, opening)
    FormDialog("Apply to opening balance", close, dismissEnabled = !busy) {
        InfoRow("Available credit", moneyOrMissing(payment.unallocatedAmount, payment.currency), true)
        InfoRow("Opening balance remaining", moneyOrMissing(opening.remaining, opening.currency))
        OutlinedTextField(
            amount, { if (!locked) amount = it }, label = { Text(L("Amount applied to opening balance")) },
            modifier = Modifier.fillMaxWidth(), enabled = !locked, singleLine = true,
            isError = validation != null && amount.isNotEmpty(),
        )
        if (amount.isNotEmpty()) ErrorText(validation)
        if (opening.currency != payment.currency) Text(L("The server applies the exchange rate and checks the remaining opening balance."), color = Muted)
        ErrorText(error)
        if (locked && !busy) Text(L("Submission is locked for safe retry. Retry with the same values."), color = Muted)
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        Action("Apply to opening balance", {
            if (!busy && !completed && validation == null) {
                val body = AllocatePaymentRequest(payment.version, listOf(PaymentAllocationInput.toOpeningBalance(amount.trim())))
                val submittedKey = key
                busy = true; locked = true; error = null
                scope.launch {
                    try { repository.allocate(payment.id, body, submittedKey); completed = true; busy = false; onSaved() }
                    catch (e: CancellationException) { throw e } catch (e: Exception) {
                        busy = false
                        val http = e as? ApiHttpException
                        val detail = http?.problem?.detail.orEmpty()
                        val definite = http != null && http.statusCode in 400..499 && http.statusCode != 429
                        // A definite refusal can be corrected, so it needs a new key; a lost response keeps this one.
                        if (definite) { key = newIdempotencyKey(); locked = false }
                        when {
                            http?.statusCode == 404 -> error = "This customer has no payable opening balance."
                            http?.statusCode == 409 && detail.contains("outstanding opening balance", true) ->
                                error = "The amount applied exceeds the outstanding opening balance."
                            http?.statusCode == 409 && detail.contains("available payment funds", true) ->
                                error = "The amount applied exceeds the available payment funds."
                            // Any other 409 is a stale payment version: reload it and ask for a retry.
                            http?.statusCode == 409 -> onStale()
                            http != null -> error = detail.ifBlank { e.message ?: "Could not apply payment." }
                            else -> error = "Network error. Check your connection and retry; the payment will not be applied twice."
                        }
                    }
                }
            }
        }, enabled = !busy && validation == null)
    }
}
