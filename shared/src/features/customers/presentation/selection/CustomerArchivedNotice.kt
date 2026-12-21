package org.bayoumebytes.ledgerflow.features.customers.presentation.selection

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.ui.*
import org.bayoumebytes.ledgerflow.features.customers.data.CUSTOMER_ARCHIVED_MESSAGE

/** Inline warning for invoice and payment forms whose customer is archived, with a restore shortcut. */
@Composable
fun CustomerArchivedNotice(state: CustomerPickerState, onRestore: () -> Unit) {
    if (!state.selectedArchived) return
    Panel(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ErrorText(CUSTOMER_ARCHIVED_MESSAGE)
            ErrorText(state.restoreError)
            if (state.restoring) LinearProgressIndicator(Modifier.fillMaxWidth())
            OutlinedButton(onRestore, enabled = !state.restoring) { Text(L("Restore customer")) }
        }
    }
}
