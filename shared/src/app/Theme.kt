package org.bayoumebytes.ledgerflow.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import org.bayoumebytes.ledgerflow.core.preferences.ThemeChoice
import org.bayoumebytes.ledgerflow.resources.*
import org.jetbrains.compose.resources.Font

@Composable
fun LedgerTheme(choice: ThemeChoice, arabic: Boolean, content: @Composable () -> Unit) {
    val dark = choice == ThemeChoice.Dark || choice == ThemeChoice.System && isSystemInDarkTheme()
    val colors =
        if (dark)
            darkColorScheme(
                primary = Color(0xFF71C6B7),
                onPrimary = Color(0xFF00382F),
                background = Color(0xFF151C23),
                surface = Color(0xFF1D2630),
                onSurface = Color(0xFFE3E9EE),
                onSurfaceVariant = Color(0xFFACB7C2),
                outlineVariant = Color(0xFF34404D),
                surfaceVariant = Color(0xFF28343F),
            )
        else
            lightColorScheme(
                primary = Color(0xFF137C70),
                onPrimary = Color.White,
                background = Color(0xFFF7F8FA),
                surface = Color.White,
                onSurface = Color(0xFF1D2B3A),
                onSurfaceVariant = Color(0xFF546473),
                outlineVariant = Color(0xFFE6EAED),
                surfaceVariant = Color(0xFFF1F4F5),
            )
    val font =
        if (arabic)
            FontFamily(
                Font(Res.font.noto_sans_arabic_regular, FontWeight.Normal),
                Font(Res.font.noto_sans_arabic_medium, FontWeight.Medium),
                Font(Res.font.noto_sans_arabic_semibold, FontWeight.SemiBold),
                Font(Res.font.noto_sans_arabic_bold, FontWeight.Bold),
            )
        else FontFamily(Font(Res.font.ledger_sans))
    val base = Typography()
    // Letter spacing breaks the joins between Arabic letters.
    fun TextStyle.ledger() =
        copy(fontFamily = font, letterSpacing = if (arabic) 0.sp else letterSpacing)
    MaterialTheme(
        colorScheme = colors,
        typography =
            Typography(
                displayLarge = base.displayLarge.ledger(),
                headlineLarge = base.headlineLarge.ledger(),
                headlineMedium = base.headlineMedium.ledger(),
                headlineSmall = base.headlineSmall.ledger().copy(fontSize = 25.sp),
                titleLarge = base.titleLarge.ledger(),
                titleMedium = base.titleMedium.ledger(),
                titleSmall = base.titleSmall.ledger(),
                bodyLarge = base.bodyLarge.ledger().copy(fontSize = 14.sp),
                bodyMedium = base.bodyMedium.ledger().copy(fontSize = 13.sp),
                bodySmall = base.bodySmall.ledger().copy(fontSize = 12.sp),
                labelLarge = base.labelLarge.ledger(),
                labelMedium = base.labelMedium.ledger(),
                labelSmall = base.labelSmall.ledger(),
            ),
        content = content,
    )
}
