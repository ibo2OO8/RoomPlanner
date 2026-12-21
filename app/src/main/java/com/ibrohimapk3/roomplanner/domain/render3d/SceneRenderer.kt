package com.ibrohimapk3.roomplanner.domain.render3d

import kotlin.math.max

/** Готовый к рисованию многоугольник на экране. */
class RenderedPoly(val xs: FloatArray, val ys: FloatArray, val color: Int)

/** Превращает грани сцены в упорядоченные (от дальних к ближним) экранные многоугольники. */
object SceneRenderer {

    private val light = V3(-0.45, -0.35, 0.82).normalized()

    fun render(faces: List<Face>, camera: OrbitCamera, width: Float, height: Float): List<RenderedPoly> {
        val projector = Projector(camera, width, height)
        val eye = projector.eye

        class Item(val poly: RenderedPoly, val layer: Int, val distance: Double)

        val items = ArrayList<Item>(faces.size)
        for (face in faces) {
            val centroid = V3(
                face.points.sumOf { it.x } / face.points.size,
                face.points.sumOf { it.y } / face.points.size,
                face.points.sumOf { it.z } / face.points.size
            )
            if (face.normal.dot(eye - centroid) <= 0) continue // задняя грань

            val xs = FloatArray(face.points.size)
            val ys = FloatArray(face.points.size)
            var visible = true
            for ((i, p) in face.points.withIndex()) {
                val sp = projector.project(p)
                if (sp == null) {
                    visible = false
                    break
                }
                xs[i] = sp.x
                ys[i] = sp.y
            }
            if (!visible) continue

            val brightness = 0.55 + 0.45 * max(0.0, face.normal.dot(light))
            items += Item(
                RenderedPoly(xs, ys, FurnitureModels.shade(face.color, brightness)),
                face.layer,
                (centroid - eye).length()
            )
        }
        return items.sortedWith(compareBy<Item> { it.layer }.thenByDescending { it.distance }).map { it.poly }
    }
}
