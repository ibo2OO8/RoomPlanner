package com.ibrohimapk3.roomplanner

import com.ibrohimapk3.roomplanner.domain.model.Furniture
import com.ibrohimapk3.roomplanner.domain.model.FurnitureType
import com.ibrohimapk3.roomplanner.domain.render3d.FurnitureMaterialRole
import com.ibrohimapk3.roomplanner.domain.render3d.FurnitureMaterialRoles
import com.ibrohimapk3.roomplanner.domain.render3d.FurnitureModelCatalog
import com.ibrohimapk3.roomplanner.domain.render3d.FurnitureStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class FurnitureModelCatalogTest {

    @Test
    fun everyFurnitureTypeResolvesToARealisticGlbPath() {
        assertEquals(FurnitureType.values().toSet(), FurnitureModelCatalog.supportedTypes())

        FurnitureType.values().forEach { type ->
            val spec = FurnitureModelCatalog.forType(type)
            assertNotNull("Missing model mapping for $type", spec)
            assertTrue(spec!!.asset.startsWith("models/realistic/"))
            assertEquals(".glb", spec.asset.substringAfterLast('.').let { ".$it" })
        }
    }

    @Test
    fun realisticModelPathsAreUniqueAndPresentForTheWholeCatalog() {
        assertEquals(103, FurnitureModelCatalog.assetPaths().size)
        assertTrue(FurnitureModelCatalog.assetPaths().all { it.startsWith("models/realistic/") })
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
        assertEquals(210.0, spec.yawFor(furniture), 1e-9)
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

    @Test
    fun allCatalogAssetsExistAndNoUnusedGlbsRemain() {
        val assetsDir = listOf(File("src/main/assets"), File("app/src/main/assets")).first { it.isDirectory }
        val expected = FurnitureModelCatalog.assetPaths()
        val missing = expected.filterNot { File(assetsDir, it).isFile }
        assertTrue("Missing GLB assets: $missing", missing.isEmpty())

        val modelsDir = File(assetsDir, "models")
        val actual = modelsDir.walkTopDown()
            .filter { it.isFile && it.extension.equals("glb", ignoreCase = true) }
            .map { it.relativeTo(assetsDir).invariantSeparatorsPath }
            .toSet()
        val unused = actual - expected
        assertTrue("Unused GLB assets found: $unused", unused.isEmpty())
    }
}
