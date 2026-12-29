package com.ibrohimapk3.roomplanner.domain.render3d

/** Semantic material roles let the app and future AI choose a coordinated furniture palette. */
enum class FurnitureMaterialRole { BASE, UPHOLSTERY, WOOD, METAL, GLASS, STONE, ACCENT }

data class FurnitureStyle(
    val baseColor: Int,
    val colorsByRole: Map<FurnitureMaterialRole, Int> = emptyMap()
) {
    fun colorFor(role: FurnitureMaterialRole): Int = colorsByRole[role] ?: baseColor
}

object FurnitureMaterialRoles {
    fun fromMaterialName(name: String): FurnitureMaterialRole {
        val value = name.lowercase()
        return when {
            listOf("couch", "cushion", "cushin", "fabric", "cloth", "upholstery").any { value.contains(it) } ->
                FurnitureMaterialRole.UPHOLSTERY
            listOf("wood", "timber").any { value.contains(it) } -> FurnitureMaterialRole.WOOD
            listOf("metal", "steel", "iron", "chrome").any { value.contains(it) } -> FurnitureMaterialRole.METAL
            listOf("glass", "mirror").any { value.contains(it) } -> FurnitureMaterialRole.GLASS
            listOf("marble", "stone").any { value.contains(it) } -> FurnitureMaterialRole.STONE
            listOf("accent", "red", "orange").any { value.contains(it) } -> FurnitureMaterialRole.ACCENT
            else -> FurnitureMaterialRole.BASE
        }
    }
}
