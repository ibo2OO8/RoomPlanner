package com.ibrohimapk3.roomplanner

import android.app.Application

class RoomPlannerApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
