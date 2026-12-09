package org.bayoumebytes.ledgerflow.core.preferences

import com.russhwolf.settings.NSUserDefaultsSettings
import com.russhwolf.settings.Settings
import platform.Foundation.NSNumber
import platform.Foundation.NSUserDefaults

actual object LocalAppPreferences {
    private const val LANGUAGE_KEY = "preferences:arabic"
    private const val THEME_KEY = "preferences:theme"
    private const val LEGACY_LANGUAGE_KEY = "ledgerflow.preferences.arabic"
    private const val LEGACY_THEME_KEY = "ledgerflow.preferences.theme"
    private val defaults get() = NSUserDefaults.standardUserDefaults

    actual val settings: Settings by lazy { NSUserDefaultsSettings(defaults) }

    actual fun isArabic(): Boolean = settings.getBooleanOrNull(LANGUAGE_KEY) ?: run {
        val value = LocalSqliteStore.read(LANGUAGE_KEY)?.toBooleanStrictOrNull()
            ?: (defaults.objectForKey(LEGACY_LANGUAGE_KEY) as? NSNumber)?.boolValue
            ?: false
        settings.putBoolean(LANGUAGE_KEY, value)
        value
    }

    actual fun setArabic(value: Boolean) {
        settings.putBoolean(LANGUAGE_KEY, value)
    }

    actual fun theme(): String? = settings.getStringOrNull(THEME_KEY) ?: run {
        val value = LocalSqliteStore.read(THEME_KEY) ?: defaults.stringForKey(LEGACY_THEME_KEY)
        value?.also { settings.putString(THEME_KEY, it) }
    }

    actual fun setTheme(value: String) {
        settings.putString(THEME_KEY, value)
    }
}
