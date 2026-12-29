package com.ibrohimapk3.roomplanner

import android.content.Context
import com.ibrohimapk3.roomplanner.data.ai.GeminiLayoutService
import com.ibrohimapk3.roomplanner.data.database.AppDatabase
import com.ibrohimapk3.roomplanner.data.local.LastOpenedProjectStore
import com.ibrohimapk3.roomplanner.data.repository.RoomRepositoryImpl
import com.ibrohimapk3.roomplanner.domain.ai.AiLayoutPlanner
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

    val layoutPlanner: AiLayoutPlanner by lazy {
        AiLayoutPlanner(
            GeminiLayoutService(
                baseUrl = BuildConfig.AI_BASE_URL,
                model = BuildConfig.AI_MODEL,
                apiKey = BuildConfig.AI_API_KEY,
                fastModel = BuildConfig.AI_FAST_MODEL
            )
        )
    }
}
