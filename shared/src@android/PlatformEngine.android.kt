package org.bayoumebytes.ledgerflow.core.network
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
internal actual fun platformEngine(): HttpClientEngine = OkHttp.create {
    config {
        retryOnConnectionFailure(false)
        followRedirects(false)
        followSslRedirects(false)
    }
}
