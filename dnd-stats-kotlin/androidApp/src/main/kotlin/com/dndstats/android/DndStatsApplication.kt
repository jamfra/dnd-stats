package com.dndstats.android

import android.app.Application
import android.os.StrictMode
import com.dndstats.gateways.createAndroidCharacterStore

class DndStatsApplication : Application() {
    val container: AppContainer by lazy { AppContainer(createAndroidCharacterStore(this)) }

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) enableStrictMode()
    }

    private fun enableStrictMode() {
        StrictMode.setThreadPolicy(
            StrictMode.ThreadPolicy.Builder().detectAll().penaltyLog().penaltyDeath().build()
        )
        StrictMode.setVmPolicy(
            StrictMode.VmPolicy.Builder().detectAll().penaltyLog().build()
        )
    }
}
