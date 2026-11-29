package org.bayoumebytes.ledgerflow.core.network

/** Bulk cache persistence is separate from the small secure cookie/identity vault. */
internal expect fun createCacheStore(namespace: String): SessionStore
