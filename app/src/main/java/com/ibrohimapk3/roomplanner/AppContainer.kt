package com.ibrohimapk3.roomplanner

import android.content.Context
import com.ibrohimapk3.roomplanner.data.database.AppDatabase
import com.ibrohimapk3.roomplanner.data.local.LastOpenedProjectStore
import com.ibrohimapk3.roomplanner.data.repository.RoomRepositoryImpl
import com.ibrohimapk3.roomplanner.domain.repository.RoomRepository

class AppContainer(context: Context) {
    private val database: AppDatabase by lazy {
        AppDatabase.getInstance(context)
    }

    val roomRepository: RoomRepository by lazy {
        RoomRepositoryImpl(database.roomProjectDao())
    }

    val lastOpenedProjectStore: LastOpenedProjectStore by lazy {
        LastOpenedProjectStore(context)
    }
}
