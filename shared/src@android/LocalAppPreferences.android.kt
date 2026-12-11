package org.bayoumebytes.ledgerflow.core.preferences

import android.content.Context
import com.russhwolf.settings.Settings
import com.russhwolf.settings.SharedPreferencesSettings

fun initializeLocalAppPreferences(context: Context) {
    AppPreferenceContext.context = context.applicationContext
}

actual object LocalAppPreferences {
    private const val LANGUAGE_KEY = "preferences:arabic"
    private const val THEME_KEY = "preferences:theme"
    private val legacy by lazy { AppPreferenceContext.context?.getSharedPreferences("ledgerflow.preferences", Context.MODE_PRIVATE) }

    actual val settings: Settings by lazy {
        val context = checkNotNull(AppPreferenceContext.context) {
            "App preferences were accessed before Android storage initialization"
        }
        SharedPreferencesSettings.Factory(context).create("ledgerflow.preferences")
    }

    actual fun isArabic(): Boolean = settings.getBooleanOrNull(LANGUAGE_KEY) ?: run {
        val value = legacy?.getBoolean("arabic", false) ?: false
        settings.putBoolean(LANGUAGE_KEY, value)
        value
    }

    actual fun setArabic(value: Boolean) {
        settings.putBoolean(LANGUAGE_KEY, value)
    }

    actual fun theme(): String? = settings.getStringOrNull(THEME_KEY) ?: run {
        val value = legacy?.getString("theme", null)
        value?.also { settings.putString(THEME_KEY, it) }
    }

    actual fun setTheme(value: String) {
        settings.putString(THEME_KEY, value)
    }
}

internal object AppPreferenceContext {
    var context: Context? = null
}
