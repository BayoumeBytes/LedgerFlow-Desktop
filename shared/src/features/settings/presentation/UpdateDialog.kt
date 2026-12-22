package org.bayoumebytes.ledgerflow.features.settings.presentation

import org.bayoumebytes.ledgerflow.app.L
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable

@Composable
fun UpdateDialog(
    updateInfo: UpdateInfo,
    currentVersion: String,
    onDismiss: () -> Unit,
    onDownload: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = L("Update available")) },
        text = { Text(text = L("Version") + " ${updateInfo.version} " + L("is available.") + " " + L("You're on") + " $currentVersion.\n${updateInfo.releaseNotes ?: ""}") },
        confirmButton = { TextButton(onClick = onDownload) { Text(L("Download")) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(L("Later")) } },
    )
}
