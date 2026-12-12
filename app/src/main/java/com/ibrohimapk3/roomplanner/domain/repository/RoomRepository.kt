package com.ibrohimapk3.roomplanner.domain.repository

import com.ibrohimapk3.roomplanner.domain.model.Room
import com.ibrohimapk3.roomplanner.domain.model.RoomSummary
import kotlinx.coroutines.flow.Flow

interface RoomRepository {
    fun observeRoomSummaries(): Flow<List<RoomSummary>>
    suspend fun getRoom(id: String): Room?
    suspend fun saveRoom(room: Room)
    suspend fun deleteRoom(id: String)
}
