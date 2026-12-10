package org.bayoumebytes.ledgerflow

import android.app.Application
//import org.bayoumebytes.ledgerflow.core.preferences.initializeLocalDatabase
import org.bayoumebytes.ledgerflow.core.network.initializeSessionStorage

class LedgerApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initializeSessionStorage(this)
//        initializeLocalDatabase(this)
    }
}
