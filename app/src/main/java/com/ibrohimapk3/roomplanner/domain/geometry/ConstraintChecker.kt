package com.ibrohimapk3.roomplanner.domain.geometry

import com.ibrohimapk3.roomplanner.core.geometry.GeometryMath
import com.ibrohimapk3.roomplanner.core.geometry.Point2D
import com.ibrohimapk3.roomplanner.domain.model.ArchitecturalElement
import com.ibrohimapk3.roomplanner.domain.model.ArchitecturalElementType
import com.ibrohimapk3.roomplanner.domain.model.ConstraintSeverity
import com.ibrohimapk3.roomplanner.domain.model.ConstraintType
import com.ibrohimapk3.roomplanner.domain.model.ConstraintWarning
import com.ibrohimapk3.roomplanner.domain.model.DoorSwingDirection
import com.ibrohimapk3.roomplanner.domain.model.Furniture
import com.ibrohimapk3.roomplanner.domain.model.FurnitureType
import com.ibrohimapk3.roomplanner.domain.model.Room
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object ConstraintChecker {

    private const val WALL_CLEARANCE_TOLERANCE = 0.008
    private const val WINDOW_CLEARANCE_DEPTH = 0.35

    fun validateRoom(room: Room): List<ConstraintWarning> {
        val polygon = GeometryEngine.toPoints(room.vertices)
        if (polygon.size < 3) return emptyList()

        val warnings = mutableListOf<ConstraintWarning>()
        val wallGeoms = GeometryEngine.wallGeometries(room)
        val halfWall = room.wallThickness / 2.0

        val furnitureCorners = room.furniture.associate { f ->
            f.id to GeometryMath.obbCorners(f.x, f.y, f.width, f.depth, f.rotation)
        }

        // 1. Выход мебели за границы помещения с учётом толщины стен
        for (item in room.furniture) {
            val corners = furnitureCorners.getValue(item.id)
            val outsidePolygon = corners.any { !GeometryMath.pointInPolygon(it, polygon) } ||
                !GeometryMath.pointInPolygon(Point2D(item.x, item.y), polygon)

            val crossesWallEdge = !outsidePolygon && corners.indices.any { ci ->
                val c1 = corners[ci]
                val c2 = corners[(ci + 1) % corners.size]
                wallGeoms.any { wg ->
                    GeometryMath.segmentsIntersect(c1, c2, wg.start, wg.end, includeEndpoints = true)
                }
            }

            val touchesWallThickness = !outsidePolygon && !crossesWallEdge && wallGeoms.any { wg ->
                val cornerTooClose = corners.any { corner ->
                    GeometryMath.distancePointToSegment(corner, wg.start, wg.end) < halfWall - WALL_CLEARANCE_TOLERANCE
                }
                val vertexTooClose = corners.indices.any { ci ->
                    val c1 = corners[ci]
                    val c2 = corners[(ci + 1) % corners.size]
                    GeometryMath.distancePointToSegment(wg.start, c1, c2) < halfWall - WALL_CLEARANCE_TOLERANCE
                }
                cornerTooClose || vertexTooClose
            }

            if (outsidePolygon || crossesWallEdge) {
                warnings.add(
                    ConstraintWarning(
                        id = "oob_${item.id}",
                        type = ConstraintType.OUT_OF_BOUNDS,
                        severity = ConstraintSeverity.ERROR,
                        message = "«${item.name}» выходит за пределы помещения",
                        affectedIds = setOf(item.id)
                    )
                )
            } else if (touchesWallThickness) {
                warnings.add(
                    ConstraintWarning(
                        id = "wall_thick_${item.id}",
                        type = ConstraintType.OUT_OF_BOUNDS,
                        severity = ConstraintSeverity.WARNING,
                        message = "«${item.name}» заходит на толщину внешней стены",
                        affectedIds = setOf(item.id)
                    )
                )
            }
        }

        // 2. Пересечения мебели между собой (ковры не блокируют расстановку поверх них)
        val solidFurniture = room.furniture.filter { it.type != FurnitureType.RUG }
        for (i in solidFurniture.indices) {
            for (j in i + 1 until solidFurniture.size) {
                val a = solidFurniture[i]
                val b = solidFurniture[j]
                if (!verticalRangesOverlap(a, b)) continue
                if (isBuiltIntoKitchenSet(a, b) || isBuiltIntoKitchenSet(b, a)) continue
                val cornersA = furnitureCorners.getValue(a.id)
                val cornersB = furnitureCorners.getValue(b.id)
                if (GeometryMath.polygonsOverlapSAT(cornersA, cornersB)) {
                    warnings.add(
                        ConstraintWarning(
                            id = "f_overlap_${a.id}_${b.id}",
                            type = ConstraintType.FURNITURE_OVERLAP,
                            severity = ConstraintSeverity.ERROR,
                            message = "Пересечение: «${a.name}» и «${b.name}»",
                            affectedIds = setOf(a.id, b.id)
                        )
                    )
                }
            }
        }

        // 3. Пересечения мебели с архитектурными препятствиями, колоннами и перегородками
        val solidObstacles = room.architecturalElements.filter {
            it.type == ArchitecturalElementType.COLUMN ||
                it.type == ArchitecturalElementType.OBSTACLE ||
                it.type == ArchitecturalElementType.PARTITION ||
                it.type == ArchitecturalElementType.INNER_WALL
        }
        for (obstacle in solidObstacles) {
            val obsCorners = GeometryMath.obbCorners(
                obstacle.x,
                obstacle.y,
                obstacle.width,
                obstacle.depth,
                obstacle.rotation
            )
            for (item in solidFurniture) {
                val itemCorners = furnitureCorners.getValue(item.id)
                if (GeometryMath.polygonsOverlapSAT(itemCorners, obsCorners)) {
                    warnings.add(
                        ConstraintWarning(
                            id = "arch_overlap_${item.id}_${obstacle.id}",
                            type = ConstraintType.ARCHITECTURAL_OVERLAP,
                            severity = ConstraintSeverity.ERROR,
                            message = "«${item.name}» пересекается с элементом «${obstacle.name}»",
                            affectedIds = setOf(item.id, obstacle.id)
                        )
                    )
                }
            }
        }

        // 4. Проверка блокировки дверей и окон
        val isCcw = GeometryMath.signedPolygonArea(polygon) > 0.0
        for (element in room.architecturalElements) {
            when (element.type) {
                ArchitecturalElementType.DOOR -> {
                    val swingZone = doorClearanceObb(element, room.wallThickness, isCcw)
                    for (item in solidFurniture) {
                        val itemCorners = furnitureCorners.getValue(item.id)
                        if (GeometryMath.polygonsOverlapSAT(itemCorners, swingZone)) {
                            warnings.add(
                                ConstraintWarning(
                                    id = "door_block_${item.id}_${element.id}",
                                    type = ConstraintType.DOOR_BLOCKED,
                                    severity = ConstraintSeverity.WARNING,
                                    message = "«${item.name}» блокирует открывание двери",
                                    affectedIds = setOf(item.id, element.id)
                                )
                            )
                        }
                    }
                }

                ArchitecturalElementType.WINDOW -> {
                    val windowZone = windowClearanceObb(element, room.wallThickness, isCcw)
                    for (item in solidFurniture) {
                        if (item.itemHeight < 1.0) continue
                        val itemCorners = furnitureCorners.getValue(item.id)
                        if (GeometryMath.polygonsOverlapSAT(itemCorners, windowZone)) {
                            warnings.add(
                                ConstraintWarning(
                                    id = "win_block_${item.id}_${element.id}",
                                    type = ConstraintType.WINDOW_BLOCKED,
                                    severity = ConstraintSeverity.WARNING,
                                    message = "Высокий предмет «${item.name}» перекрывает окно",
                                    affectedIds = setOf(item.id, element.id)
                                )
                            )
                        }
                    }
                }

                else -> Unit
            }
        }

        return warnings
    }

    private fun isBuiltIntoKitchenSet(component: Furniture, cabinet: Furniture): Boolean {
        if (cabinet.type != FurnitureType.KITCHEN_SET || component.type !in BUILT_IN_KITCHEN_TYPES) return false
        return GeometryMath.obbCorners(
            component.x, component.y, component.width, component.depth, component.rotation
        ).all { corner ->
            GeometryMath.pointInObb(
                corner, cabinet.x, cabinet.y, cabinet.width, cabinet.depth, cabinet.rotation
            )
        }
    }

    private fun verticalRangesOverlap(first: Furniture, second: Furniture): Boolean =
        first.elevation < second.elevation + second.itemHeight - GeometryMath.EPSILON &&
            second.elevation < first.elevation + first.itemHeight - GeometryMath.EPSILON

    private val BUILT_IN_KITCHEN_TYPES = setOf(
        FurnitureType.STOVE,
        FurnitureType.OVEN,
        FurnitureType.SINK,
        FurnitureType.DISHWASHER
    )

    private fun inwardNormal(rotationDeg: Double, isPolygonCcw: Boolean): Point2D {
        val rad = rotationDeg * PI / 180.0
        val tx = cos(rad)
        val ty = sin(rad)
        // В экранных/мировых координатах нормаль внутрь зависит от ориентации контура
        return if (isPolygonCcw) Point2D(-ty, tx) else Point2D(ty, -tx)
    }

    private fun doorClearanceObb(
        door: ArchitecturalElement,
        wallThickness: Double,
        isPolygonCcw: Boolean
    ): List<Point2D> {
        val inward = inwardNormal(door.rotation, isPolygonCcw)
        val sign = when (door.swingDirection) {
            DoorSwingDirection.LEFT_INWARD, DoorSwingDirection.RIGHT_INWARD -> 1.0
            DoorSwingDirection.LEFT_OUTWARD, DoorSwingDirection.RIGHT_OUTWARD -> -1.0
        }
        val swingDepth = door.width * 0.85
        val offset = wallThickness / 2.0 + swingDepth / 2.0
        val cx = door.x + inward.x * offset * sign
        val cy = door.y + inward.y * offset * sign
        return GeometryMath.obbCorners(cx, cy, door.width, swingDepth, door.rotation)
    }

    private fun windowClearanceObb(
        window: ArchitecturalElement,
        wallThickness: Double,
        isPolygonCcw: Boolean
    ): List<Point2D> {
        val inward = inwardNormal(window.rotation, isPolygonCcw)
        val offset = wallThickness / 2.0 + WINDOW_CLEARANCE_DEPTH / 2.0
        val cx = window.x + inward.x * offset
        val cy = window.y + inward.y * offset
        return GeometryMath.obbCorners(cx, cy, window.width, WINDOW_CLEARANCE_DEPTH, window.rotation)
    }
}
