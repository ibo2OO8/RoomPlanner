package com.ibrohimapk3.roomplanner

import com.ibrohimapk3.roomplanner.domain.ai.AiAdditionPolicy
import com.ibrohimapk3.roomplanner.domain.ai.AiLayoutPrompt
import com.ibrohimapk3.roomplanner.domain.geometry.ConstraintChecker
import com.ibrohimapk3.roomplanner.domain.geometry.PolygonBuilder
import com.ibrohimapk3.roomplanner.domain.model.Furniture
import com.ibrohimapk3.roomplanner.domain.model.FurnitureCatalog
import com.ibrohimapk3.roomplanner.domain.model.FurnitureCategory
import com.ibrohimapk3.roomplanner.domain.model.FurnitureType
import com.ibrohimapk3.roomplanner.domain.model.isRound
import com.ibrohimapk3.roomplanner.domain.placement.AutoPlacer
import com.ibrohimapk3.roomplanner.domain.render3d.Face
import com.ibrohimapk3.roomplanner.domain.render3d.FurnitureModels
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FurnitureCatalogTest {

    private fun item(id: String, type: FurnitureType, x: Double, y: Double, rotation: Double = 0.0): Furniture {
        val c = FurnitureCatalog.find(type)
        return Furniture(
            id, type, c.defaultName, x, y, c.defaultWidth, c.defaultDepth, rotation,
            c.defaultColorHex, c.defaultElevation, c.defaultHeight
        )
    }

    @Test
    fun `every furniture type is in the catalog with sane sizes`() {
        FurnitureType.entries.forEach { type ->
            val c = FurnitureCatalog.items.filter { it.type == type }
            assertEquals("Тип $type должен быть в каталоге ровно один раз", 1, c.size)
            val i = c.single()
            assertTrue("$type: размеры", i.defaultWidth > 0.0 && i.defaultDepth > 0.0 && i.defaultHeight > 0.0)
            assertTrue("$type: подъём", i.defaultElevation >= 0.0)
        }
    }

    @Test
    fun `every category has items and there are many of them`() {
        FurnitureCategory.entries.forEach { category ->
            assertTrue("В категории $category пусто", FurnitureCatalog.byCategory(category).isNotEmpty())
        }
        assertTrue(FurnitureCatalog.items.size >= 50)
    }

    @Test
    fun `every type has a 3d model`() {
        FurnitureType.entries.forEach { type ->
            val faces = mutableListOf<Face>()
            FurnitureModels.add(faces, item("m", type, 2.0, 2.0))
            assertTrue("Для $type нет 3D-модели", faces.isNotEmpty())
        }
    }

    @Test
    fun `round items are listed`() {
        assertTrue(FurnitureType.ROUND_TABLE.isRound && FurnitureType.POUF.isRound && FurnitureType.PLANT.isRound)
        assertFalse(FurnitureType.SOFA.isRound)
    }

    @Test
    fun `wall cabinet above base cabinet and hood above stove are not an overlap`() {
        val room = PolygonBuilder.createRectangle("Кухня", 4.0, 3.0, 2.7)
        val base = item("b", FurnitureType.BASE_CABINET, 0.9, 0.45)
        val stove = item("s", FurnitureType.STOVE, 1.6, 0.45)
        val wall = item("w", FurnitureType.WALL_CABINET, 0.9, 0.33)
        val hood = item("h", FurnitureType.HOOD, 1.7, 0.4)
        val warnings = ConstraintChecker.validateRoom(room.copy(furniture = listOf(base, stove, wall, hood)))
        assertTrue(warnings.map { it.message }.toString(), warnings.none { it.id.startsWith("f_overlap") })
    }

    @Test
    fun `two floor items still overlap`() {
        val room = PolygonBuilder.createRectangle("Кухня", 4.0, 3.0, 2.7)
        val a = item("a", FurnitureType.STOVE, 1.0, 1.0)
        val b = item("b", FurnitureType.SINK, 1.1, 1.0)
        val warnings = ConstraintChecker.validateRoom(room.copy(furniture = listOf(a, b)))
        assertTrue(warnings.any { it.id.startsWith("f_overlap") })
    }

    @Test
    fun `bathroom and hallway sets are arranged without warnings`() {
        val bath = AutoPlacer.arrange(PolygonBuilder.createRectangle("Ванная", 2.6, 2.2, 2.6), FurnitureCategory.BATHROOM)
        val types = bath.room.furniture.map { it.type }
        assertTrue(types.toString(), FurnitureType.TOILET in types && FurnitureType.WASHBASIN in types)
        assertTrue(ConstraintChecker.validateRoom(bath.room).isEmpty())

        val hall = AutoPlacer.arrange(PolygonBuilder.createRectangle("Прихожая", 3.0, 2.0, 2.6), FurnitureCategory.HALLWAY)
        assertTrue(hall.room.furniture.any { it.type == FurnitureType.SHOE_RACK })
        assertTrue(ConstraintChecker.validateRoom(hall.room).isEmpty())
    }

    @Test
    fun `modular kitchen items can be placed by rules`() {
        val room = PolygonBuilder.createRectangle("Кухня", 4.0, 3.0, 2.7)
        val result = AutoPlacer.place(
            room,
            listOf(FurnitureType.SINK, FurnitureType.STOVE, FurnitureType.BASE_CABINET, FurnitureType.DISHWASHER, FurnitureType.REFRIGERATOR)
        )
        assertTrue("не поместилось: ${result.unplaced}", result.unplaced.isEmpty())
        assertTrue(ConstraintChecker.validateRoom(result.room).isEmpty())
    }

    @Test
    fun `ai policy does not mix kitchen set with modules or repeat a family`() {
        val room = PolygonBuilder.createRectangle("Комната", 5.0, 4.0, 2.7)
        fun user(vararg types: FurnitureType) = types.mapIndexed { i, t -> item("u$i", t, 1.0, 1.0) }

        assertEquals(0, AiAdditionPolicy.remainingFor(FurnitureType.STOVE, user(FurnitureType.KITCHEN_SET)))
        assertEquals(0, AiAdditionPolicy.remainingFor(FurnitureType.KITCHEN_SET, user(FurnitureType.SINK)))
        assertEquals(0, AiAdditionPolicy.remainingFor(FurnitureType.CORNER_SOFA, user(FurnitureType.SOFA)))
        assertEquals(0, AiAdditionPolicy.remainingFor(FurnitureType.ROUND_TABLE, user(FurnitureType.DINING_TABLE)))
        assertEquals(1, AiAdditionPolicy.remainingFor(FurnitureType.STOVE, user(FurnitureType.SINK)))
        assertEquals(2, AiAdditionPolicy.remainingFor(FurnitureType.BASE_CABINET, user(FurnitureType.BASE_CABINET)))

        // Без модулей у пользователя ИИ их не получает
        val withSet = room.copy(furniture = user(FurnitureType.KITCHEN_SET))
        assertTrue(AiLayoutPrompt.catalogFor(FurnitureCategory.KITCHEN).none { it.type == FurnitureType.STOVE })
        assertTrue(AiAdditionPolicy.candidates(withSet, FurnitureCategory.KITCHEN).none { it.type == FurnitureType.STOVE })
        // А если пользователь собирает кухню из модулей — получает и подсказку про высоту
        val modular = room.copy(furniture = user(FurnitureType.SINK))
        val prompt = AiLayoutPrompt.build(modular, FurnitureCategory.KITCHEN, "")
        assertTrue(prompt.contains("- STOVE"))
        assertFalse(prompt.contains("- KITCHEN_SET"))
        assertTrue(prompt.contains("висит на высоте"))
    }

    @Test
    fun `there are many room types and each has a lot of furniture`() {
        val rooms = FurnitureCategory.entries.filter { it != FurnitureCategory.OTHER }
        assertTrue(rooms.size >= 10)
        rooms.forEach { room ->
            val list = FurnitureCatalog.forRoom(room)
            assertTrue("В комнате $room мало мебели: ${list.size}", list.size >= 8)
            assertTrue(AiLayoutPrompt.catalogFor(room).isNotEmpty())
            assertTrue(AiLayoutPrompt.roomHint(room).isNotBlank())
        }
    }

    @Test
    fun `kids room offers beds and desks from other sections`() {
        val types = FurnitureCatalog.forRoom(FurnitureCategory.KIDS_ROOM).map { it.type }
        assertTrue(FurnitureType.KIDS_BED in types && FurnitureType.WARDROBE in types && FurnitureType.OFFICE_CHAIR in types)
        assertFalse(FurnitureType.TOILET in types)
    }

    @Test
    fun `default set of every room type is arranged without warnings`() {
        val sizes = mapOf(
            FurnitureCategory.LIVING_ROOM to (5.0 to 4.0), FurnitureCategory.BEDROOM to (4.0 to 3.5),
            FurnitureCategory.KITCHEN to (4.0 to 3.0), FurnitureCategory.DINING_ROOM to (4.5 to 3.5),
            FurnitureCategory.KIDS_ROOM to (3.8 to 3.0), FurnitureCategory.OFFICE to (3.5 to 3.0),
            FurnitureCategory.BATHROOM to (2.6 to 2.2), FurnitureCategory.HALLWAY to (3.0 to 2.0),
            FurnitureCategory.DRESSING_ROOM to (2.8 to 2.3), FurnitureCategory.BALCONY to (3.6 to 1.4)
        )
        sizes.forEach { (category, size) ->
            val room = PolygonBuilder.createRectangle(category.name, size.first, size.second, 2.7)
            val result = AutoPlacer.arrange(room, category)
            assertTrue("$category: ничего не поставилось", result.room.furniture.size >= 3)
            val warnings = ConstraintChecker.validateRoom(result.room)
            assertTrue("$category: ${warnings.map { it.message }}", warnings.isEmpty())
        }
    }

    @Test
    fun `ai catalog is bound to the room type`() {
        val bath = AiLayoutPrompt.catalogFor(FurnitureCategory.BATHROOM).map { it.type }
        assertTrue(FurnitureType.TOILET in bath && FurnitureType.SOFA !in bath)
        val dining = AiLayoutPrompt.catalogFor(FurnitureCategory.DINING_ROOM).map { it.type }
        assertTrue(FurnitureType.DINING_TABLE in dining && FurnitureType.SIDEBOARD in dining && FurnitureType.CHAIR in dining)
    }
}
