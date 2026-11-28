package org.example.ktckmp.core.offline

import org.example.ktckmp.core.network.ApiConfig
import org.example.ktckmp.core.network.createCacheStore

internal object OfflineServices {
    val database by lazy { OfflineDatabase(createCacheStore(ApiConfig.BASE_URL)) }
    val runtime = OfflineRuntime()
    val journal by lazy { WriteJournal(database) }
}
