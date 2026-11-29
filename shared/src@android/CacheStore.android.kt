package org.bayoumebytes.ledgerflow.core.network

// Existing Keystore AES-GCM + AtomicFile implementation; device-bound, excluded from backups.
internal actual fun createCacheStore(namespace: String): SessionStore = createSessionStore("cache:$namespace")
