package org.bayoumebytes.ledgerflow.features.printing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.conamobile.pdfkmp.viewer.KmpPdfViewer
import dev.nucleusframework.notification.AuthorizationOption
import dev.nucleusframework.notification.NotificationCenter
import dev.nucleusframework.notification.common.notification
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.dialogs.openFileSaver
import io.github.vinceglb.filekit.path
import io.github.vinceglb.filekit.write
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.bayoumebytes.ledgerflow.app.L
import org.bayoumebytes.ledgerflow.core.ui.ErrorText

/**
 * The viewer's own window, save and print actions are AWT based, which the Nucleus window
 * backend does not support. Save goes through FileKit, printing through the system PDF viewer.
 */
@Composable
internal actual fun PdfPreviewContent(document: GeneratedPdf, close: () -> Unit) {
    val scope = rememberCoroutineScope()
    var error by remember(document) { mutableStateOf<String?>(null) }
    val savedMessage = L("PDF saved")
    val openLabel = L("Open")

    fun run(action: suspend () -> Unit) {
        error = null
        scope.launch {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message ?: e::class.simpleName
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), Arrangement.End) {
            TextButton(onClick = {
                run {
                    val target = FileKit.openFileSaver(
                        suggestedName = document.fileName.removeSuffix(".pdf"),
                        extension = "pdf",
                    ) ?: return@run
                    target.write(document.bytes)
                    notifySaved(File(target.path), savedMessage, openLabel)
                }
            }) { Text(L("Save PDF")) }
            TextButton(onClick = {
                run {
                    withContext(Dispatchers.IO) {
                        val copy = File.createTempFile("ledgerflow-", ".pdf")
                        copy.deleteOnExit()
                        copy.writeBytes(document.bytes)
                        openWithSystem(copy)
                    }
                }
            }) { Text(L("Open to print")) }
        }
        error?.let { ErrorText(it) }
        KmpPdfViewer(
            bytes = document.bytes,
            modifier = Modifier.weight(1f),
            title = document.title,
            fileName = document.fileName,
            onBack = close,
            showShare = false,
            showPrint = false,
            showDownload = false,
        )
    }
}

private val osName = System.getProperty("os.name").lowercase()

private fun openWithSystem(file: File) {
    val command = when {
        osName.startsWith("win") -> listOf("rundll32", "url.dll,FileProtocolHandler", file.absolutePath)
        osName.startsWith("mac") -> listOf("open", file.absolutePath)
        else -> listOf("xdg-open", file.absolutePath)
    }
    ProcessBuilder(command).start()
}

private fun notifySaved(file: File, message: String, openLabel: String) {
    fun send() {
        notification(title = message, message = file.name, onActivated = { openWithSystem(file) }) {
            button(openLabel) { openWithSystem(file) }
        }.send()
    }
    // macOS shows nothing until the user has authorized the app.
    if (osName.startsWith("mac")) {
        NotificationCenter.requestAuthorization(setOf(AuthorizationOption.ALERT)) { granted, _ ->
            if (granted) send()
        }
    } else {
        send()
    }
}
