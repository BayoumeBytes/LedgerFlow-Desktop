package org.bayoumebytes.ledgerflow.core.preferences

import platform.Foundation.NSNumber
import platform.Foundation.NSUserDefaults

actual object LocalAppPreferences {
    private const val LANGUAGE_KEY = "preferences:arabic"
    private const val THEME_KEY = "preferences:theme"
    private const val LEGACY_LANGUAGE_KEY = "ledgerflow.preferences.arabic"
    private const val LEGACY_THEME_KEY = "ledgerflow.preferences.theme"
    private val defaults get() = NSUserDefaults.standardUserDefaults

    actual fun isArabic(): Boolean = LocalSqliteStore.read(LANGUAGE_KEY)?.toBooleanStrictOrNull() ?: run {
        val value = (defaults.objectForKey(LEGACY_LANGUAGE_KEY) as? NSNumber)?.boolValue ?: false
        LocalSqliteStore.write(LANGUAGE_KEY, value.toString())
        value
    }
    actual fun setArabic(value: Boolean) { LocalSqliteStore.write(LANGUAGE_KEY, value.toString()) }
    actual fun theme(): String? = LocalSqliteStore.read(THEME_KEY) ?: defaults.stringForKey(LEGACY_THEME_KEY)?.also {
        LocalSqliteStore.write(THEME_KEY, it)
    }
    actual fun setTheme(value: String) { LocalSqliteStore.write(THEME_KEY, value) }
}
