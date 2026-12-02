package org.bayoumebytes.ledgerflow.core.preferences

import java.util.prefs.Preferences
import org.bayoumebytes.ledgerflow.core.preferences.LocalSqliteStore

actual object LocalAppPreferences {
    private const val LANGUAGE_KEY = "preferences:arabic"
    private const val THEME_KEY = "preferences:theme"
    private val legacy = Preferences.userRoot().node("org/bayoumebytes/ledgerflow")

    actual fun isArabic(): Boolean = LocalSqliteStore.read(LANGUAGE_KEY)?.toBooleanStrictOrNull()
        ?: legacy.getBoolean("arabic", false).also { LocalSqliteStore.write(LANGUAGE_KEY, it.toString()) }
    actual fun setArabic(value: Boolean) { LocalSqliteStore.write(LANGUAGE_KEY, value.toString()) }
    actual fun theme(): String? = LocalSqliteStore.read(THEME_KEY)
        ?: legacy.get("theme", null)?.also { LocalSqliteStore.write(THEME_KEY, it) }
    actual fun setTheme(value: String) { LocalSqliteStore.write(THEME_KEY, value) }
}
