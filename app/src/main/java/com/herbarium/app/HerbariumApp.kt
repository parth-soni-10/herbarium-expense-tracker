package com.herbarium.app

import android.app.Application
import android.util.Log
import androidx.work.Configuration
import com.herbarium.app.di.AppContainer
import com.herbarium.app.util.CrashRecorder

class HerbariumApp : Application(), Configuration.Provider {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        CrashRecorder.install(this)
        container = AppContainer(this)
    }

    /**
     * WorkManager is initialised on demand (only when the user turns reminders on) instead of
     * during startup. The default startup initializer is removed in the manifest.
     */
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setMinimumLoggingLevel(Log.ERROR)
            .build()
}
