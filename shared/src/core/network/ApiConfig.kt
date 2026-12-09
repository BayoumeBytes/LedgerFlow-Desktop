package org.bayoumebytes.ledgerflow.core.network

object ApiConfig {
    val BASE_URL: String = configuredApiBaseUrl("https://api.tryledgerflow.com/api/v1").trimEnd('/') + "/"
}
internal expect fun configuredApiBaseUrl(default: String): String
