package org.bayoumebytes.ledgerflow.core.preferences

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeChoice { Light, Dark, System }

data class AppAppearance(
    val theme: ThemeChoice = ThemeChoice.System,
    val arabic: Boolean = false,
)

class AppAppearanceStore {
    private val mutableState = MutableStateFlow(
        AppAppearance(
            theme = ThemeChoice.entries.firstOrNull { it.name == LocalAppPreferences.theme() }
                ?: ThemeChoice.System,
            arabic = LocalAppPreferences.isArabic(),
        )
    )
    val state = mutableState.asStateFlow()

    fun update(theme: ThemeChoice = state.value.theme, arabic: Boolean = state.value.arabic) {
        mutableState.value = AppAppearance(theme, arabic)
        LocalAppPreferences.setTheme(theme.name)
        LocalAppPreferences.setArabic(arabic)
    }
}
