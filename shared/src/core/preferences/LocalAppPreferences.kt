package org.bayoumebytes.ledgerflow.core.preferences

/** Small cross-platform store for preferences that must survive auth/view-model recreation. */
expect object LocalAppPreferences {
    fun isArabic(): Boolean
    fun setArabic(value: Boolean)
    fun theme(): String?
    fun setTheme(value: String)
}
