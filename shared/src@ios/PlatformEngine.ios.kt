package org.bayoumebytes.ledgerflow.core.network
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.darwin.Darwin
internal actual fun platformEngine(): HttpClientEngine = Darwin.create {
    configureSession {
        HTTPCookieStorage = null
        HTTPShouldSetCookies = false
        waitsForConnectivity = false
    }
}
