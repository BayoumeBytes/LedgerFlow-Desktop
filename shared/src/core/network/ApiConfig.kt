package org.example.ktckmp.core.network

import io.ktor.client.HttpClient
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.cookies.HttpCookies
import io.ktor.http.Url
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json


object ApiConfig {
    const val BASE_URL = "https://ledger-flow-rust.vercel.app/api/v1/"

    internal val sessionCookies = PersistentCookiesStorage(
        Url(BASE_URL),
        createSessionStore(BASE_URL),
    )
    internal val authHttpClient = HttpClient {
        install(ContentNegotiation) {

            json(Json {
                prettyPrint = true
                ignoreUnknownKeys = true
            })
        }
        install(HttpCookies) {
            storage = sessionCookies
        }
    }
}
