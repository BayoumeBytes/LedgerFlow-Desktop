package org.bayoumebytes.ledgerflow

import android.app.Application
import org.bayoumebytes.ledgerflow.core.network.initializeSessionStorage

class LedgerApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initializeSessionStorage(this)
    }
}
