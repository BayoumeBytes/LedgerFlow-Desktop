package org.bayoumebytes.ledgerflow.features.printing

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
fun PdfPreviewDialog(document: GeneratedPdf, close: () -> Unit) {
    Dialog(
        onDismissRequest = close,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(Modifier.fillMaxSize()) {
            PdfPreviewContent(document, close)
        }
    }
}

@Composable
internal expect fun PdfPreviewContent(document: GeneratedPdf, close: () -> Unit)
