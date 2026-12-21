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
import org.bayoumebytes.ledgerflow.features.payments.data.PaymentRepository
import org.bayoumebytes.ledgerflow.features.payments.data.dto.PaymentDetailDto
import org.bayoumebytes.ledgerflow.features.payments.data.dto.ReversalResponseDto

@Composable
internal fun PaymentReversalDialog(payment: PaymentDetailDto, close: () -> Unit, onSaved: (ReversalResponseDto?) -> Unit) {
    val scope = rememberCoroutineScope()
    val repository = remember { PaymentRepository(ApiClient.httpClient, ApiConfig.BASE_URL) }
    var reason by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("ERRONEOUS_RECEIPT") }
    var busy by remember { mutableStateOf(false) }
    var locked by remember { mutableStateOf(false) }
    var blocked by remember { mutableStateOf(false) }
    var completed by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var key by remember { mutableStateOf(newIdempotencyKey()) }
    FormDialog("Reverse payment", close, dismissEnabled = !busy) {
        Text(L("This reverses the full receipt on the server. A reason is required."), color = Muted)
        if (!locked) {
            val codes = listOf("ERRONEOUS_RECEIPT", "DUPLICATE_RECEIPT", "WRONG_CUSTOMER", "OTHER")
            val labels = listOf("Erroneous receipt", "Duplicate receipt", "Wrong customer", "Other")
            SelectField("Reason", labels[codes.indexOf(code)], labels, { if (!locked) code = codes[it] })
        }
        OutlinedTextField(reason, { if (!locked) reason = it }, label = { Text(L("Reason")) }, modifier = Modifier.fillMaxWidth(), enabled = !locked, minLines = 2)
        ErrorText(error)
        if (locked && !busy && !blocked) Text(L("Submission is locked for safe retry. Retry with the same values."), color = Muted)
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        Button(
            onClick = {
                if (!busy && !completed && !blocked) {
                    if (reason.trim().length !in 3..1000) error = "Enter a reason of 3 to 1000 characters."
                    else {
                        val submittedReason = reason.trim()
                        val submittedCode = code
                        val submittedKey = key
                        busy = true; locked = true; error = null
                        scope.launch {
                            try { val result = repository.reverse(payment, null, submittedReason, submittedCode, submittedKey); completed = true; busy = false; onSaved(result) }
                            catch (e: CancellationException) { throw e } catch (e: Exception) {
                                busy = false
                                val known = e is ApiHttpException && e.statusCode in 400..499
                                blocked = e is ApiHttpException && e.statusCode in listOf(404, 409)
                                locked = !known || blocked
                                if (known) key = newIdempotencyKey()
                                error = if (blocked) "Payment changed. Close this form and reload the receipt." else (e as? ApiHttpException)?.problem?.detail ?: e.message ?: "Could not reverse payment."
                            }
                        }
                    }
                }
            }, enabled = !busy && !blocked,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError),
        ) { Text(L("Confirm reversal")) }
    }
}
