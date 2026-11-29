package org.bayoumebytes.ledgerflow.core.offline

import org.bayoumebytes.ledgerflow.core.network.SessionStore

internal class MemorySnapshotStore : SessionStore {
    var saved: String? = null
    var failWrite = false
    override suspend fun read() = saved
    override suspend fun write(value: String) { check(!failWrite) { "disk unavailable" }; saved = value }
    override suspend fun clear() { saved = null }
}
