package com.artwidj.genshinmacro

import android.app.Application
import com.artwidj.genshinmacro.di.AppContainer

class GenshinMacroApp : Application() {
    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        com.artwidj.genshinmacro.ui.theme.AppPalette.refresh(newConfig)
    }

    override fun onCreate() {
        super.onCreate()
        com.artwidj.genshinmacro.ui.theme.AppPalette.init(this)
        AppContainer.ensureInitialized(this)
    }
}
