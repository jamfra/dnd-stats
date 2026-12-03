package com.dndstats.android

import android.app.Application
import com.dndstats.gateways.createAndroidCharacterStore

class DndStatsApplication : Application() {
    val container: AppContainer by lazy { AppContainer(createAndroidCharacterStore(this)) }
}
