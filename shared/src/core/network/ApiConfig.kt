package org.bayoumebytes.ledgerflow.core.network

object ApiConfig {
    /** Used by every target unless a development build overrides it. */
    internal const val PRODUCTION_BASE_URL: String = "https://api.tryledgerflow.com/api/v1"

    val BASE_URL: String
        get() = configuredApiBaseUrl(PRODUCTION_BASE_URL).trimEnd('/') + "/"
}

/**
 * Returns the API base URL for the current platform and build type.
 *
 * Implementations should prefer an explicit runtime override (for example a
 * system property) and fall back to a localhost URL in development builds.
 */
internal expect fun configuredApiBaseUrl(default: String): String
