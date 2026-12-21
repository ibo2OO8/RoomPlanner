package com.ibrohimapk3.roomplanner.domain.render3d

import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Точка/вектор в мировых 3D-координатах (метры).
 * Мир: X вправо, Y вперёд, Z вверх. Точка плана (x, y) попадает в мир как (x, -y),
 * поэтому вид сверху совпадает с 2D-планом, без зеркального отражения.
 */
data class V3(val x: Double, val y: Double, val z: Double) {
    operator fun plus(o: V3) = V3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: V3) = V3(x - o.x, y - o.y, z - o.z)
    operator fun times(k: Double) = V3(x * k, y * k, z * k)
    fun dot(o: V3) = x * o.x + y * o.y + z * o.z
    fun cross(o: V3) = V3(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x)
    fun length() = sqrt(dot(this))
    fun normalized(): V3 {
        val l = length()
        return if (l < 1e-12) V3(0.0, 0.0, 1.0) else V3(x / l, y / l, z / l)
    }
}

/**
 * Орбитальная камера: смотрит на [target] с расстояния [distance].
 * [yawDeg] — направление, откуда смотрим, в мировой плоскости (0° = со стороны +X, 90° = со стороны +Y);
 * [pitchDeg] — высота над горизонтом (90° = строго сверху).
 */
data class OrbitCamera(
    val yawDeg: Double = -60.0,
    val pitchDeg: Double = 45.0,
    val distance: Double = 8.0,
    val target: V3 = V3(0.0, 0.0, 1.0)
) {
    fun eye(): V3 {
        val yaw = Math.toRadians(yawDeg)
        val pitch = Math.toRadians(pitchDeg)
        return target + V3(cos(pitch) * cos(yaw), cos(pitch) * sin(yaw), sin(pitch)) * distance
    }

    fun orbited(deltaYawDeg: Double, deltaPitchDeg: Double) = copy(
        yawDeg = yawDeg + deltaYawDeg,
        pitchDeg = (pitchDeg + deltaPitchDeg).coerceIn(MIN_PITCH, MAX_PITCH)
    )

    fun zoomed(factor: Double, minDistance: Double, maxDistance: Double) =
        copy(distance = (distance / factor).coerceIn(minDistance, maxDistance))

    companion object {
        const val MIN_PITCH = 8.0
        const val MAX_PITCH = 89.0
    }
}

data class ScreenPoint(val x: Float, val y: Float, val depth: Double)

/** Перспективная проекция мировых точек на экран размером [width]×[height] пикселей. */
class Projector(
    private val camera: OrbitCamera,
    private val width: Float,
    private val height: Float,
    fovDeg: Double = 50.0
) {
    val eye: V3 = camera.eye()
    private val forward: V3 = (camera.target - eye).normalized()
    private val right: V3 = forward.cross(V3(0.0, 0.0, 1.0)).normalized()
    private val up: V3 = right.cross(forward)
    private val focal: Double = min(width, height) / 2.0 / tan(Math.toRadians(fovDeg) / 2.0)

    fun depth(p: V3): Double = (p - eye).dot(forward)

    fun project(p: V3): ScreenPoint? {
        val v = p - eye
        val d = v.dot(forward)
        if (d < NEAR) return null
        val sx = width / 2.0 + v.dot(right) / d * focal
        val sy = height / 2.0 - v.dot(up) / d * focal
        return ScreenPoint(sx.toFloat(), sy.toFloat(), d)
    }

    private companion object {
        const val NEAR = 0.1
    }
}
