package org.bayoumebytes.ledgerflow

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import io.github.vinceglb.filekit.FileKit
import org.bayoumebytes.ledgerflow.app.App
import org.bayoumebytes.ledgerflow.app.AppName

fun main() = application {
    FileKit.init(appId = "org.bayoumebytes.ledgerflow")

    val checker = remember { UpdateChecker(checkUrl = "https://your-server.com/api/desktop/update") }
    val updateInfoState = remember { mutableStateOf<UpdateInfo?>(null) }

    LaunchedEffect(Unit) {
        updateInfoState.value = checker.checkForUpdates()
    }

    Window(
        onCloseRequest = ::exitApplication,
        title = AppName,
        state = rememberWindowState(
            placement = WindowPlacement.Maximized,
            width = 1360.dp,
            height = 900.dp,
        ),
    ) {
        App()
        val updateInfo = updateInfoState.value
        if (updateInfo != null) {
            UpdateDialog(
                updateInfo = updateInfo,
                onDismiss = { updateInfoState.value = null },
                onDownload = { checker.openBrowser(updateInfo.downloadUrl) }
            )
        }
    }
}
