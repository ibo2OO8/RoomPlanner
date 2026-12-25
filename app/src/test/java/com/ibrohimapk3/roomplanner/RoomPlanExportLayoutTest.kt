package com.ibrohimapk3.roomplanner

import com.ibrohimapk3.roomplanner.core.export.PlanExportLayoutBuilder
import com.ibrohimapk3.roomplanner.domain.geometry.PolygonBuilder
import com.ibrohimapk3.roomplanner.domain.model.Furniture
import com.ibrohimapk3.roomplanner.domain.model.FurnitureCatalog
import com.ibrohimapk3.roomplanner.domain.model.FurnitureType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RoomPlanExportLayoutTest {

    @Test
    fun `export layout includes room wall lengths and furniture dimensions`() {
        val room = PolygonBuilder.createRectangle("Кухня", 5.0, 4.0, 2.7).copy(
            furniture = listOf(
                Furniture("table", FurnitureType.DINING_TABLE, "Стол", 2.5, 2.0, 1.4, 0.85),
                Furniture("stove", FurnitureType.STOVE, "Плита", 1.0, 0.5, 0.6, 0.6)
            )
        )

        val layout = PlanExportLayoutBuilder.build(room, 1600, 1100)

        assertEquals(4, layout.wallDimensions.size)
        assertEquals(listOf(5.0, 4.0, 5.0, 4.0), layout.wallDimensions.map { it.lengthMeters })
        assertEquals(2, layout.objects.size)
        assertEquals(2, layout.furnitureLegend.size)
        assertTrue(layout.furnitureLegend.any { it.contains("1.40 × 0.85 м") })
        assertTrue(layout.furnitureLegend.any { it.contains("0.60 × 0.60 м") })
        assertTrue(layout.scalePixelsPerMeter > 0f)
    }

    @Test
    fun `export layout fits a non rectangular room on page`() {
        val room = PolygonBuilder.createFromPoints(
            "Г образная",
            listOf(
                com.ibrohimapk3.roomplanner.core.geometry.Point2D(0.0, 0.0),
                com.ibrohimapk3.roomplanner.core.geometry.Point2D(5.0, 0.0),
                com.ibrohimapk3.roomplanner.core.geometry.Point2D(5.0, 2.0),
                com.ibrohimapk3.roomplanner.core.geometry.Point2D(2.0, 2.0),
                com.ibrohimapk3.roomplanner.core.geometry.Point2D(2.0, 4.0),
                com.ibrohimapk3.roomplanner.core.geometry.Point2D(0.0, 4.0)
            ),
            2.7
        )

        val layout = PlanExportLayoutBuilder.build(room, 1191, 842)

        assertEquals(6, layout.roomPolygon.size)
        assertEquals(6, layout.wallDimensions.size)
        assertTrue(layout.roomPolygon.all { it.x in 0f..1191f && it.y in 0f..842f })
    }

    @Test
    fun `every furniture type has catalog dimensions`() {
        assertEquals(FurnitureType.entries.toSet(), FurnitureCatalog.items.map { it.type }.toSet())
    }
}
