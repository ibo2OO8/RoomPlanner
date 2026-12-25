package com.ibrohimapk3.roomplanner

import com.ibrohimapk3.roomplanner.domain.geometry.ConstraintChecker
import com.ibrohimapk3.roomplanner.domain.geometry.PolygonBuilder
import com.ibrohimapk3.roomplanner.domain.model.ArchitecturalElement
import com.ibrohimapk3.roomplanner.domain.model.ArchitecturalElementType
import com.ibrohimapk3.roomplanner.domain.model.ConstraintType
import com.ibrohimapk3.roomplanner.domain.model.DoorSwingDirection
import com.ibrohimapk3.roomplanner.domain.model.Furniture
import com.ibrohimapk3.roomplanner.domain.model.FurnitureType
import org.junit.Assert.assertTrue
import org.junit.Test

class ConstraintCheckerTest {

    @Test
    fun `furniture cleanly inside room produces no warnings`() {
        val room = PolygonBuilder.createRectangle("Спальня", 5.0, 4.0, 2.7).copy(
            furniture = listOf(
                Furniture("f1", FurnitureType.DOUBLE_BED, "Кровать", 2.5, 2.0, 1.6, 2.0, 0.0)
            )
        )
        val warnings = ConstraintChecker.validateRoom(room)
        assertTrue(warnings.isEmpty())
    }

    @Test
    fun `furniture outside room triggers OUT_OF_BOUNDS`() {
        val room = PolygonBuilder.createRectangle("Спальня", 4.0, 4.0, 2.7).copy(
            furniture = listOf(
                Furniture("f1", FurnitureType.SOFA, "Диван", 3.8, 2.0, 2.0, 0.9, 0.0)
            )
        )
        val warnings = ConstraintChecker.validateRoom(room)
        assertTrue(warnings.any { it.type == ConstraintType.OUT_OF_BOUNDS && "f1" in it.affectedIds })
    }

    @Test
    fun `furniture touching wall thickness triggers OUT_OF_BOUNDS warning`() {
        // Wall at x=0 has halfThickness = 0.075m; sofa center at x=0.45 with depth 0.9 touches x=0.0
        val room = PolygonBuilder.createRectangle("Зал", 5.0, 4.0, 2.7, wallThickness = 0.20).copy(
            furniture = listOf(
                Furniture("f1", FurnitureType.SOFA, "Диван", 0.45, 2.0, 0.9, 2.0, 0.0)
            )
        )
        val warnings = ConstraintChecker.validateRoom(room)
        assertTrue(warnings.any { it.type == ConstraintType.OUT_OF_BOUNDS })
    }

    @Test
    fun `overlapping furniture triggers FURNITURE_OVERLAP while rug does not`() {
        val room = PolygonBuilder.createRectangle("Гостиная", 6.0, 5.0, 2.7).copy(
            furniture = listOf(
                Furniture("rug", FurnitureType.RUG, "Ковёр", 3.0, 2.5, 2.5, 1.8, 0.0),
                Furniture("sofa", FurnitureType.SOFA, "Диван", 3.0, 2.5, 2.0, 0.9, 15.0),
                Furniture("table", FurnitureType.COFFEE_TABLE, "Столик", 3.2, 2.6, 1.1, 0.6, 0.0)
            )
        )
        val warnings = ConstraintChecker.validateRoom(room)
        assertTrue(warnings.any {
            it.type == ConstraintType.FURNITURE_OVERLAP &&
                "sofa" in it.affectedIds &&
                "table" in it.affectedIds
        })
        assertTrue(warnings.none { "rug" in it.affectedIds })
    }

    @Test
    fun `furniture overlapping column triggers ARCHITECTURAL_OVERLAP`() {
        val room = PolygonBuilder.createRectangle("Зал", 5.0, 5.0, 2.7).copy(
            architecturalElements = listOf(
                ArchitecturalElement("col1", ArchitecturalElementType.COLUMN, "Колонна", 2.5, 2.5, 0.5, 0.5)
            ),
            furniture = listOf(
                Furniture("f1", FurnitureType.DINING_TABLE, "Стол", 2.6, 2.5, 1.4, 0.85, 0.0)
            )
        )
        val warnings = ConstraintChecker.validateRoom(room)
        assertTrue(warnings.any { it.type == ConstraintType.ARCHITECTURAL_OVERLAP })
    }

    @Test
    fun `furniture in door swing zone triggers DOOR_BLOCKED`() {
        val room = PolygonBuilder.createRectangle("Прихожая", 4.0, 4.0, 2.7).copy(
            architecturalElements = listOf(
                ArchitecturalElement(
                    id = "d1",
                    type = ArchitecturalElementType.DOOR,
                    name = "Дверь",
                    x = 2.0,
                    y = 0.0,
                    width = 0.9,
                    depth = 0.15,
                    rotation = 0.0,
                    wallId = "w_0",
                    wallOffsetRatio = 0.5,
                    swingDirection = DoorSwingDirection.LEFT_INWARD
                )
            ),
            furniture = listOf(
                Furniture("f1", FurnitureType.WARDROBE, "Шкаф", 2.0, 0.45, 1.2, 0.5, 0.0, itemHeight = 2.1)
            )
        )
        val warnings = ConstraintChecker.validateRoom(room)
        assertTrue(warnings.any { it.type == ConstraintType.DOOR_BLOCKED })
    }

    @Test
    fun `tall furniture in front of window triggers WINDOW_BLOCKED`() {
        val room = PolygonBuilder.createRectangle("Кабинет", 4.0, 4.0, 2.7).copy(
            architecturalElements = listOf(
                ArchitecturalElement(
                    id = "win1",
                    type = ArchitecturalElementType.WINDOW,
                    name = "Окно",
                    x = 2.0,
                    y = 0.0,
                    width = 1.4,
                    depth = 0.15,
                    rotation = 0.0,
                    wallId = "w_0",
                    wallOffsetRatio = 0.5
                )
            ),
            furniture = listOf(
                Furniture("f1", FurnitureType.WARDROBE, "Шкаф", 2.0, 0.45, 1.8, 0.6, 0.0, itemHeight = 2.2)
            )
        )
        val warnings = ConstraintChecker.validateRoom(room)
        assertTrue(warnings.any { it.type == ConstraintType.WINDOW_BLOCKED })
    }

    @Test
    fun `built in stove and sink may overlap the kitchen set footprint`() {
        val room = PolygonBuilder.createRectangle("Кухня", 4.0, 3.5, 2.7).copy(
            furniture = listOf(
                Furniture("set", FurnitureType.KITCHEN_SET, "Гарнитур", 2.0, 0.4, 2.4, 0.6, itemHeight = 0.85),
                Furniture("stove", FurnitureType.STOVE, "Плита", 2.65, 0.4, 0.6, 0.6, itemHeight = 0.9),
                Furniture("sink", FurnitureType.SINK, "Мойка", 1.35, 0.4, 0.6, 0.6, itemHeight = 0.9)
            )
        )

        val warnings = ConstraintChecker.validateRoom(room)

        assertTrue(warnings.none { it.type == ConstraintType.FURNITURE_OVERLAP })
    }

    @Test
    fun `objects stacked at separate heights do not collide`() {
        val room = PolygonBuilder.createRectangle("Кухня", 4.0, 4.0, 2.7).copy(
            furniture = listOf(
                Furniture("counter", FurnitureType.KITCHEN_SET, "Гарнитур", 2.0, 2.0, 1.2, 0.6,
                    itemHeight = 0.85),
                Furniture("hood", FurnitureType.RANGE_HOOD, "Вытяжка", 2.0, 2.0, 0.6, 0.35,
                    elevation = 1.65, itemHeight = 0.45)
            )
        )

        val warnings = ConstraintChecker.validateRoom(room)

        assertTrue(warnings.none { it.type == ConstraintType.FURNITURE_OVERLAP })
    }
}
