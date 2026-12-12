package com.ibrohimapk3.roomplanner

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.ibrohimapk3.roomplanner.core.coordinate_system.ViewportState
import com.ibrohimapk3.roomplanner.core.geometry.Point2D
import com.ibrohimapk3.roomplanner.data.local.RoomMapper
import com.ibrohimapk3.roomplanner.domain.geometry.PolygonBuilder
import com.ibrohimapk3.roomplanner.domain.model.ArchitecturalElement
import com.ibrohimapk3.roomplanner.domain.model.ArchitecturalElementType
import com.ibrohimapk3.roomplanner.domain.model.Furniture
import com.ibrohimapk3.roomplanner.domain.model.FurnitureType
import org.junit.Assert.assertEquals
import org.junit.Test

class CoordinateSystemAndMapperTest {

    @Test
    fun `worldToScreen and screenToWorld are inverse operations`() {
        val viewport = ViewportState(
            cameraCenterWorld = Point2D(3.2, 1.8),
            basePixelsPerMeter = 90f,
            zoom = 1.75f
        )
        val canvasSize = Size(1080f, 1600f)
        val worldPt = Point2D(4.65, 2.35)
        val screenPt = viewport.worldToScreen(worldPt, canvasSize)
        val roundTrip = viewport.screenToWorld(screenPt, canvasSize)

        assertEquals(worldPt.x, roundTrip.x, 1e-4)
        assertEquals(worldPt.y, roundTrip.y, 1e-4)
    }

    @Test
    fun `zoomAroundScreenPoint keeps focal world point invariant`() {
        val viewport = ViewportState(
            cameraCenterWorld = Point2D(2.0, 2.0),
            basePixelsPerMeter = 90f,
            zoom = 1.0f
        )
        val canvasSize = Size(1000f, 1000f)
        val focalScreen = Offset(740f, 320f)
        val worldBefore = viewport.screenToWorld(focalScreen, canvasSize)

        val zoomed = viewport.zoomAroundScreenPoint(1.8f, focalScreen, canvasSize)
        val worldAfter = zoomed.screenToWorld(focalScreen, canvasSize)

        assertEquals(worldBefore.x, worldAfter.x, 1e-4)
        assertEquals(worldBefore.y, worldAfter.y, 1e-4)
    }

    @Test
    fun `room mapper preserves full geometry and elements`() {
        val room = PolygonBuilder.createRectangle("Студия", 6.0, 4.5, 2.85).copy(
            furniture = listOf(
                Furniture("f1", FurnitureType.SOFA, "Диван", 2.0, 1.5, 2.0, 0.9, 90.0)
            ),
            architecturalElements = listOf(
                ArchitecturalElement(
                    id = "d1",
                    type = ArchitecturalElementType.DOOR,
                    name = "Дверь",
                    x = 3.0,
                    y = 0.0,
                    width = 0.9,
                    depth = 0.15,
                    rotation = 0.0,
                    wallId = "w_0",
                    wallOffsetRatio = 0.5
                )
            )
        )

        val entity = RoomMapper.toEntity(room)
        val restored = RoomMapper.toDomain(entity)

        assertEquals(room.id, restored.id)
        assertEquals(room.name, restored.name)
        assertEquals(room.height, restored.height, 1e-6)
        assertEquals(room.vertices.size, restored.vertices.size)
        assertEquals(room.walls.size, restored.walls.size)
        assertEquals(1, restored.furniture.size)
        assertEquals(90.0, restored.furniture.first().rotation, 1e-6)
        assertEquals(1, restored.architecturalElements.size)
        assertEquals("w_0", restored.architecturalElements.first().wallId)
    }
}
