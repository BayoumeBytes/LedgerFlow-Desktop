package org.example.ktckmp

import android.app.Application
import org.example.ktckmp.core.network.initializeSessionStorage

class LedgerApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initializeSessionStorage(this)
    }
}
