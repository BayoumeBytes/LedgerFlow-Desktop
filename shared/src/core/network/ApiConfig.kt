package org.bayoumebytes.ledgerflow.core.network

object ApiConfig {
    val BASE_URL: String = configuredApiBaseUrl("https://ledger-flow-rust.vercel.app/api/v1/").trimEnd('/') + "/"
}
internal expect fun configuredApiBaseUrl(default: String): String
