package com.rakshak

import android.app.Application
import com.rakshak.data.PreferencesRepository
import com.rakshak.data.RakshakDatabase
import com.rakshak.monitoring.MonitoringRecovery
import com.rakshak.monitoring.RakshakLog

class RakshakApplication : Application() {
    val database by lazy { RakshakDatabase.get(this) }
    val preferences by lazy { PreferencesRepository(this) }

    override fun onCreate() {
        super.onCreate()
        RakshakLog.attach(this)
        MonitoringRecovery.initialize(this)
    }
}
