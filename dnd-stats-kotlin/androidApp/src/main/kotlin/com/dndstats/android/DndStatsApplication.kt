package com.dndstats.android

import android.app.Application
import android.os.Build
import android.os.StrictMode
import com.dndstats.gateways.createAndroidCharacterStore

class DndStatsApplication : Application() {
    val container: AppContainer by lazy { AppContainer(createAndroidCharacterStore(this)) }

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) enableStrictMode()
    }

    private fun enableStrictMode() {
        StrictMode.setThreadPolicy(threadPolicy())
        StrictMode.setVmPolicy(
            StrictMode.VmPolicy.Builder().detectAll().penaltyLog().build()
        )
    }

    // Some vendors' system services (e.g. OnePlus) read the disk while handling our binder calls, and
    // StrictMode reports those back to us. Only crash for violations raised from our own code.
    private fun threadPolicy(): StrictMode.ThreadPolicy {
        val builder = StrictMode.ThreadPolicy.Builder().detectAll().penaltyLog()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            builder.penaltyListener(mainExecutor) { violation ->
                if (isAppViolation(violation)) throw IllegalStateException("StrictMode violation in app code", violation)
            }
        } else {
            builder.penaltyDeath()
        }
        return builder.build()
    }
}
