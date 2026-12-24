package org.bayoumebytes.ledgerflow.features.printing

import androidx.compose.runtime.Composable
import com.conamobile.pdfkmp.viewer.KmpPdfViewer

@Composable
internal actual fun PdfPreviewContent(document: GeneratedPdf, close: () -> Unit) {
    KmpPdfViewer(
        bytes = document.bytes,
        title = document.title,
        fileName = document.fileName,
        onBack = close,
        showPrint = true,
        showDownload = true,
    )
}
