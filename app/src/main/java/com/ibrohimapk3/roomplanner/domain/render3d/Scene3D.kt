package com.ibrohimapk3.roomplanner.domain.render3d

import com.ibrohimapk3.roomplanner.domain.model.ArchitecturalElement
import com.ibrohimapk3.roomplanner.domain.model.ArchitecturalElementType
import com.ibrohimapk3.roomplanner.domain.model.Furniture
import com.ibrohimapk3.roomplanner.domain.model.FurnitureType
import com.ibrohimapk3.roomplanner.domain.model.Room
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Плоская грань сцены. [layer] задаёт порядок рисования: 0 — пол, 1 — ковры, 2 — стены,
 * 3 — двери и окна, 4 — мебель. Внутри слоя грани сортируются от дальних к ближним.
 */
class Face(val points: List<V3>, val color: Int, val layer: Int, val normal: V3)

/** Оформление комнаты: пока цвета пола и стен, позже сюда придут стили от ИИ. */
data class RoomStyle(
    val floorColor: Int = 0xFFD9C3A0.toInt(),
    val wallColor: Int = 0xFFEFE9DE.toInt()
)

object SceneBuilder {

    const val LOW_WALL_HEIGHT = 0.1
    const val WALL_LAYER = 2
    const val OPENING_LAYER = 3
    const val FURNITURE_LAYER = 4
    private const val WALL_SEGMENT_LENGTH = 0.6
    private const val DOOR_HEIGHT = 2.05
    private const val WINDOW_SILL = 0.9
    private const val WINDOW_TOP = 2.1

    /**
     * Строит грани сцены.
     * Стены, повёрнутые наружной стороной к камере, опускаются («срез»), чтобы видеть внутреннюю часть комнаты.
     * [viewDirX], [viewDirY] — горизонтальное направление от центра комнаты к камере в МИРОВЫХ координатах.
     */
    fun build(room: Room, style: RoomStyle, viewDirX: Double, viewDirY: Double): List<Face> {
        val out = ArrayList<Face>()
        if (room.vertices.size < 3) return out

        out += floorFace(room, style.floorColor)

        val cx = room.vertices.sumOf { it.x } / room.vertices.size
        val cy = room.vertices.sumOf { it.y } / room.vertices.size
        val vertexById = room.vertices.associateBy { it.id }
        val loweredWalls = HashSet<String>()

        room.walls.forEach { wall ->
            val a = vertexById[wall.startVertexId] ?: return@forEach
            val b = vertexById[wall.endVertexId] ?: return@forEach
            val dx = b.x - a.x
            val dy = b.y - a.y
            val length = hypot(dx, dy)
            if (length < 1e-6) return@forEach
            val angle = Math.toDegrees(atan2(dy, dx))
            val midX = (a.x + b.x) / 2
            val midY = (a.y + b.y) / 2

            // Наружная нормаль стены в мировых координатах (Y перевёрнут).
            val outX = midX - cx
            val outY = -(midY - cy)
            val outLen = hypot(outX, outY)
            val facesCamera = outLen > 1e-9 &&
                (outX / outLen) * viewDirX + (outY / outLen) * viewDirY > CUTAWAY_THRESHOLD
            val height = if (facesCamera) LOW_WALL_HEIGHT else room.height
            if (facesCamera) loweredWalls += wall.id

            val total = length + wall.thickness
            val segments = ceil(total / WALL_SEGMENT_LENGTH).toInt().coerceAtLeast(1)
            val segLen = total / segments
            val ux = dx / length
            val uy = dy / length
            for (i in 0 until segments) {
                val offset = -total / 2 + segLen * (i + 0.5)
                addBox(
                    out, midX + ux * offset, midY + uy * offset, segLen, wall.thickness, angle,
                    0.0, height, style.wallColor, layer = WALL_LAYER
                )
            }
        }

        room.architecturalElements.forEach { element ->
            addElement(out, room, element, loweredWalls)
        }
        room.furniture.forEach { FurnitureModels.add(out, it) }
        return out
    }

    private const val CUTAWAY_THRESHOLD = 0.15

    private fun floorFace(room: Room, color: Int): Face =
        Face(room.vertices.map { V3(it.x, -it.y, 0.0) }, color, layer = 0, normal = V3(0.0, 0.0, 1.0))

    private fun addElement(out: MutableList<Face>, room: Room, e: ArchitecturalElement, lowered: Set<String>) {
        when (e.type) {
            ArchitecturalElementType.DOOR, ArchitecturalElementType.WINDOW -> {
                if (e.wallId != null && e.wallId in lowered) return
                val thickness = room.walls.firstOrNull { it.id == e.wallId }?.thickness ?: room.wallThickness
                val depth = thickness + 0.04
                if (e.type == ArchitecturalElementType.DOOR) {
                    addBox(out, e.x, e.y, e.width, depth, e.rotation, 0.0, DOOR_HEIGHT, 0xFF8D6E63.toInt(), OPENING_LAYER)
                } else {
                    addBox(out, e.x, e.y, e.width, depth, e.rotation, WINDOW_SILL, WINDOW_TOP, 0xFF9CD3F2.toInt(), OPENING_LAYER)
                }
            }

            ArchitecturalElementType.OBSTACLE ->
                addBox(out, e.x, e.y, e.width, e.depth, e.rotation, 0.0, 0.9, 0xFF9E9E9E.toInt(), OPENING_LAYER)

            else ->
                addBox(out, e.x, e.y, e.width, e.depth, e.rotation, 0.0, room.height, 0xFFE0DACD.toInt(), WALL_LAYER)
        }
    }

    /**
     * Добавляет параллелепипед. (cx, cy) — центр в координатах ПЛАНА, [rotationDeg] — по часовой стрелке,
     * ширина идёт вдоль локальной оси X. Нижняя грань не строится.
     */
    fun addBox(
        out: MutableList<Face>,
        cx: Double, cy: Double, width: Double, depth: Double, rotationDeg: Double,
        z0: Double, z1: Double, color: Int, layer: Int
    ) {
        if (width <= 0 || depth <= 0 || z1 <= z0) return
        val rad = Math.toRadians(rotationDeg)
        val c = cos(rad)
        val s = sin(rad)
        val signs = arrayOf(-1 to -1, 1 to -1, 1 to 1, -1 to 1)
        val bottom = ArrayList<V3>(4)
        val top = ArrayList<V3>(4)
        for ((sx, sy) in signs) {
            val lx = sx * width / 2
            val ly = sy * depth / 2
            val px = cx + lx * c - ly * s
            val py = cy + lx * s + ly * c
            bottom += V3(px, -py, z0)
            top += V3(px, -py, z1)
        }
        val center = V3(cx, -cy, (z0 + z1) / 2)
        out += outward(top, color, layer, center)
        for (i in 0 until 4) {
            val j = (i + 1) % 4
            out += outward(listOf(bottom[i], bottom[j], top[j], top[i]), color, layer, center)
        }
    }

    /** Строит грань и гарантирует, что нормаль смотрит от центра тела наружу. */
    private fun outward(points: List<V3>, color: Int, layer: Int, center: V3): Face {
        val n = (points[1] - points[0]).cross(points[2] - points[0]).normalized()
        val centroid = V3(
            points.sumOf { it.x } / points.size,
            points.sumOf { it.y } / points.size,
            points.sumOf { it.z } / points.size
        )
        return if (n.dot(centroid - center) < 0) Face(points.reversed(), color, layer, n * -1.0)
        else Face(points, color, layer, n)
    }
}
