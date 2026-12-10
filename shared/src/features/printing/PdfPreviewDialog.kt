package org.bayoumebytes.ledgerflow.features.printing

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.conamobile.pdfkmp.viewer.KmpPdfViewer

@Composable
fun PdfPreviewDialog(document: GeneratedPdf, close: () -> Unit) {
    Dialog(
        onDismissRequest = close,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(Modifier.fillMaxSize()) {
            KmpPdfViewer(
                bytes = document.bytes,
                title = document.title,
                fileName = document.fileName,
                onBack = close,
                showPrint = true,
                showDownload = true,
            )
        }
    }
}
