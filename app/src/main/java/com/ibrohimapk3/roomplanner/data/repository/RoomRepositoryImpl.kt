package com.ibrohimapk3.roomplanner.data.repository

import com.ibrohimapk3.roomplanner.data.database.RoomProjectDao
import com.ibrohimapk3.roomplanner.data.local.RoomMapper
import com.ibrohimapk3.roomplanner.domain.model.Room
import com.ibrohimapk3.roomplanner.domain.model.RoomSummary
import com.ibrohimapk3.roomplanner.domain.repository.RoomRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomRepositoryImpl(
    private val dao: RoomProjectDao
) : RoomRepository {

    override fun observeRoomSummaries(): Flow<List<RoomSummary>> {
        return dao.observeAll().map { entities ->
            entities.map(RoomMapper::toSummary)
        }
    }

    override suspend fun getRoom(id: String): Room? {
        return dao.getById(id)?.let(RoomMapper::toDomain)
    }

    override suspend fun saveRoom(room: Room) {
        dao.upsert(RoomMapper.toEntity(room))
    }

    override suspend fun deleteRoom(id: String) {
        dao.deleteById(id)
    }
}
