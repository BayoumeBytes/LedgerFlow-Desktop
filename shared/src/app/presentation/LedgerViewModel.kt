package org.bayoumebytes.ledgerflow.app.presentation

import androidx.lifecycle.ViewModel
import org.bayoumebytes.ledgerflow.core.preferences.AppAppearanceStore
import org.bayoumebytes.ledgerflow.core.preferences.ThemeChoice

class LedgerViewModel : ViewModel() {
    private val appearance = AppAppearanceStore()
    val state = appearance.state

    fun preferences(theme: ThemeChoice = state.value.theme, arabic: Boolean = state.value.arabic) {
        appearance.update(theme, arabic)
    }
}
