package com.ibrohimapk3.roomplanner.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "room_projects")
data class RoomProjectEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val ceilingHeight: Double,
    val areaSqMeters: Double,
    val boundingWidth: Double,
    val boundingDepth: Double,
    val vertexCount: Int,
    val furnitureCount: Int,
    val createdAt: Long,
    val updatedAt: Long,
    val schemaVersion: Int,
    val payloadJson: String
)
