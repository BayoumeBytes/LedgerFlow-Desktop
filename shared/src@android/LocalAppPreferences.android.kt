package org.bayoumebytes.ledgerflow.core.preferences

import android.content.Context
import org.bayoumebytes.ledgerflow.core.preferences.LocalSqliteStore

actual object LocalAppPreferences {
    private const val LANGUAGE_KEY = "preferences:arabic"
    private const val THEME_KEY = "preferences:theme"
    private val legacy by lazy { AppPreferenceContext.context?.getSharedPreferences("ledgerflow.preferences", Context.MODE_PRIVATE) }

    actual fun isArabic(): Boolean = LocalSqliteStore.read(LANGUAGE_KEY)?.toBooleanStrictOrNull()
        ?: legacy?.getBoolean("arabic", false)?.also { LocalSqliteStore.write(LANGUAGE_KEY, it.toString()) }
        ?: false
    actual fun setArabic(value: Boolean) { LocalSqliteStore.write(LANGUAGE_KEY, value.toString()) }
    actual fun theme(): String? = LocalSqliteStore.read(THEME_KEY)
        ?: legacy?.getString("theme", null)?.also { LocalSqliteStore.write(THEME_KEY, it) }
    actual fun setTheme(value: String) { LocalSqliteStore.write(THEME_KEY, value) }
}

internal object AppPreferenceContext {
    var context: Context? = null
}
