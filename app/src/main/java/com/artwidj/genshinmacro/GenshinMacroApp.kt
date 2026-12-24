package com.artwidj.genshinmacro

import android.app.Application
import com.artwidj.genshinmacro.di.AppContainer

class GenshinMacroApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppContainer.ensureInitialized(this)
    }
}
