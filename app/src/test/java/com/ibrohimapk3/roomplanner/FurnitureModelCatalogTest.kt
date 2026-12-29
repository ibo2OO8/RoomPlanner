package com.ibrohimapk3.roomplanner

import com.ibrohimapk3.roomplanner.domain.model.Furniture
import com.ibrohimapk3.roomplanner.domain.model.FurnitureType
import com.ibrohimapk3.roomplanner.domain.render3d.FurnitureMaterialRole
import com.ibrohimapk3.roomplanner.domain.render3d.FurnitureMaterialRoles
import com.ibrohimapk3.roomplanner.domain.render3d.FurnitureModelCatalog
import com.ibrohimapk3.roomplanner.domain.render3d.FurnitureStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class FurnitureModelCatalogTest {

    @Test
    fun supportedFurnitureTypesResolveToBundledGlbPaths() {
        val supported = listOf(
            FurnitureType.SOFA, FurnitureType.CORNER_SOFA, FurnitureType.DAYBED,
            FurnitureType.SINGLE_BED, FurnitureType.DOUBLE_BED, FurnitureType.BUNK_BED,
            FurnitureType.CHAIR, FurnitureType.ROUND_TABLE, FurnitureType.REFRIGERATOR,
            FurnitureType.STOVE, FurnitureType.SINK, FurnitureType.BATHTUB,
            FurnitureType.TOILET, FurnitureType.WASHING_MACHINE, FurnitureType.PLANT
        )

        supported.forEach { type ->
            val spec = FurnitureModelCatalog.forType(type)
            assertNotNull("Missing model mapping for $type", spec)
            assertEquals("models/", spec!!.asset.substringBeforeLast('/') + "/")
            assertEquals(".glb", spec.asset.substringAfterLast('.').let { ".$it" })
        }
    }

    @Test
    fun unsupportedTypesUseFallbackInsteadOfInventingAModel() {
        assertNull(FurnitureModelCatalog.forType(FurnitureType.KITCHEN_SET))
        assertNull(FurnitureModelCatalog.forType(FurnitureType.CUSTOM_ITEM))
    }

    @Test
    fun scaleForMatchesRequestedWidthHeightAndDepth() {
        val furniture = Furniture(
            id = "sofa-1",
            type = FurnitureType.SOFA,
            name = "Sofa",
            x = 1.0,
            y = 2.0,
            width = 2.1,
            depth = 0.9,
            rotation = 30.0,
            itemHeight = 0.85
        )
        val spec = requireNotNull(FurnitureModelCatalog.forType(furniture.type))
        val scale = spec.scaleFor(furniture)

        assertEquals(furniture.width, scale.x * spec.bounds.width, 1e-9)
        assertEquals(furniture.itemHeight, scale.y * spec.bounds.height, 1e-9)
        assertEquals(furniture.depth, scale.z * spec.bounds.depth, 1e-9)
        assertEquals(150.0, spec.yawFor(furniture), 1e-9)
    }

    @Test
    fun materialRoleColorOverridesBaseAndUnknownMaterialsUseItemColor() {
        val style = FurnitureStyle(
            baseColor = 0xFF112233.toInt(),
            colorsByRole = mapOf(FurnitureMaterialRole.WOOD to 0xFF665544.toInt())
        )

        assertEquals(FurnitureMaterialRole.WOOD, FurnitureMaterialRoles.fromMaterialName("Dark_Wood"))
        assertEquals(FurnitureMaterialRole.UPHOLSTERY, FurnitureMaterialRoles.fromMaterialName("Couch_Blue"))
        assertEquals(0xFF665544.toInt(), style.colorFor(FurnitureMaterialRoles.fromMaterialName("Wood_Light")))
        assertEquals(0xFF112233.toInt(), style.colorFor(FurnitureMaterialRoles.fromMaterialName("White")))
    }
}
