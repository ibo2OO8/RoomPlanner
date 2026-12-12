package com.ibrohimapk3.roomplanner.domain.geometry

import com.ibrohimapk3.roomplanner.core.geometry.GeometryMath
import com.ibrohimapk3.roomplanner.core.geometry.Point2D
import com.ibrohimapk3.roomplanner.domain.model.Room
import com.ibrohimapk3.roomplanner.domain.model.RoomVertex
import com.ibrohimapk3.roomplanner.domain.model.Wall
import java.util.UUID
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class SideAngleSegment(
    val lengthMeters: Double,
    val turnAngleDegrees: Double
)

object PolygonBuilder {

    fun createRectangle(
        name: String,
        widthMeters: Double,
        depthMeters: Double,
        ceilingHeight: Double,
        wallThickness: Double = 0.15
    ): Room {
        val w = widthMeters.coerceAtLeast(0.5)
        val d = depthMeters.coerceAtLeast(0.5)
        val points = listOf(
            Point2D(0.0, 0.0),
            Point2D(w, 0.0),
            Point2D(w, d),
            Point2D(0.0, d)
        )
        return createFromPoints(
            name = name,
            points = points,
            ceilingHeight = ceilingHeight,
            wallThickness = wallThickness
        )
    }

    fun createFromPoints(
        name: String,
        points: List<Point2D>,
        ceilingHeight: Double,
        wallThickness: Double = 0.15,
        id: String = UUID.randomUUID().toString()
    ): Room {
        val vertices = points.mapIndexed { index, pt ->
            RoomVertex(id = "v_$index", x = pt.x, y = pt.y)
        }
        val walls = buildWallsForVertices(vertices, wallThickness)
        val now = System.currentTimeMillis()
        return Room(
            id = id,
            name = name.ifBlank { "Комната" },
            height = ceilingHeight.coerceIn(1.8, 10.0),
            wallThickness = wallThickness,
            vertices = vertices,
            walls = walls,
            createdAt = now,
            updatedAt = now
        )
    }

    fun buildWallsForVertices(
        vertices: List<RoomVertex>,
        wallThickness: Double = 0.15
    ): List<Wall> {
        if (vertices.size < 3) return emptyList()
        return vertices.indices.map { i ->
            val current = vertices[i]
            val next = vertices[(i + 1) % vertices.size]
            Wall(
                id = "w_$i",
                startVertexId = current.id,
                endVertexId = next.id,
                thickness = wallThickness
            )
        }
    }

    /**
     * Однозначно строит вершины многоугольника по заданным длинам сторон и углам поворота
     * (первая вершина в (0,0), первая стена направлена вдоль +X; последняя стена автоматически
     * замыкается в (0,0)).
     */
    fun buildVerticesFromSidesAndAngles(segments: List<SideAngleSegment>): List<Point2D> {
        if (segments.size < 2) return emptyList()
        val points = mutableListOf(Point2D(0.0, 0.0))
        var headingDeg = 0.0
        var current = Point2D(0.0, 0.0)
        for (i in segments.indices) {
            val seg = segments[i]
            if (i > 0) {
                headingDeg += seg.turnAngleDegrees
            }
            val rad = headingDeg * PI / 180.0
            val next = Point2D(
                x = current.x + seg.lengthMeters * cos(rad),
                y = current.y + seg.lengthMeters * sin(rad)
            )
            points.add(next)
            current = next
        }
        return points
    }

    /**
     * Сдвигает вершину [vertexIndex] на новую позицию, сохраняя замкнутость и пересчитывая привязанные элементы.
     */
    fun updateVertexPosition(room: Room, vertexIndex: Int, newPoint: Point2D): Room {
        if (vertexIndex !in room.vertices.indices) return room
        val updatedVertices = room.vertices.mapIndexed { idx, v ->
            if (idx == vertexIndex) v.copy(x = newPoint.x, y = newPoint.y) else v
        }
        return GeometryEngine.syncWallAttachedElements(
            room.copy(
                vertices = updatedVertices,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    /**
     * Корректирует длину стороны [wallIndex], перемещая конечную вершину вдоль текущего направления стены.
     */
    fun resizeWallLength(room: Room, wallIndex: Int, newLengthMeters: Double): Room {
        if (wallIndex !in room.vertices.indices || newLengthMeters < GeometryEngine.MIN_WALL_LENGTH_M) {
            return room
        }
        val n = room.vertices.size
        val vStart = room.vertices[wallIndex]
        val endIdx = (wallIndex + 1) % n
        val vEnd = room.vertices[endIdx]
        val dx = vEnd.x - vStart.x
        val dy = vEnd.y - vStart.y
        val currentLen = GeometryMath.distance(Point2D(vStart.x, vStart.y), Point2D(vEnd.x, vEnd.y))
        if (currentLen < GeometryMath.EPSILON) return room
        val scale = newLengthMeters / currentLen
        val movedEnd = Point2D(vStart.x + dx * scale, vStart.y + dy * scale)
        return updateVertexPosition(room, endIdx, movedEnd)
    }
}
