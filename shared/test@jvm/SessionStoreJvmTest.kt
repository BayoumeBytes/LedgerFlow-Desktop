package org.bayoumebytes.ledgerflow.core.network

import com.github.javakeyring.KeyringStorageType
import de.swiesend.secretservice.simple.SimpleCollection
import java.util.UUID
import org.bayoumebytes.ledgerflow.core.preferences.LocalAppPreferences
import kotlin.test.Test
import kotlin.test.assertEquals

class SessionStoreJvmTest {
    @Test
    fun `ordinary settings support typed persisted values`() {
        val key = "test.preference.${UUID.randomUUID()}"
        val settings = LocalAppPreferences.settings

        try {
            settings.putInt(key, 1280)
            settings.putBoolean("$key.enabled", true)
            assertEquals(1280, LocalAppPreferences.settings.getIntOrNull(key))
            assertEquals(true, LocalAppPreferences.settings.getBooleanOrNull("$key.enabled"))
        } finally {
            settings.remove(key)
            settings.remove("$key.enabled")
        }
    }

    @Test
    fun `session storage maps operating systems to native providers`() {
        assertEquals(
            JvmSessionBackend.LINUX_SECRET_SERVICE,
            sessionBackendFor("Linux"),
        )
        assertEquals(
            JvmSessionBackend.WINDOWS_CREDENTIAL_STORE,
            sessionBackendFor("Windows 11"),
        )
        assertEquals(
            JvmSessionBackend.MACOS_KEYCHAIN,
            sessionBackendFor("Mac OS X"),
        )
    }

    @Test
    fun `desktop keyring clients load together`() {
        assertEquals("WINDOWS_CREDENTIAL_STORE", KeyringStorageType.WINDOWS_CREDENTIAL_STORE.name)
        assertEquals("de.swiesend.secretservice.simple.SimpleCollection", SimpleCollection::class.java.name)
    }
}
