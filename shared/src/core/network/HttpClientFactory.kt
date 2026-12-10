package org.bayoumebytes.ledgerflow.core.network

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.cookies.CookiesStorage
import io.ktor.client.plugins.cookies.HttpCookies
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import androidx.compose.ui.text.AnnotationType.Url

internal fun createHttpClient(cookieStorage: CookiesStorage): HttpClient = HttpClient(platformEngine()) {
    followRedirects = false
    install(HttpTimeout) { requestTimeoutMillis = 20_000; connectTimeoutMillis = 10_000; socketTimeoutMillis = 20_000 }
    install(ContentNegotiation) {
        json(Json { prettyPrint = true; ignoreUnknownKeys = true })
    }
    install(HttpCookies) { storage = cookieStorage }
}

/** One client and one cookie jar for authentication and every business feature. */
internal object ApiClient {
    val sessionCookies = PersistentCookiesStorage(
        Url(ApiConfig.BASE_URL),
        createSessionStore(ApiConfig.BASE_URL),
    )
    val httpClient = createHttpClient(sessionCookies)
}
