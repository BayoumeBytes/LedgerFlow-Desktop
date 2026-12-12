package org.bayoumebytes.ledgerflow.core.network

import io.ktor.client.plugins.cookies.CookiesStorage
import io.ktor.client.plugins.cookies.matches
import io.ktor.http.Cookie
import io.ktor.http.Url
import io.ktor.util.date.GMTDate
import io.ktor.util.date.getTimeMillis
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** A cookie jar restricted to one backend origin, persisting only cookies with an expiry. */
class PersistentCookiesStorage(
    private val backend: Url,
    private val store: SessionStore,
    private val clock: () -> Long = { getTimeMillis() },
) : CookiesStorage {
    @Serializable
    private data class Entry(val cookie: Cookie, val hostOnly: Boolean)

    private val mutex = Mutex()
    private var loaded = false
    private var entries = emptyList<Entry>()

    override suspend fun get(requestUrl: Url): List<Cookie> = mutex.withLock {
        if (!sameOrigin(requestUrl)) return@withLock emptyList()
        load()
        val valid = entries.filter { !expired(it.cookie) }
        if (valid.size != entries.size) {
            persist(valid)
            entries = valid
        }
        entries.filter {
            (!it.hostOnly || it.cookie.domain == requestUrl.host.lowercase()) &&
                    it.cookie.matches(requestUrl)
        }.map { it.cookie }
    }

    override suspend fun addCookie(requestUrl: Url, cookie: Cookie) = mutex.withLock {
        if (!sameOrigin(requestUrl) || cookie.name.isBlank()) return@withLock
        load()
        if (cookie.name == "__Host-session" && (!cookie.secure || cookie.path != "/" || cookie.domain != null || requestUrl.protocol.name != "https")) return@withLock
        val domain = cookie.domain?.trimStart('.')?.lowercase() ?: requestUrl.host.lowercase()
        if (domain != backend.host.lowercase() && !backend.host.lowercase().endsWith(".$domain")) {
            return@withLock
        }
        // Authentication cookies are shared by /auth/session and /companies.
        // If the server omits Path, the browser default would scope the cookie
        // to the login endpoint directory (for example /auth), which makes
        // login appear successful but causes company creation to be unauthenticated.
        val path = if (cookie.name in setOf("session", "__Host-session")) "/"
        else cookie.path?.takeIf { it.startsWith('/') }
            ?: requestUrl.encodedPath.substringBeforeLast('/', "").ifEmpty { "/" }
        val normalized = cookie.copy(
            domain = domain,
            path = path,
            // Preserve the original deadline across process restarts.
            expires = cookie.maxAge?.let { GMTDate(clock() + it.toLong() * 1_000) }
                ?: cookie.expires ?: if (cookie.name in setOf("session", "__Host-session")) GMTDate(clock() + 86_400_000L) else null,
            maxAge = null,
        )
        val deadline = if (cookie.name in setOf("session", "__Host-session"))
            normalized.copy(expires = GMTDate(minOf(normalized.expires?.timestamp ?: Long.MAX_VALUE, clock() + 86_400_000L))) else normalized
        val previous = entries.find { it.cookie.name == normalized.name && it.cookie.domain == domain && it.cookie.path == path }
        val fixed = if (cookie.name in setOf("session", "__Host-session") && previous?.cookie?.expires != null && deadline.expires != null)
            deadline.copy(expires = GMTDate(minOf(previous.cookie.expires!!.timestamp, deadline.expires!!.timestamp))) else deadline
        val updated = entries.filterNot {
            expired(it.cookie) ||
                    (it.cookie.name == normalized.name && it.cookie.domain == domain && it.cookie.path == path)
        }.toMutableList()
        if (!expired(fixed)) updated.add(Entry(fixed, cookie.domain.isNullOrBlank()))
        persist(updated)
        entries = updated
    }

    suspend fun clear() = mutex.withLock {
        entries = emptyList()
        loaded = true
        accessStore { store.clear() }
    }

    private suspend fun load() {
        if (loaded) return
        val saved = accessStore { store.read() }
        entries = if (saved == null) emptyList() else try {
            Json.decodeFromString<List<Entry>>(saved).filter {
                it.cookie.expires != null && !expired(it.cookie)
            }
        } catch (_: SerializationException) {
            accessStore { store.clear() }
            emptyList()
        } catch (_: IllegalArgumentException) {
            accessStore { store.clear() }
            emptyList()
        }
        loaded = true
    }

    private suspend fun persist(updated: List<Entry>) {
        val persistent = updated.filter { it.cookie.expires != null && !expired(it.cookie) }
        accessStore {
            if (persistent.isEmpty()) store.clear() else store.write(Json.encodeToString(persistent))
        }
    }

    private suspend fun <T> accessStore(block: suspend () -> T): T = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        throw SessionStorageException(e)
    }

    private fun expired(cookie: Cookie) = cookie.expires?.timestamp?.let { it <= clock() } ?: false

    private fun sameOrigin(url: Url) =
        url.protocol == backend.protocol && url.host == backend.host && url.port == backend.port

    override fun close() = Unit
}
