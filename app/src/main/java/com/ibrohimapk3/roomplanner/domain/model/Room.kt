package com.ibrohimapk3.roomplanner.domain.model

/**
 * Единая доменная модель помещения в мировых координатах (единица измерения — метры).
 * Включает [schemaVersion] и [height] для обратной совместимости и будущего 3D-рендеринга.
 */
data class Room(
    val id: String,
    val name: String,
    val height: Double = 2.7,
    val wallThickness: Double = 0.15,
    val vertices: List<RoomVertex>,
    val walls: List<Wall>,
    val furniture: List<Furniture> = emptyList(),
    val architecturalElements: List<ArchitecturalElement> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

/**
 * Вершина контура помещения в мировых координатах (в метрах).
 */
data class RoomVertex(
    val id: String,
    val x: Double,
    val y: Double
)

/**
 * Сегмент внешней стены помещения, связывающий две последовательные вершины.
 */
data class Wall(
    val id: String,
    val startVertexId: String,
    val endVertexId: String,
    val thickness: Double = 0.15
)

/**
 * Краткая сводка по проекту для списка на главном экране.
 */
data class RoomSummary(
    val id: String,
    val name: String,
    val areaSqMeters: Double,
    val boundingWidth: Double,
    val boundingDepth: Double,
    val ceilingHeight: Double,
    val vertexCount: Int,
    val furnitureCount: Int,
    val updatedAt: Long
)
