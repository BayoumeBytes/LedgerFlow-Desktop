package org.bayoumebytes.ledgerflow.core.network
internal actual fun configuredApiBaseUrl(default: String): String = System.getProperty("ledger.apiBaseUrl") ?: default
