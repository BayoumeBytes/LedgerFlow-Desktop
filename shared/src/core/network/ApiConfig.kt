package org.bayoumebytes.ledgerflow.core.network

object ApiConfig {
    val BASE_URL: String = configuredApiBaseUrl("https://81.208.175.114/api/v1").trimEnd('/') + "/"
}
internal expect fun configuredApiBaseUrl(default: String): String
