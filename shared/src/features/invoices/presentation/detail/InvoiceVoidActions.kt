package org.bayoumebytes.ledgerflow.features.invoices.presentation.detail

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.ui.*

@Composable
internal fun InvoiceVoidActions(
    state: InvoiceDetailState, begin: () -> Unit, changeReason: (String) -> Unit,
    cancel: () -> Unit, confirm: () -> Unit, reload: () -> Unit,
) {
    if (state.canVoid) {
        if (!state.voidConfirming) {
            TextButton(begin, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                Text(L("Void invoice"))
            }
        } else Panel(Modifier.fillMaxWidth()) {
            SectionLabel("Confirm void")
            Text(L("Cancel this issued invoice on the server. This action cannot be undone."), color = Muted)
            OutlinedTextField(
                value = state.voidReason, onValueChange = changeReason,
                label = { Text(L("Void reason")) }, modifier = Modifier.fillMaxWidth(),
                enabled = !state.voidSubmitting && !state.voidLocked, minLines = 2,
            )
            if (state.voidSubmitting) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (state.voidLocked && !state.voidSubmitting)
                Text(L("Submission is locked for safe retry. Retry with the same values."), color = Muted)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(confirm, enabled = !state.voidSubmitting, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError)) {
                    Text(L("Confirm void"))
                }
                TextButton(cancel, enabled = !state.voidSubmitting && !state.voidLocked) { Text(L("Cancel")) }
            }
        }
    }
    ErrorText(state.voidError)
    if (state.voidBlocked) TextButton(reload) { Text(L("Reload invoice details")) }
}
