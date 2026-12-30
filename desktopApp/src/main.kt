package org.bayoumebytes.ledgerflow

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.rememberWindowState
import dev.nucleusframework.application.aotTraining
import dev.nucleusframework.application.nucleusApplication
import dev.nucleusframework.window.material.MaterialDecoratedWindow
import dev.nucleusframework.window.material.MaterialTitleBar
import io.github.vinceglb.filekit.FileKit
import org.bayoumebytes.ledgerflow.app.App
import org.bayoumebytes.ledgerflow.app.AppName
import org.bayoumebytes.ledgerflow.app.CompactDesktop
import kotlin.time.Duration.Companion.seconds

fun main(args: Array<String>) {
    // Set before nucleusApplication so FileKit keeps the app id it has always used.
    FileKit.init(appId = "org.bayoumebytes.ledgerflow")
    nucleusApplication(args) {
        aotTraining(duration = 45.seconds)

        // The title bar lives outside App's theme, so App reports its color scheme up.
        val systemDark = isSystemInDarkTheme()
        var appColors by remember { mutableStateOf<ColorScheme?>(null) }
        MaterialTheme(colorScheme = appColors ?: if (systemDark) darkColorScheme() else lightColorScheme()) {
            MaterialDecoratedWindow(
                onCloseRequest = ::exitApplication,
                title = AppName,
                state = rememberWindowState(
                    placement = WindowPlacement.Maximized,
                    width = 1360.dp,
                    height = 900.dp,
                ),
            ) {
                MaterialTitleBar { Text(AppName) }
                CompactDesktop { App(onColorScheme = { appColors = it }) }
            }
        }
    }
}
