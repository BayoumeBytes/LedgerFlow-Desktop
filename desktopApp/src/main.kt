package org.bayoumebytes.ledgerflow

import org.bayoumebytes.ledgerflow.app.App
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.rememberWindowState
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application

fun main() = application {
    Window(onCloseRequest = ::exitApplication, title = "LedgerDesk", state = rememberWindowState(width = 1360.dp, height = 900.dp)) {
        App()
    }
}
