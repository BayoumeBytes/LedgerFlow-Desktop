package org.bayoumebytes.ledgerflow.core.network

import android.content.Context
import android.content.pm.ApplicationInfo

/**
 * 10.0.2.2 is the host machine's localhost as seen from the Android emulator.
 * For a physical device use your computer's LAN IP here, or run
 * `adb reverse tcp:8000 tcp:8000` and change the host to `localhost`.
 */
private const val DEVELOPMENT_BASE_URL = "https://ledger-flow-tan-three.vercel.app/api/v1"

private var applicationContext: Context? = null

/** Call once from Application.onCreate(). */
fun initializeApiConfig(context: Context) {
    applicationContext = context.applicationContext
}

internal actual fun configuredApiBaseUrl(default: String): String {
    val isDebuggable = applicationContext
        ?.applicationInfo
        ?.let { it.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0 }
        ?: false

    return if (isDebuggable) DEVELOPMENT_BASE_URL else default
}
