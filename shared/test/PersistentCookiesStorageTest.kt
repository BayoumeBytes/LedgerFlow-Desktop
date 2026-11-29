package org.bayoumebytes.ledgerflow.core.network

import io.ktor.http.Cookie
import io.ktor.http.Url
import kotlinx.coroutines.runBlocking
import kotlin.test.*

class PersistentCookiesStorageTest {
    private val backend = Url("https://api.example.com")
    private val login = Url("https://api.example.com/auth/login")
    private val me = Url("https://api.example.com/auth/me")
    private class MemoryStore : SessionStore {
        var saved: String? = null
        override suspend fun read() = saved
        override suspend fun write(value: String) { saved = value }
        override suspend fun clear() { saved = null }
    }

    @Test fun restoresSessionWithoutExtendingItsLifetime() = runBlocking {
        val store = MemoryStore()
        var now = 1_000_000L
        PersistentCookiesStorage(backend, store) { now }.addCookie(
            login, Cookie("connect.sid", "signed-session", maxAge = 60, path = "/", httpOnly = true),
        )
        now += 30_000
        val restarted = PersistentCookiesStorage(backend, store) { now }
        assertEquals("signed-session", restarted.get(me).single().value)
        assertTrue(restarted.get(me).single().httpOnly)
        now += 30_000
        assertTrue(restarted.get(me).isEmpty())
        assertNull(store.saved)
    }

    @Test fun keepsSessionOnlyCookiesInMemory() = runBlocking {
        val store = MemoryStore()
        val first = PersistentCookiesStorage(backend, store)
        first.addCookie(login, Cookie("connect.sid", "temporary", path = "/"))
        assertEquals("temporary", first.get(me).single().value)
        assertNull(store.saved)
        assertTrue(PersistentCookiesStorage(backend, store).get(me).isEmpty())
    }

    @Test fun respectsPathSecureFlagAndBackendOrigin() = runBlocking {
        val jar = PersistentCookiesStorage(backend, MemoryStore())
        jar.addCookie(login, Cookie("session", "secret", maxAge = 60, path = "/auth", secure = true))
        assertEquals(1, jar.get(me).size)
        assertTrue(jar.get(Url("https://api.example.com/dashboard")).isEmpty())
        assertTrue(jar.get(Url("https://api.example.com/authentication")).isEmpty())
        assertTrue(jar.get(Url("http://api.example.com/auth/me")).isEmpty())
        assertTrue(jar.get(Url("https://other.example.com/auth/me")).isEmpty())
        assertTrue(jar.get(Url("https://api.example.com:8443/auth/me")).isEmpty())
    }

    @Test fun rotationAndServerDeletionReplaceSavedCookie() = runBlocking {
        val store = MemoryStore()
        val jar = PersistentCookiesStorage(backend, store)
        jar.addCookie(login, Cookie("session", "old", maxAge = 60, path = "/"))
        jar.addCookie(login, Cookie("session", "new", maxAge = 60, path = "/"))
        assertEquals("new", PersistentCookiesStorage(backend, store).get(me).single().value)
        jar.addCookie(login, Cookie("session", "", maxAge = 0, path = "/"))
        assertTrue(PersistentCookiesStorage(backend, store).get(me).isEmpty())
        assertNull(store.saved)
    }

    @Test fun logoutClearsBothMemoryAndPersistence() = runBlocking {
        val store = MemoryStore()
        val jar = PersistentCookiesStorage(backend, store)
        jar.addCookie(login, Cookie("session", "secret", maxAge = 60, path = "/"))
        jar.clear()
        assertTrue(jar.get(me).isEmpty())
        assertTrue(PersistentCookiesStorage(backend, store).get(me).isEmpty())
    }

    @Test fun unrelatedDomainCannotSetCookieAndDefaultPathIsDirectory() = runBlocking {
        val jar = PersistentCookiesStorage(backend, MemoryStore())
        jar.addCookie(login, Cookie("bad", "secret", domain = "attacker.example"))
        assertTrue(jar.get(me).isEmpty())
        jar.addCookie(login, Cookie("session", "secret", maxAge = 60))
        assertEquals("/auth", jar.get(me).single().path)
        assertTrue(jar.get(Url("https://api.example.com/invoices")).isEmpty())
    }

    @Test fun corruptedSavedDataRequiresFreshLogin() = runBlocking {
        val store = MemoryStore().apply { saved = "broken JSON" }
        assertTrue(PersistentCookiesStorage(backend, store).get(me).isEmpty())
        assertNull(store.saved)
    }
}
