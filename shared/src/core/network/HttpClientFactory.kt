package org.example.ktckmp.core.network

import io.ktor.client.HttpClient
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.cookies.CookiesStorage
import io.ktor.client.plugins.cookies.HttpCookies
import io.ktor.http.Url
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

internal fun createHttpClient(cookieStorage: CookiesStorage): HttpClient = HttpClient {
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
