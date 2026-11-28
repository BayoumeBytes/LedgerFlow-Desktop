package org.example.ktckmp.core.offline

import org.example.ktckmp.core.network.SessionStore

internal class MemorySnapshotStore : SessionStore {
    var saved: String? = null
    var failWrite = false
    override suspend fun read() = saved
    override suspend fun write(value: String) { check(!failWrite) { "disk unavailable" }; saved = value }
    override suspend fun clear() { saved = null }
}
