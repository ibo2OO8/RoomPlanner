package com.ibrohimapk3.roomplanner.domain.geometry

import com.ibrohimapk3.roomplanner.core.geometry.BoundingBox
import com.ibrohimapk3.roomplanner.core.geometry.GeometryMath
import com.ibrohimapk3.roomplanner.core.geometry.Point2D
import com.ibrohimapk3.roomplanner.domain.model.ArchitecturalElement
import com.ibrohimapk3.roomplanner.domain.model.ArchitecturalElementType
import com.ibrohimapk3.roomplanner.domain.model.Room
import com.ibrohimapk3.roomplanner.domain.model.RoomVertex
import com.ibrohimapk3.roomplanner.domain.model.Wall

data class PolygonValidationResult(
    val isValid: Boolean,
    val errorMessage: String? = null
)

data class WallSegmentGeometry(
    val wall: Wall,
    val start: Point2D,
    val end: Point2D,
    val lengthMeters: Double,
    val angleDegrees: Double
)

data class SnapToWallResult(
    val wall: Wall,
    val ratio: Double,
    val x: Double,
    val y: Double,
    val rotationDegrees: Double
)

object GeometryEngine {

    const val MIN_ROOM_AREA_SQ_M = 0.25
    const val MIN_WALL_LENGTH_M = 0.2

    fun toPoints(vertices: List<RoomVertex>): List<Point2D> =
        vertices.map { Point2D(it.x, it.y) }

    fun calculateArea(room: Room): Double =
        GeometryMath.polygonArea(toPoints(room.vertices))

    fun calculatePerimeter(room: Room): Double =
        GeometryMath.polygonPerimeter(toPoints(room.vertices))

    fun calculateBounds(room: Room): BoundingBox =
        GeometryMath.boundingBox(toPoints(room.vertices))

    fun wallGeometries(room: Room): List<WallSegmentGeometry> {
        val vertexById = room.vertices.associateBy { it.id }
        return room.walls.mapNotNull { wall ->
            val v1 = vertexById[wall.startVertexId] ?: return@mapNotNull null
            val v2 = vertexById[wall.endVertexId] ?: return@mapNotNull null
            val p1 = Point2D(v1.x, v1.y)
            val p2 = Point2D(v2.x, v2.y)
            WallSegmentGeometry(
                wall = wall,
                start = p1,
                end = p2,
                lengthMeters = GeometryMath.distance(p1, p2),
                angleDegrees = GeometryMath.segmentAngleDegrees(p1, p2)
            )
        }
    }

    fun validateClosedPolygon(points: List<Point2D>): PolygonValidationResult {
        if (points.size < 3) {
            return PolygonValidationResult(false, "Помещение должно содержать минимум 3 вершины")
        }
        for (i in points.indices) {
            val p1 = points[i]
            val p2 = points[(i + 1) % points.size]
            if (GeometryMath.distance(p1, p2) < MIN_WALL_LENGTH_M) {
                return PolygonValidationResult(
                    false,
                    "Длина каждой стены должна быть не менее ${MIN_WALL_LENGTH_M} м"
                )
            }
        }
        if (GeometryMath.hasSelfIntersections(points, isClosed = true)) {
            return PolygonValidationResult(
                false,
                "Стены помещения не должны пересекаться"
            )
        }
        val area = GeometryMath.polygonArea(points)
        if (area < MIN_ROOM_AREA_SQ_M) {
            return PolygonValidationResult(
                false,
                "Площадь помещения слишком мала (минимум ${MIN_ROOM_AREA_SQ_M} м²)"
            )
        }
        return PolygonValidationResult(true)
    }

    /**
     * Вычисляет мировые координаты и угол для элемента, привязанного к стене (дверь / окно).
     */
    fun resolveWallAttachedTransform(
        room: Room,
        wallId: String,
        wallOffsetRatio: Double
    ): Triple<Double, Double, Double>? {
        val wallGeom = wallGeometries(room).firstOrNull { it.wall.id == wallId } ?: return null
        val t = wallOffsetRatio.coerceIn(0.05, 0.95)
        val x = wallGeom.start.x + (wallGeom.end.x - wallGeom.start.x) * t
        val y = wallGeom.start.y + (wallGeom.end.y - wallGeom.start.y) * t
        return Triple(x, y, wallGeom.angleDegrees)
    }

    /**
     * Находит ближайшую стену комнаты для привязки двери или окна.
     */
    fun findNearestWallPoint(
        room: Room,
        worldPoint: Point2D,
        elementWidth: Double
    ): SnapToWallResult? {
        val walls = wallGeometries(room)
        var best: SnapToWallResult? = null
        var bestDist = Double.POSITIVE_INFINITY

        for (wg in walls) {
            if (wg.lengthMeters < GeometryMath.EPSILON) continue
            val proj = GeometryMath.projectPointOntoSegment(worldPoint, wg.start, wg.end)
            val halfRatio = (elementWidth / 2.0 / wg.lengthMeters).coerceIn(0.0, 0.45)
            val clampedRatio = proj.ratio.coerceIn(halfRatio, 1.0 - halfRatio)
            val clampedX = wg.start.x + (wg.end.x - wg.start.x) * clampedRatio
            val clampedY = wg.start.y + (wg.end.y - wg.start.y) * clampedRatio

            if (proj.distance < bestDist) {
                bestDist = proj.distance
                best = SnapToWallResult(
                    wall = wg.wall,
                    ratio = clampedRatio,
                    x = clampedX,
                    y = clampedY,
                    rotationDegrees = wg.angleDegrees
                )
            }
        }
        return best
    }

    /**
     * Пересчитывает мировые координаты всех привязанных к стенам элементов после изменения вершин.
     */
    fun syncWallAttachedElements(room: Room): Room {
        val updatedElements = room.architecturalElements.map { el ->
            syncSingleElement(room, el)
        }
        return room.copy(architecturalElements = updatedElements)
    }

    private fun syncSingleElement(room: Room, element: ArchitecturalElement): ArchitecturalElement {
        if (!element.type.requiresWallAttachment || element.wallId == null) return element
        val ratio = element.wallOffsetRatio ?: 0.5
        val resolved = resolveWallAttachedTransform(room, element.wallId, ratio) ?: return element
        return element.copy(
            x = resolved.first,
            y = resolved.second,
            rotation = resolved.third,
            depth = if (element.type == ArchitecturalElementType.DOOR || element.type == ArchitecturalElementType.WINDOW) {
                room.wallThickness
            } else {
                element.depth
            }
        )
    }
}
