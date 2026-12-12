package com.ibrohimapk3.roomplanner.core.geometry

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

data class Point2D(
    val x: Double,
    val y: Double
)

data class BoundingBox(
    val minX: Double,
    val minY: Double,
    val maxX: Double,
    val maxY: Double
) {
    val width: Double get() = (maxX - minX).coerceAtLeast(0.0)
    val depth: Double get() = (maxY - minY).coerceAtLeast(0.0)
    val centerX: Double get() = (minX + maxX) / 2.0
    val centerY: Double get() = (minY + maxY) / 2.0
}

data class SegmentProjection(
    val point: Point2D,
    val ratio: Double,
    val distance: Double
)

object GeometryMath {

    const val EPSILON = 1e-6

    fun distance(a: Point2D, b: Point2D): Double = hypot(b.x - a.x, b.y - a.y)

    fun midpoint(a: Point2D, b: Point2D): Point2D =
        Point2D((a.x + b.x) / 2.0, (a.y + b.y) / 2.0)

    fun segmentAngleDegrees(a: Point2D, b: Point2D): Double =
        Math.toDegrees(atan2(b.y - a.y, b.x - a.x))

    fun normalizeAngleDegrees(angle: Double): Double {
        var result = angle % 360.0
        if (result < 0.0) result += 360.0
        return result
    }

    /**
     * Площадь простого замкнутого многоугольника по формуле Гаусса (в м²).
     */
    fun polygonArea(points: List<Point2D>): Double {
        if (points.size < 3) return 0.0
        var sum = 0.0
        for (i in points.indices) {
            val current = points[i]
            val next = points[(i + 1) % points.size]
            sum += current.x * next.y - next.x * current.y
        }
        return abs(sum) / 2.0
    }

    fun polygonPerimeter(points: List<Point2D>): Double {
        if (points.size < 2) return 0.0
        var sum = 0.0
        for (i in points.indices) {
            val current = points[i]
            val next = points[(i + 1) % points.size]
            sum += distance(current, next)
        }
        return sum
    }

    fun signedPolygonArea(points: List<Point2D>): Double {
        if (points.size < 3) return 0.0
        var sum = 0.0
        for (i in points.indices) {
            val current = points[i]
            val next = points[(i + 1) % points.size]
            sum += current.x * next.y - next.x * current.y
        }
        return sum / 2.0
    }

    fun boundingBox(points: List<Point2D>): BoundingBox {
        if (points.isEmpty()) return BoundingBox(0.0, 0.0, 0.0, 0.0)
        var minX = Double.POSITIVE_INFINITY
        var minY = Double.POSITIVE_INFINITY
        var maxX = Double.NEGATIVE_INFINITY
        var maxY = Double.NEGATIVE_INFINITY
        for (p in points) {
            if (p.x < minX) minX = p.x
            if (p.y < minY) minY = p.y
            if (p.x > maxX) maxX = p.x
            if (p.y > maxY) maxY = p.y
        }
        return BoundingBox(minX, minY, maxX, maxY)
    }

    private fun cross(o: Point2D, a: Point2D, b: Point2D): Double =
        (a.x - o.x) * (b.y - o.y) - (a.y - o.y) * (b.x - o.x)

    private fun onSegment(p: Point2D, a: Point2D, b: Point2D): Boolean {
        return p.x <= max(a.x, b.x) + EPSILON &&
            p.x >= min(a.x, b.x) - EPSILON &&
            p.y <= max(a.y, b.y) + EPSILON &&
            p.y >= min(a.y, b.y) - EPSILON
    }

    fun segmentsIntersect(
        a1: Point2D,
        a2: Point2D,
        b1: Point2D,
        b2: Point2D,
        includeEndpoints: Boolean = true
    ): Boolean {
        if (!includeEndpoints) {
            val sharesEndpoint =
                distance(a1, b1) < EPSILON || distance(a1, b2) < EPSILON ||
                    distance(a2, b1) < EPSILON || distance(a2, b2) < EPSILON
            if (sharesEndpoint) return false
        }

        val d1 = cross(b1, b2, a1)
        val d2 = cross(b1, b2, a2)
        val d3 = cross(a1, a2, b1)
        val d4 = cross(a1, a2, b2)

        if (((d1 > EPSILON && d2 < -EPSILON) || (d1 < -EPSILON && d2 > EPSILON)) &&
            ((d3 > EPSILON && d4 < -EPSILON) || (d3 < -EPSILON && d4 > EPSILON))
        ) {
            return true
        }

        if (abs(d1) <= EPSILON && onSegment(a1, b1, b2)) return true
        if (abs(d2) <= EPSILON && onSegment(a2, b1, b2)) return true
        if (abs(d3) <= EPSILON && onSegment(b1, a1, a2)) return true
        if (abs(d4) <= EPSILON && onSegment(b2, a1, a2)) return true

        return false
    }

    fun hasSelfIntersections(points: List<Point2D>, isClosed: Boolean = true): Boolean {
        val n = points.size
        if (n < 4) return false
        val edgeCount = if (isClosed) n else n - 1
        for (i in 0 until edgeCount) {
            val a1 = points[i]
            val a2 = points[(i + 1) % n]
            for (j in i + 1 until edgeCount) {
                val isAdjacent = j == i + 1 || (isClosed && i == 0 && j == edgeCount - 1)
                if (isAdjacent) continue
                val b1 = points[j]
                val b2 = points[(j + 1) % n]
                if (segmentsIntersect(a1, a2, b1, b2, includeEndpoints = true)) {
                    return true
                }
            }
        }
        return false
    }

    /**
     * Проверка принадлежности точки замкнутому многоугольнику методом Ray Casting.
     */
    fun pointInPolygon(point: Point2D, polygon: List<Point2D>): Boolean {
        if (polygon.size < 3) return false
        for (i in polygon.indices) {
            val a = polygon[i]
            val b = polygon[(i + 1) % polygon.size]
            if (distancePointToSegment(point, a, b) <= EPSILON) {
                return true
            }
        }
        var inside = false
        var j = polygon.lastIndex
        for (i in polygon.indices) {
            val pi = polygon[i]
            val pj = polygon[j]
            val intersects = ((pi.y > point.y) != (pj.y > point.y)) &&
                (point.x < (pj.x - pi.x) * (point.y - pi.y) / ((pj.y - pi.y) + 1e-18) + pi.x)
            if (intersects) inside = !inside
            j = i
        }
        return inside
    }

    fun projectPointOntoSegment(p: Point2D, a: Point2D, b: Point2D): SegmentProjection {
        val dx = b.x - a.x
        val dy = b.y - a.y
        val lenSq = dx * dx + dy * dy
        if (lenSq < EPSILON * EPSILON) {
            return SegmentProjection(a, 0.0, distance(p, a))
        }
        val t = (((p.x - a.x) * dx + (p.y - a.y) * dy) / lenSq).coerceIn(0.0, 1.0)
        val proj = Point2D(a.x + t * dx, a.y + t * dy)
        return SegmentProjection(proj, t, distance(p, proj))
    }

    fun distancePointToSegment(p: Point2D, a: Point2D, b: Point2D): Double =
        projectPointOntoSegment(p, a, b).distance

    /**
     * Вычисляет 4 вершины ориентированного прямоугольника (OBB) в мировых координатах.
     */
    fun obbCorners(
        centerX: Double,
        centerY: Double,
        width: Double,
        depth: Double,
        rotationDeg: Double
    ): List<Point2D> {
        val rad = rotationDeg * PI / 180.0
        val cosR = cos(rad)
        val sinR = sin(rad)
        val hw = width / 2.0
        val hd = depth / 2.0

        val localCorners = listOf(
            Point2D(-hw, -hd),
            Point2D(hw, -hd),
            Point2D(hw, hd),
            Point2D(-hw, hd)
        )
        return localCorners.map { local ->
            Point2D(
                x = centerX + local.x * cosR - local.y * sinR,
                y = centerY + local.x * sinR + local.y * cosR
            )
        }
    }

    fun pointInObb(
        point: Point2D,
        centerX: Double,
        centerY: Double,
        width: Double,
        depth: Double,
        rotationDeg: Double
    ): Boolean {
        val rad = -rotationDeg * PI / 180.0
        val cosR = cos(rad)
        val sinR = sin(rad)
        val dx = point.x - centerX
        val dy = point.y - centerY
        val localX = dx * cosR - dy * sinR
        val localY = dx * sinR + dy * cosR
        return abs(localX) <= width / 2.0 + EPSILON && abs(localY) <= depth / 2.0 + EPSILON
    }

    /**
     * Проверка пересечения двух выпуклых полигонов / OBB по теореме о разделяющей оси (SAT).
     */
    fun polygonsOverlapSAT(polyA: List<Point2D>, polyB: List<Point2D>, tolerance: Double = 1e-4): Boolean {
        if (polyA.size < 3 || polyB.size < 3) return false
        val axes = buildList {
            addAll(edgeNormals(polyA))
            addAll(edgeNormals(polyB))
        }
        for (axis in axes) {
            val (minA, maxA) = projectPolygon(polyA, axis)
            val (minB, maxB) = projectPolygon(polyB, axis)
            if (maxA <= minB + tolerance || maxB <= minA + tolerance) {
                return false
            }
        }
        return true
    }

    private fun edgeNormals(poly: List<Point2D>): List<Point2D> {
        val normals = ArrayList<Point2D>(poly.size)
        for (i in poly.indices) {
            val p1 = poly[i]
            val p2 = poly[(i + 1) % poly.size]
            val dx = p2.x - p1.x
            val dy = p2.y - p1.y
            val len = hypot(dx, dy)
            if (len > EPSILON) {
                normals.add(Point2D(-dy / len, dx / len))
            }
        }
        return normals
    }

    private fun projectPolygon(poly: List<Point2D>, axis: Point2D): Pair<Double, Double> {
        var minProj = Double.POSITIVE_INFINITY
        var maxProj = Double.NEGATIVE_INFINITY
        for (p in poly) {
            val proj = p.x * axis.x + p.y * axis.y
            if (proj < minProj) minProj = proj
            if (proj > maxProj) maxProj = proj
        }
        return minProj to maxProj
    }
}
