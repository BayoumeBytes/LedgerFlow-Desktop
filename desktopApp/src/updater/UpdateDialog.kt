package updater

import androidx.compose.runtime.Composable
import jdk.internal.org.commonmark.node.Text
import org.bayoumebytes.ledgerflow.updater.UpdateInfo

@Composable
fun UpdateDialog(
    updateInfo: UpdateInfo,
    onDismiss: () -> Unit,
    onDownload: () -> Unit
) {
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Update available") },
        text = { Text(text = "Version ${updateInfo.version} is available. You're on $currentVersion.\n${updateInfo.releaseNotes ?: ""}") },
        confirmButton = { TextButton(onClick = onDownload) { Text("Download") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Later") } },
    )
}
