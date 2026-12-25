package com.ibrohimapk3.roomplanner

import com.ibrohimapk3.roomplanner.core.geometry.Point2D
import com.ibrohimapk3.roomplanner.domain.geometry.ConstraintChecker
import com.ibrohimapk3.roomplanner.domain.geometry.GeometryEngine
import com.ibrohimapk3.roomplanner.domain.geometry.PolygonBuilder
import com.ibrohimapk3.roomplanner.domain.model.ArchitecturalElement
import com.ibrohimapk3.roomplanner.domain.model.ArchitecturalElementType
import com.ibrohimapk3.roomplanner.domain.model.DoorSwingDirection
import com.ibrohimapk3.roomplanner.domain.model.FurnitureCategory
import com.ibrohimapk3.roomplanner.domain.model.FurnitureType
import com.ibrohimapk3.roomplanner.domain.model.Room
import com.ibrohimapk3.roomplanner.domain.placement.AutoPlacer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class AutoPlacerTest {

    private fun assertNoWarnings(room: Room) {
        val warnings = ConstraintChecker.validateRoom(room)
        assertTrue("Ожидали 0 предупреждений, а есть: ${warnings.map { it.message }}", warnings.isEmpty())
    }

    private fun Room.byType(type: FurnitureType) = furniture.filter { it.type == type }

    @Test
    fun `living room gets full set without any constraint warnings`() {
        val room = PolygonBuilder.createRectangle("Гостиная", 5.0, 4.0, 2.7)
        val result = AutoPlacer.arrange(room, FurnitureCategory.LIVING_ROOM)

        assertTrue("не поместилось: ${result.unplaced}", result.unplaced.isEmpty())
        assertTrue(result.room.byType(FurnitureType.SOFA).size == 1)
        assertTrue(result.room.byType(FurnitureType.TV_STAND).size == 1)
        assertTrue(result.room.byType(FurnitureType.COFFEE_TABLE).size == 1)
        assertNoWarnings(result.room)
    }

    @Test
    fun `sofa stands with its back to a wall`() {
        val room = PolygonBuilder.createRectangle("Гостиная", 5.0, 4.0, 2.7)
        val result = AutoPlacer.place(room, listOf(FurnitureType.SOFA))
        val sofa = result.room.byType(FurnitureType.SOFA).single()

        // Расстояние от центра дивана до ближайшей стены: полтолщины стены + зазор + полглубины
        val distToWalls = listOf(sofa.x, 5.0 - sofa.x, sofa.y, 4.0 - sofa.y)
        val expected = room.wallThickness / 2.0 + 0.02 + sofa.depth / 2.0
        assertTrue("диван не у стены: $sofa", distToWalls.any { abs(it - expected) < 0.02 })
    }

    @Test
    fun `tv stand faces the sofa from the opposite side`() {
        val room = PolygonBuilder.createRectangle("Гостиная", 5.0, 4.0, 2.7)
        val result = AutoPlacer.place(room, listOf(FurnitureType.SOFA, FurnitureType.TV_STAND))
        val sofa = result.room.byType(FurnitureType.SOFA).single()
        val stand = result.room.byType(FurnitureType.TV_STAND).single()

        val dx = sofa.x - stand.x
        val dy = sofa.y - stand.y
        val standRad = Math.toRadians(stand.rotation)
        val facingDot = (dx * -Math.sin(standRad) + dy * Math.cos(standRad)) / Math.hypot(dx, dy)
        assertTrue("тумба не смотрит на диван (cos=$facingDot)", facingDot > 0.7)
    }

    @Test
    fun `coffee table is placed in front of the sofa with the same rotation`() {
        val room = PolygonBuilder.createRectangle("Гостиная", 6.0, 5.0, 2.7)
        val result = AutoPlacer.place(
            room,
            listOf(FurnitureType.SOFA, FurnitureType.COFFEE_TABLE)
        )
        val sofa = result.room.byType(FurnitureType.SOFA).single()
        val table = result.room.byType(FurnitureType.COFFEE_TABLE).single()

        assertEquals(sofa.rotation, table.rotation, 0.5)
        val dist = Math.hypot(sofa.x - table.x, sofa.y - table.y)
        assertEquals(sofa.depth / 2.0 + 0.45 + table.depth / 2.0, dist, 0.02)
    }

    @Test
    fun `bedroom bed has nightstands on both sides`() {
        val room = PolygonBuilder.createRectangle("Спальня", 4.0, 4.0, 2.7)
        val result = AutoPlacer.arrange(room, FurnitureCategory.BEDROOM)

        assertTrue("не поместилось: ${result.unplaced}", result.unplaced.isEmpty())
        val bed = result.room.byType(FurnitureType.DOUBLE_BED).single()
        val stands = result.room.byType(FurnitureType.NIGHTSTAND)
        assertEquals(2, stands.size)
        stands.forEach { stand ->
            val dist = Math.hypot(bed.x - stand.x, bed.y - stand.y)
            assertTrue("тумбочка далеко от кровати: $dist", dist < bed.width / 2.0 + 0.6)
        }
        // Тумбочки по разные стороны кровати
        assertTrue(stands[0].x != stands[1].x || stands[0].y != stands[1].y)
        assertNoWarnings(result.room)
    }

    @Test
    fun `kitchen gets set fridge table and four chairs around the table`() {
        val room = PolygonBuilder.createRectangle("Кухня", 4.0, 3.5, 2.7)
        val result = AutoPlacer.arrange(room, FurnitureCategory.KITCHEN)

        assertTrue("не поместилось: ${result.unplaced}", result.unplaced.isEmpty())
        assertEquals(1, result.room.byType(FurnitureType.KITCHEN_SET).size)
        assertEquals(1, result.room.byType(FurnitureType.REFRIGERATOR).size)
        assertEquals(1, result.room.byType(FurnitureType.STOVE).size)
        assertEquals(1, result.room.byType(FurnitureType.SINK).size)
        val table = result.room.byType(FurnitureType.DINING_TABLE).single()
        val chairs = result.room.byType(FurnitureType.CHAIR)
        assertEquals(4, chairs.size)
        chairs.forEach { chair ->
            val dist = Math.hypot(table.x - chair.x, table.y - chair.y)
            assertTrue("стул далеко от стола: $dist", dist < 1.1)
        }
        assertNoWarnings(result.room)
    }

    @Test
    fun `small kitchen gets only two chairs`() {
        val room = PolygonBuilder.createRectangle("Кухня", 3.5, 3.0, 2.7)
        val result = AutoPlacer.arrange(room, FurnitureCategory.KITCHEN)

        assertEquals(2, result.room.byType(FurnitureType.CHAIR).size)
        assertNoWarnings(result.room)
    }

    @Test
    fun `l shaped room is arranged without warnings`() {
        val points = listOf(
            Point2D(0.0, 0.0), Point2D(6.0, 0.0), Point2D(6.0, 2.5),
            Point2D(3.5, 2.5), Point2D(3.5, 5.0), Point2D(0.0, 5.0)
        )
        val room = PolygonBuilder.createFromPoints("Г-образная", points, 2.7)
        val result = AutoPlacer.arrange(room, FurnitureCategory.LIVING_ROOM)

        assertTrue(result.placed.isNotEmpty())
        assertNoWarnings(result.room)
    }

    @Test
    fun `furniture does not block the door swing or tall items the window`() {
        val base = PolygonBuilder.createRectangle("Спальня", 4.0, 4.0, 2.7)
        val door = ArchitecturalElement(
            id = "door", type = ArchitecturalElementType.DOOR,
            x = 1.0, y = 0.0, width = 0.9, depth = base.wallThickness,
            rotation = 0.0, wallId = "w_0", wallOffsetRatio = 0.25,
            swingDirection = DoorSwingDirection.LEFT_INWARD
        )
        val window = ArchitecturalElement(
            id = "window", type = ArchitecturalElementType.WINDOW,
            x = 4.0, y = 2.0, width = 1.4, depth = base.wallThickness,
            rotation = 90.0, wallId = "w_1", wallOffsetRatio = 0.5
        )
        val room = GeometryEngine.syncWallAttachedElements(
            base.copy(architecturalElements = listOf(door, window))
        )
        val result = AutoPlacer.arrange(room, FurnitureCategory.BEDROOM)

        assertTrue(result.placed.isNotEmpty())
        assertNoWarnings(result.room)
    }

    @Test
    fun `room too small leaves item unplaced and room unchanged`() {
        val room = PolygonBuilder.createRectangle("Чулан", 1.5, 1.5, 2.7)
        val result = AutoPlacer.place(room, listOf(FurnitureType.SOFA))

        assertEquals(listOf(FurnitureType.SOFA), result.unplaced)
        assertTrue(result.placed.isEmpty())
        assertEquals(room, result.room)
    }

    @Test
    fun `second arrange does not duplicate furniture`() {
        val room = PolygonBuilder.createRectangle("Гостиная", 5.0, 4.0, 2.7)
        val first = AutoPlacer.arrange(room, FurnitureCategory.LIVING_ROOM)
        val second = AutoPlacer.arrange(first.room, FurnitureCategory.LIVING_ROOM)

        assertTrue(second.placed.isEmpty())
        assertEquals(first.room.furniture.size, second.room.furniture.size)
    }

    @Test
    fun `existing furniture is kept and treated as an obstacle`() {
        val room = PolygonBuilder.createRectangle("Гостиная", 5.0, 4.0, 2.7)
        val withSofa = AutoPlacer.place(room, listOf(FurnitureType.SOFA)).room
        val sofa = withSofa.byType(FurnitureType.SOFA).single()

        val result = AutoPlacer.arrange(withSofa, FurnitureCategory.LIVING_ROOM)

        assertTrue(result.room.furniture.any { it.id == sofa.id && it.x == sofa.x && it.y == sofa.y })
        assertEquals(1, result.room.byType(FurnitureType.SOFA).size)
        assertNoWarnings(result.room)
    }

    @Test
    fun `result is deterministic`() {
        val room = PolygonBuilder.createRectangle("Спальня", 4.5, 4.0, 2.7)
        val a = AutoPlacer.arrange(room, FurnitureCategory.BEDROOM).placed
        val b = AutoPlacer.arrange(room, FurnitureCategory.BEDROOM).placed

        assertEquals(a.map { Triple(it.type, it.x, it.y) }, b.map { Triple(it.type, it.x, it.y) })
        assertEquals(a.map { it.rotation }, b.map { it.rotation })
    }

    @Test
    fun `category other has nothing to arrange`() {
        val room = PolygonBuilder.createRectangle("Комната", 5.0, 4.0, 2.7)
        val result = AutoPlacer.arrange(room, FurnitureCategory.OTHER)
        assertTrue(result.placed.isEmpty() && result.unplaced.isEmpty())
    }
}
