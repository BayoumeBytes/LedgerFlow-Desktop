package org.bayoumebytes.ledgerflow.core.preferences

import com.russhwolf.settings.ExperimentalSettingsImplementation
import com.russhwolf.settings.PreferencesSettings
import com.russhwolf.settings.Settings
import java.util.prefs.Preferences

actual object LocalAppPreferences {
    private const val LANGUAGE_KEY = "preferences:arabic"
    private const val THEME_KEY = "preferences:theme"
    private val legacy = Preferences.userRoot().node("org/bayoumebytes/ledgerflow")

    @OptIn(ExperimentalSettingsImplementation::class)
    actual val settings: Settings by lazy { PreferencesSettings(legacy) }

    actual fun isArabic(): Boolean = settings.getBooleanOrNull(LANGUAGE_KEY) ?: run {
        val value = LocalSqliteStore.read(LANGUAGE_KEY)?.toBooleanStrictOrNull()
            ?: legacy.getBoolean("arabic", false)
        settings.putBoolean(LANGUAGE_KEY, value)
        value
    }

    actual fun setArabic(value: Boolean) {
        settings.putBoolean(LANGUAGE_KEY, value)
    }

    actual fun theme(): String? = settings.getStringOrNull(THEME_KEY) ?: run {
        val value = LocalSqliteStore.read(THEME_KEY) ?: legacy.get("theme", null)
        value?.also { settings.putString(THEME_KEY, it) }
    }

    actual fun setTheme(value: String) {
        settings.putString(THEME_KEY, value)
    }
}
