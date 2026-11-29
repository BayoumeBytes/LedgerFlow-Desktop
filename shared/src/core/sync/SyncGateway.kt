package org.bayoumebytes.ledgerflow.core.sync

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.*
import io.ktor.http.*
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonElement
import org.bayoumebytes.ledgerflow.core.network.requireApiSuccess
import org.bayoumebytes.ledgerflow.core.offline.AuthoritativeRead

interface SyncGateway {
    suspend fun status(): SyncStatusDto
    suspend fun bootstrap(): BootstrapDto
    suspend fun feed(endpoint: String, after: String?): FeedPage
    suspend fun detail(path: String): JsonObject?
    suspend fun projection(path: String): JsonElement? = detail(path)
    suspend fun events(after: String): EventPage
}
class HttpSyncGateway(private val client: HttpClient, baseUrl: String) : SyncGateway {
    private val base = Url(baseUrl)
    private val root = baseUrl.trimEnd('/')
    private fun safe(path: String): String {
        val url = Url(if (path.startsWith("http")) path else "${base.protocol.name}://${base.host}:${base.port}${if (path.startsWith('/')) path else "/$path"}")
        require(url.protocol == base.protocol && url.host == base.host && url.port == base.port && url.encodedPath.startsWith(base.encodedPath.trimEnd('/') + "/")) { "Unsafe advertised sync route" }
        require(url.user.isNullOrEmpty() && url.password.isNullOrEmpty())
        return url.toString()
    }
    override suspend fun status(): SyncStatusDto {
        val response = client.get("$root/sync/status") { attributes.put(AuthoritativeRead, true) }
        response.requireApiSuccess("Could not read synchronization status")
        return response.body()
    }
    override suspend fun bootstrap(): BootstrapDto {
        val response = client.get("$root/sync/bootstrap") { attributes.put(AuthoritativeRead, true) }
        response.requireApiSuccess("Could not start synchronization")
        return response.body()
    }
    override suspend fun feed(endpoint: String, after: String?): FeedPage {
        val response = client.get(safe(endpoint)) { attributes.put(AuthoritativeRead, true); parameter("limit", 50); if (after != null) parameter("after", after) }
        response.requireApiSuccess("Could not load synchronization feed")
        return response.body()
    }
    override suspend fun detail(path: String): JsonObject? {
        val response = client.get(safe(path)) { attributes.put(AuthoritativeRead, true) }
        if (response.status == HttpStatusCode.NotFound) return null
        response.requireApiSuccess("Could not refresh cached record")
        return response.body()
    }
    override suspend fun projection(path: String): JsonElement? {
        val response = client.get(safe(path)) { attributes.put(AuthoritativeRead, true) }
        if (response.status == HttpStatusCode.NotFound) return null
        response.requireApiSuccess("Could not refresh cached projection")
        return response.body()
    }
    override suspend fun events(after: String): EventPage {
        val response = client.get("$root/sync/events") { attributes.put(AuthoritativeRead, true); parameter("after", after); parameter("limit", 50) }
        response.requireApiSuccess("Could not replay synchronization events")
        return response.body()
    }
}
