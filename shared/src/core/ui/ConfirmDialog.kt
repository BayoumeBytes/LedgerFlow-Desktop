package org.bayoumebytes.ledgerflow.core.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import org.bayoumebytes.ledgerflow.app.L

/** Small confirmation prompt for actions that change availability but keep their data. */
@Composable
fun ConfirmDialog(title: String, message: String, confirmLabel: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(L(title)) },
        text = { Text(L(message)) },
        confirmButton = { TextButton(onConfirm) { Text(L(confirmLabel)) } },
        dismissButton = { TextButton(onDismiss) { Text(L("Cancel")) } },
    )
}
