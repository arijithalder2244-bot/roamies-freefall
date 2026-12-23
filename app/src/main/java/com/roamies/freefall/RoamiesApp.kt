package com.roamies.freefall

import android.app.Application
import com.roamies.freefall.core.common.AppContainer

/**
 * Application entry point for Roamies Freefall.
 */
class RoamiesApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        container = AppContainer(this)
    }

    companion object {
        @Volatile
        lateinit var instance: RoamiesApp
            private set
    }
}
