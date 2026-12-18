package org.bayoumebytes.ledgerflow.app

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp

/** Scale applied on laptop-sized windows such as 1366x768. Lower is denser. */
private const val SmallWindowScale = 0.85f

/** Mouse-sized controls, and a smaller overall scale when the window is small. */
@Composable
fun CompactDesktop(content: @Composable () -> Unit) {
    BoxWithConstraints {
        val density = LocalDensity.current
        val scale = if (maxWidth < 1440.dp || maxHeight < 800.dp) SmallWindowScale else 1f
        CompositionLocalProvider(
            LocalDensity provides Density(density.density * scale, density.fontScale),
            LocalMinimumInteractiveComponentSize provides 0.dp,
            content = content,
        )
    }
}
