package org.bayoumebytes.ledgerflow.core.offline

import org.bayoumebytes.ledgerflow.core.network.ApiConfig
import org.bayoumebytes.ledgerflow.core.network.createCacheStore

internal object OfflineServices {
    val database by lazy { OfflineDatabase(createCacheStore(ApiConfig.BASE_URL)) }
    val runtime = OfflineRuntime()
    val journal by lazy { WriteJournal(database) }
}
