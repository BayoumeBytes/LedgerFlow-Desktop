package org.bayoumebytes.ledgerflow

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import io.github.vinceglb.filekit.FileKit
import org.bayoumebytes.ledgerflow.app.App
import org.bayoumebytes.ledgerflow.app.AppName
import org.bayoumebytes.ledgerflow.app.CompactDesktop

fun main() = application {
    FileKit.init(appId = "org.bayoumebytes.ledgerflow")
    Window(
        onCloseRequest = ::exitApplication,
        title = AppName,
        state = rememberWindowState(
            placement = WindowPlacement.Maximized,
            width = 1360.dp,
            height = 900.dp,
        ),
    ) {
        CompactDesktop { App() }
    }
}
