package com.ibrohimapk3.roomplanner.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RoomProjectDao {

    @Query("SELECT * FROM room_projects ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<RoomProjectEntity>>

    @Query("SELECT * FROM room_projects WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): RoomProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: RoomProjectEntity)

    @Query("DELETE FROM room_projects WHERE id = :id")
    suspend fun deleteById(id: String)
}
