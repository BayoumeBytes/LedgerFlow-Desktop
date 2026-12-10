package org.bayoumebytes.ledgerflow.features.printing

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.conamobile.pdfkmp.viewer.KmpPdfViewer
import com.conamobile.pdfkmp.viewer.KmpPdfLauncher
import org.bayoumebytes.ledgerflow.getPlatform

@Composable
fun PdfPreviewDialog(document: GeneratedPdf, close: () -> Unit) {
    if (getPlatform().name.startsWith("Java ")) {
        LaunchedEffect(document) {
            KmpPdfLauncher.open(
                bytes = document.bytes,
                title = document.title,
                fileName = document.fileName,
            )
            close()
        }
        return
    }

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
