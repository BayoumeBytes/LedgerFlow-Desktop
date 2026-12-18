package org.bayoumebytes.ledgerflow.core.network
internal actual fun configuredApiBaseUrl(default: String): String =
    System.getProperty("ledger.apiBaseUrl")
        ?: System.getenv("LEDGER_API_BASE_URL")
        ?: default
