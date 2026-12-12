package com.ibrohimapk3.roomplanner

import com.ibrohimapk3.roomplanner.core.geometry.GeometryMath
import com.ibrohimapk3.roomplanner.core.geometry.Point2D
import com.ibrohimapk3.roomplanner.domain.geometry.GeometryEngine
import com.ibrohimapk3.roomplanner.domain.geometry.PolygonBuilder
import com.ibrohimapk3.roomplanner.domain.geometry.SideAngleSegment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GeometryEngineTest {

    @Test
    fun `rectangle area and perimeter are accurate`() {
        val room = PolygonBuilder.createRectangle(
            name = "Гостиная",
            widthMeters = 5.0,
            depthMeters = 4.0,
            ceilingHeight = 2.8
        )
        assertEquals(20.0, GeometryEngine.calculateArea(room), 1e-6)
        assertEquals(18.0, GeometryEngine.calculatePerimeter(room), 1e-6)
        assertEquals(4, room.walls.size)
    }

    @Test
    fun `l-shaped polygon area and pointInPolygon work correctly`() {
        val lShape = listOf(
            Point2D(0.0, 0.0),
            Point2D(5.0, 0.0),
            Point2D(5.0, 2.0),
            Point2D(2.0, 2.0),
            Point2D(2.0, 4.0),
            Point2D(0.0, 4.0)
        )
        // Площадь: 5*2 + 2*2 = 14 м²
        assertEquals(14.0, GeometryMath.polygonArea(lShape), 1e-6)
        assertTrue(GeometryMath.pointInPolygon(Point2D(1.0, 3.0), lShape))
        assertTrue(GeometryMath.pointInPolygon(Point2D(4.0, 1.0), lShape))
        // Вырез Г-образной комнаты должен быть снаружи
        assertFalse(GeometryMath.pointInPolygon(Point2D(4.0, 3.0), lShape))
    }

    @Test
    fun `self intersecting polygon is rejected`() {
        val bowtie = listOf(
            Point2D(0.0, 0.0),
            Point2D(4.0, 4.0),
            Point2D(4.0, 0.0),
            Point2D(0.0, 4.0)
        )
        val result = GeometryEngine.validateClosedPolygon(bowtie)
        assertFalse(result.isValid)
        assertNotNull(result.errorMessage)
    }

    @Test
    fun `sides and angles builder constructs expected rectangle vertices`() {
        val pts = PolygonBuilder.buildVerticesFromSidesAndAngles(
            listOf(
                SideAngleSegment(4.0, 0.0),
                SideAngleSegment(3.0, 90.0),
                SideAngleSegment(4.0, 90.0)
            )
        )
        assertEquals(4, pts.size)
        assertEquals(0.0, pts[0].x, 1e-6)
        assertEquals(0.0, pts[0].y, 1e-6)
        assertEquals(4.0, pts[1].x, 1e-6)
        assertEquals(0.0, pts[1].y, 1e-6)
        assertEquals(4.0, pts[2].x, 1e-6)
        assertEquals(3.0, pts[2].y, 1e-6)
        assertEquals(0.0, pts[3].x, 1e-6)
        assertEquals(3.0, pts[3].y, 1e-6)
    }

    @Test
    fun `wall attachment snaps to nearest wall and resolves transform`() {
        val room = PolygonBuilder.createRectangle("Тест", 4.0, 3.0, 2.7)
        val snap = GeometryEngine.findNearestWallPoint(room, Point2D(2.0, 0.1), 0.9)
        assertNotNull(snap)
        assertEquals("w_0", snap!!.wall.id)
        assertEquals(0.5, snap.ratio, 1e-4)
        assertEquals(2.0, snap.x, 1e-4)
        assertEquals(0.0, snap.y, 1e-4)
    }
}
