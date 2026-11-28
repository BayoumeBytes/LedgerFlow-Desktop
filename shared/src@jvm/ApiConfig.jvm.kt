package org.example.ktckmp.core.network
internal actual fun configuredApiBaseUrl(default: String): String = System.getProperty("ledger.apiBaseUrl") ?: default
