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
                primary = Color(0xFF5FBFAE),
                onPrimary = Color(0xFF00332C),
                primaryContainer = Color(0xFF1F3A37),
                onPrimaryContainer = Color(0xFFB7E8DF),
                secondary = Color(0xFFA9C4BF),
                onSecondary = Color(0xFF17302C),
                secondaryContainer = Color(0xFF263A38),
                onSecondaryContainer = Color(0xFFD3E8E4),
                background = Color(0xFF121417),
                onBackground = Color(0xFFE4E6E9),
                surface = Color(0xFF1A1D21),
                onSurface = Color(0xFFE4E6E9),
                surfaceVariant = Color(0xFF23272D),
                onSurfaceVariant = Color(0xFFA3AAB3),
                surfaceTint = Color(0xFF5FBFAE),
                outline = Color(0xFF6E7681),
                outlineVariant = Color(0xFF2A2F36),
                surfaceContainerLowest = Color(0xFF0F1113),
                surfaceContainerLow = Color(0xFF1A1D21),
                surfaceContainer = Color(0xFF1E2126),
                surfaceContainerHigh = Color(0xFF23272D),
                surfaceContainerHighest = Color(0xFF2A2F36),
                error = Color(0xFFF2A7A3),
                onError = Color(0xFF4A0F0E),
            )
        else
            lightColorScheme(
                primary = Color(0xFF12766A),
                onPrimary = Color(0xFFFFFFFF),
                primaryContainer = Color(0xFFD5EFEA),
                onPrimaryContainer = Color(0xFF07433B),
                secondary = Color(0xFF45635E),
                onSecondary = Color(0xFFFFFFFF),
                secondaryContainer = Color(0xFFE0EEEB),
                onSecondaryContainer = Color(0xFF1C3531),
                background = Color(0xFFF6F7F8),
                onBackground = Color(0xFF1C2430),
                surface = Color(0xFFFFFFFF),
                onSurface = Color(0xFF1C2430),
                surfaceVariant = Color(0xFFF0F2F4),
                onSurfaceVariant = Color(0xFF55606E),
                surfaceTint = Color(0xFF12766A),
                outline = Color(0xFF7A8491),
                outlineVariant = Color(0xFFE4E7EB),
                surfaceContainerLowest = Color(0xFFFFFFFF),
                surfaceContainerLow = Color(0xFFFAFBFC),
                surfaceContainer = Color(0xFFF5F6F8),
                surfaceContainerHigh = Color(0xFFF0F2F4),
                surfaceContainerHighest = Color(0xFFE9ECEF),
                error = Color(0xFFB3261E),
                onError = Color(0xFFFFFFFF),
            )
    val font =
        if (arabic)
            FontFamily(
                Font(Res.font.noto_sans_arabic_regular, FontWeight.Normal),
                Font(Res.font.noto_sans_arabic_medium, FontWeight.Medium),
                Font(Res.font.noto_sans_arabic_semibold, FontWeight.SemiBold),
                Font(Res.font.noto_sans_arabic_bold, FontWeight.Bold),
            )
        else
            FontFamily(
                Font(Res.font.inter_regular, FontWeight.Normal),
                Font(Res.font.inter_medium, FontWeight.Medium),
                Font(Res.font.inter_semibold, FontWeight.SemiBold),
                Font(Res.font.inter_bold, FontWeight.Bold),
            )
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
                headlineSmall = base.headlineSmall.ledger().copy(fontSize = 24.sp),
                titleLarge = base.titleLarge.ledger(),
                titleMedium = base.titleMedium.ledger().copy(fontSize = 16.sp),
                titleSmall = base.titleSmall.ledger().copy(fontSize = 14.sp),
                bodyLarge = base.bodyLarge.ledger().copy(fontSize = 15.sp),
                bodyMedium = base.bodyMedium.ledger().copy(fontSize = 14.sp),
                bodySmall = base.bodySmall.ledger().copy(fontSize = 13.sp),
                labelLarge = base.labelLarge.ledger().copy(fontSize = 14.sp),
                labelMedium = base.labelMedium.ledger().copy(fontSize = 13.sp),
                labelSmall = base.labelSmall.ledger().copy(fontSize = 12.sp),
            ),
        content = content,
    )
}
