package com.pipsight.app

import android.app.Application
import com.pipsight.app.data.AppContainer

class PipSightApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
