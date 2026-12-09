package org.bayoumebytes.ledgerflow.core.preferences

import com.russhwolf.settings.Settings

/** Non-secret, cross-platform preferences. Session credentials belong in the platform SessionStore. */
expect object LocalAppPreferences {
    val settings: Settings
    fun isArabic(): Boolean
    fun setArabic(value: Boolean)
    fun theme(): String?
    fun setTheme(value: String)
}
