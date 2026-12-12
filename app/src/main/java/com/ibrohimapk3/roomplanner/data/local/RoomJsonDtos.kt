package com.ibrohimapk3.roomplanner.data.local

import com.ibrohimapk3.roomplanner.core.geometry.GeometryMath
import com.ibrohimapk3.roomplanner.core.geometry.Point2D
import com.ibrohimapk3.roomplanner.data.database.RoomProjectEntity
import com.ibrohimapk3.roomplanner.domain.model.ArchitecturalElement
import com.ibrohimapk3.roomplanner.domain.model.ArchitecturalElementType
import com.ibrohimapk3.roomplanner.domain.model.DoorSwingDirection
import com.ibrohimapk3.roomplanner.domain.model.Furniture
import com.ibrohimapk3.roomplanner.domain.model.FurnitureType
import com.ibrohimapk3.roomplanner.domain.model.Room
import com.ibrohimapk3.roomplanner.domain.model.RoomSummary
import com.ibrohimapk3.roomplanner.domain.model.RoomVertex
import com.ibrohimapk3.roomplanner.domain.model.Wall
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class RoomPayloadDto(
    val schemaVersion: Int = Room.CURRENT_SCHEMA_VERSION,
    val wallThickness: Double = 0.15,
    val vertices: List<RoomVertexDto> = emptyList(),
    val walls: List<WallDto> = emptyList(),
    val furniture: List<FurnitureDto> = emptyList(),
    val architecturalElements: List<ArchitecturalElementDto> = emptyList()
)

@Serializable
data class RoomVertexDto(
    val id: String,
    val x: Double,
    val y: Double
)

@Serializable
data class WallDto(
    val id: String,
    val startVertexId: String,
    val endVertexId: String,
    val thickness: Double = 0.15
)

@Serializable
data class FurnitureDto(
    val id: String,
    val type: String,
    val name: String,
    val x: Double,
    val y: Double,
    val width: Double,
    val depth: Double,
    val rotation: Double = 0.0,
    val colorHex: Long = 0xFF8D6E63,
    val elevation: Double = 0.0,
    val itemHeight: Double = 0.8
)

@Serializable
data class ArchitecturalElementDto(
    val id: String,
    val type: String,
    val name: String = "",
    val x: Double,
    val y: Double,
    val width: Double,
    val depth: Double,
    val rotation: Double = 0.0,
    val wallId: String? = null,
    val wallOffsetRatio: Double? = null,
    val swingDirection: String = DoorSwingDirection.LEFT_INWARD.name
)

object RoomMapper {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun toEntity(room: Room): RoomProjectEntity {
        val points = room.vertices.map { Point2D(it.x, it.y) }
        val area = GeometryMath.polygonArea(points)
        val bounds = GeometryMath.boundingBox(points)

        val payload = RoomPayloadDto(
            schemaVersion = room.schemaVersion,
            wallThickness = room.wallThickness,
            vertices = room.vertices.map { RoomVertexDto(it.id, it.x, it.y) },
            walls = room.walls.map { WallDto(it.id, it.startVertexId, it.endVertexId, it.thickness) },
            furniture = room.furniture.map {
                FurnitureDto(
                    id = it.id,
                    type = it.type.name,
                    name = it.name,
                    x = it.x,
                    y = it.y,
                    width = it.width,
                    depth = it.depth,
                    rotation = it.rotation,
                    colorHex = it.colorHex,
                    elevation = it.elevation,
                    itemHeight = it.itemHeight
                )
            },
            architecturalElements = room.architecturalElements.map {
                ArchitecturalElementDto(
                    id = it.id,
                    type = it.type.name,
                    name = it.name,
                    x = it.x,
                    y = it.y,
                    width = it.width,
                    depth = it.depth,
                    rotation = it.rotation,
                    wallId = it.wallId,
                    wallOffsetRatio = it.wallOffsetRatio,
                    swingDirection = it.swingDirection.name
                )
            }
        )

        return RoomProjectEntity(
            id = room.id,
            name = room.name,
            ceilingHeight = room.height,
            areaSqMeters = area,
            boundingWidth = bounds.width,
            boundingDepth = bounds.depth,
            vertexCount = room.vertices.size,
            furnitureCount = room.furniture.size,
            createdAt = room.createdAt,
            updatedAt = room.updatedAt,
            schemaVersion = room.schemaVersion,
            payloadJson = json.encodeToString(RoomPayloadDto.serializer(), payload)
        )
    }

    fun toDomain(entity: RoomProjectEntity): Room {
        val payload = json.decodeFromString(RoomPayloadDto.serializer(), entity.payloadJson)
        return Room(
            id = entity.id,
            name = entity.name,
            height = entity.ceilingHeight,
            wallThickness = payload.wallThickness,
            vertices = payload.vertices.map { RoomVertex(it.id, it.x, it.y) },
            walls = payload.walls.map { Wall(it.id, it.startVertexId, it.endVertexId, it.thickness) },
            furniture = payload.furniture.map { dto ->
                val type = runCatching { FurnitureType.valueOf(dto.type) }
                    .getOrDefault(FurnitureType.CUSTOM_ITEM)
                Furniture(
                    id = dto.id,
                    type = type,
                    name = dto.name,
                    x = dto.x,
                    y = dto.y,
                    width = dto.width,
                    depth = dto.depth,
                    rotation = dto.rotation,
                    colorHex = dto.colorHex,
                    elevation = dto.elevation,
                    itemHeight = dto.itemHeight
                )
            },
            architecturalElements = payload.architecturalElements.map { dto ->
                val type = runCatching { ArchitecturalElementType.valueOf(dto.type) }
                    .getOrDefault(ArchitecturalElementType.OBSTACLE)
                val swing = runCatching { DoorSwingDirection.valueOf(dto.swingDirection) }
                    .getOrDefault(DoorSwingDirection.LEFT_INWARD)
                ArchitecturalElement(
                    id = dto.id,
                    type = type,
                    name = dto.name.ifBlank { type.displayName },
                    x = dto.x,
                    y = dto.y,
                    width = dto.width,
                    depth = dto.depth,
                    rotation = dto.rotation,
                    wallId = dto.wallId,
                    wallOffsetRatio = dto.wallOffsetRatio,
                    swingDirection = swing
                )
            },
            createdAt = entity.createdAt,
            updatedAt = entity.updatedAt,
            schemaVersion = payload.schemaVersion
        )
    }

    fun toSummary(entity: RoomProjectEntity): RoomSummary = RoomSummary(
        id = entity.id,
        name = entity.name,
        areaSqMeters = entity.areaSqMeters,
        boundingWidth = entity.boundingWidth,
        boundingDepth = entity.boundingDepth,
        ceilingHeight = entity.ceilingHeight,
        vertexCount = entity.vertexCount,
        furnitureCount = entity.furnitureCount,
        updatedAt = entity.updatedAt
    )
}
