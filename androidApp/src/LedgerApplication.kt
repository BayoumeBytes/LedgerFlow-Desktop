package org.bayoumebytes.ledgerflow

import android.app.Application
import org.bayoumebytes.ledgerflow.core.preferences.initializeLocalAppPreferences
import org.bayoumebytes.ledgerflow.core.network.initializeApiConfig
import org.bayoumebytes.ledgerflow.core.network.initializeSessionStorage

class LedgerApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initializeLocalAppPreferences(this)
        initializeSessionStorage(this)
        initializeApiConfig(this)
    }
}
