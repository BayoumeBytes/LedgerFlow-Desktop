package org.bayoumebytes.ledgerflow

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Shows an "update available" dialog with Download and Later actions.
 *
 * - Download opens the download URL in the browser.
 * - Later dismisses the dialog until the next app launch.
 */
@Composable
fun UpdateDialog(
    updateInfo: UpdateInfo,
    onDismiss: () -> Unit,
    onDownload: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Update available") },
        text = {
            Text(
                text = "Version ${updateInfo.version} is available.\n${updateInfo.releaseNotes ?: ""}",
                modifier = Modifier.fillMaxSize(),
            )
        },
        confirmButton = {
            TextButton(onClick = onDownload) { Text(text = "Download") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(text = "Later") }
        },
    )
}
