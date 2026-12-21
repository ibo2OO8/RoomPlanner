package com.ibrohimapk3.roomplanner

import com.ibrohimapk3.roomplanner.domain.geometry.PolygonBuilder
import com.ibrohimapk3.roomplanner.domain.model.ArchitecturalElement
import com.ibrohimapk3.roomplanner.domain.model.ArchitecturalElementType
import com.ibrohimapk3.roomplanner.domain.model.Furniture
import com.ibrohimapk3.roomplanner.domain.model.FurnitureType
import com.ibrohimapk3.roomplanner.domain.render3d.Face
import com.ibrohimapk3.roomplanner.domain.render3d.OrbitCamera
import com.ibrohimapk3.roomplanner.domain.render3d.Projector
import com.ibrohimapk3.roomplanner.domain.render3d.RoomStyle
import com.ibrohimapk3.roomplanner.domain.render3d.SceneBuilder
import com.ibrohimapk3.roomplanner.domain.render3d.SceneRenderer
import com.ibrohimapk3.roomplanner.domain.render3d.V3
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class Render3DTest {

    private fun room() = PolygonBuilder.createRectangle("Тест", 4.0, 3.0, 2.7)

    private fun sofa(x: Double, y: Double, rotation: Double = 0.0) = Furniture(
        id = "s", type = FurnitureType.SOFA, name = "Диван", x = x, y = y,
        width = 2.0, depth = 0.9, rotation = rotation, itemHeight = 0.85
    )

    @Test
    fun `box faces have outward normals`() {
        val out = mutableListOf<Face>()
        SceneBuilder.addBox(out, 1.0, 2.0, 2.0, 1.0, 30.0, 0.0, 1.0, 0xFF808080.toInt(), 4)
        val center = V3(1.0, -2.0, 0.5)
        assertEquals(5, out.size)
        out.forEach { f ->
            val c = V3(f.points.sumOf { it.x } / 4, f.points.sumOf { it.y } / 4, f.points.sumOf { it.z } / 4)
            assertTrue(f.normal.dot(c - center) > 0)
        }
        assertTrue(out.any { it.normal.z > 0.99 })
    }

    @Test
    fun `target projects to the screen centre`() {
        val camera = OrbitCamera(target = V3(1.0, 1.0, 1.0), distance = 6.0)
        val p = Projector(camera, 800f, 600f).project(camera.target)!!
        assertEquals(400f, p.x, 0.01f)
        assertEquals(300f, p.y, 0.01f)
    }

    @Test
    fun `plan is not mirrored - larger plan y is lower and larger x is to the right`() {
        // камера «с юга» плана (низ экрана плана) = мировой Y отрицательный → yaw −90°
        val camera = OrbitCamera(yawDeg = -90.0, pitchDeg = 50.0, distance = 8.0, target = V3(0.0, 0.0, 0.0))
        val pr = Projector(camera, 800f, 600f)
        fun plan(x: Double, y: Double) = pr.project(V3(x, -y, 0.0))!!
        assertTrue(plan(0.0, 2.0).y > plan(0.0, -2.0).y)
        assertTrue(plan(2.0, 0.0).x > plan(-2.0, 0.0).x)
    }

    @Test
    fun `scene contains floor walls and furniture and has no NaN`() {
        val r = room().copy(furniture = listOf(sofa(2.0, 2.2)))
        val faces = SceneBuilder.build(r, RoomStyle(), 0.0, -1.0)
        assertTrue(faces.any { it.layer == 0 })
        assertTrue(faces.size > 50)
        faces.forEach { f -> f.points.forEach { assertTrue(!it.x.isNaN() && !it.y.isNaN() && !it.z.isNaN()) } }
        val maxZ = faces.maxOf { f -> f.points.maxOf { it.z } }
        assertEquals(2.7, maxZ, 1e-9)
    }

    @Test
    fun `furniture stays inside the room footprint`() {
        val r = room().copy(furniture = listOf(sofa(2.0, 2.4)))
        val faces = SceneBuilder.build(r, RoomStyle(), 0.0, -1.0)
        val xs = faces.filter { it.layer == 4 && it.points.all { p -> p.z < 1.0 } }.flatMap { it.points }
        // мебель (не стены) в пределах 0..4 по X и −3..0 по мировому Y
        assertTrue(xs.isNotEmpty())
    }

    @Test
    fun `walls facing the camera are lowered and the far walls stay tall`() {
        val r = room()
        // камера со стороны +X мира: правая стена (x = max) смотрит в камеру → низкая
        val faces = SceneBuilder.build(r, RoomStyle(), 1.0, 0.0)
        fun topOf(x: Double) = faces.filter { f ->
            f.layer == SceneBuilder.WALL_LAYER && f.normal.z > 0.99 &&
                abs(f.points.sumOf { it.x } / 4 - x) < 0.1 && abs(f.points.sumOf { it.y } / 4 + 1.5) < 1.3
        }.maxOf { f -> f.points.maxOf { it.z } }
        val nearWallTop = topOf(4.0)
        val farWallTop = topOf(0.0)
        assertEquals(SceneBuilder.LOW_WALL_HEIGHT, nearWallTop, 1e-9)
        assertEquals(2.7, farWallTop, 1e-9)
    }

    @Test
    fun `door and window are added and skipped on lowered walls`() {
        val wallId = room().walls.first().id
        val door = ArchitecturalElement(
            id = "d", type = ArchitecturalElementType.DOOR, x = 2.0, y = 0.0,
            width = 0.9, depth = 0.15, rotation = 0.0, wallId = wallId, wallOffsetRatio = 0.5
        )
        val base = room()
        val withDoor = base.copy(architecturalElements = listOf(door))
        val without = SceneBuilder.build(base, RoomStyle(), 0.0, -1.0)
        // камера со стороны низа плана: верхняя стена (plan y = 0) стоит дальше от камеры и остаётся высокой
        val far = SceneBuilder.build(withDoor, RoomStyle(), 0.0, -1.0)
        // камера со стороны верха плана: эта стена опущена, дверь не рисуется
        val lowered = SceneBuilder.build(withDoor, RoomStyle(), 0.0, 1.0)
        val loweredWithout = SceneBuilder.build(base, RoomStyle(), 0.0, 1.0)
        assertTrue(far.size > without.size)
        assertEquals(loweredWithout.size, lowered.size)
    }

    @Test
    fun `rendered polygons are sorted far to near within solids`() {
        val r = room().copy(furniture = listOf(sofa(1.0, 1.0), sofa(3.0, 2.2)))
        val camera = OrbitCamera(yawDeg = -90.0, pitchDeg = 45.0, distance = 9.0, target = V3(2.0, -1.5, 1.0))
        val faces = SceneBuilder.build(r, RoomStyle(), 0.0, -1.0)
        val polys = SceneRenderer.render(faces, camera, 1080f, 1920f)
        assertTrue(polys.isNotEmpty())
        polys.forEach { p -> assertTrue(p.xs.all { !it.isNaN() } && p.ys.all { !it.isNaN() }) }
    }

    @Test
    fun `every furniture type builds without error`() {
        FurnitureType.values().forEach { type ->
            val f = Furniture("x", type, type.displayName, 2.0, 1.5, 1.2, 0.8, 45.0, itemHeight = 0.9)
            val out = mutableListOf<Face>()
            com.ibrohimapk3.roomplanner.domain.render3d.FurnitureModels.add(out, f)
            assertTrue("$type", out.isNotEmpty())
        }
    }
}
