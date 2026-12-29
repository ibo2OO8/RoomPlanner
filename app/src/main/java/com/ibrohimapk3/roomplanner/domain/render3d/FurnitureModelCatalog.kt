package com.ibrohimapk3.roomplanner.domain.render3d

import com.ibrohimapk3.roomplanner.domain.model.Furniture
import com.ibrohimapk3.roomplanner.domain.model.FurnitureType

/** Normalized GLB bounds after the source model's authored node transform (X, up, depth). */
data class ModelBoundsRatio(val width: Double, val height: Double, val depth: Double) {
    init {
        require(width > 0.0 && height > 0.0 && depth > 0.0)
    }
}

data class FurnitureModelSpec(
    val asset: String,
    val bounds: ModelBoundsRatio,
    /** Additional yaw in the app's clockwise plan convention. */
    val forwardCorrectionDeg: Double = 180.0
) {
    fun scaleFor(furniture: Furniture): ModelScale = ModelScale(
        x = furniture.width / bounds.width,
        y = furniture.itemHeight / bounds.height,
        z = furniture.depth / bounds.depth
    )

    fun yawFor(furniture: Furniture): Double = -furniture.rotation + forwardCorrectionDeg
}

data class ModelScale(val x: Double, val y: Double, val z: Double)

/** CC0 GLB mapping. Missing types deliberately use the existing box fallback. */
object FurnitureModelCatalog {
    private val models = mapOf(
        "sofa" to FurnitureModelSpec("models/sofa.glb", ModelBoundsRatio(1.0, 0.4074, 0.4700)),
        "sofa_large" to FurnitureModelSpec("models/sofa_large.glb", ModelBoundsRatio(1.0, 0.3847, 0.3639)),
        "sofa_corner" to FurnitureModelSpec("models/sofa_corner.glb", ModelBoundsRatio(1.0, 0.4028, 0.7707)),
        "bed_single" to FurnitureModelSpec("models/bed_single.glb", ModelBoundsRatio(0.5023, 0.3438, 1.0)),
        "bed_double" to FurnitureModelSpec("models/bed_double.glb", ModelBoundsRatio(0.7752, 0.3073, 1.0)),
        "bed_bunk" to FurnitureModelSpec("models/bed_bunk.glb", ModelBoundsRatio(0.5426, 0.7582, 1.0)),
        "stool" to FurnitureModelSpec("models/stool.glb", ModelBoundsRatio(0.4921, 1.0, 0.5175)),
        "table_round_small" to FurnitureModelSpec("models/table_round_small.glb", ModelBoundsRatio(1.0, 0.6223, 1.0)),
        "table_round_large" to FurnitureModelSpec("models/table_round_large.glb", ModelBoundsRatio(1.0, 0.3019, 0.5227)),
        "shelf_large" to FurnitureModelSpec("models/shelf_large.glb", ModelBoundsRatio(0.7618, 1.0, 0.1703)),
        "shelf_small" to FurnitureModelSpec("models/shelf_small.glb", ModelBoundsRatio(1.0, 0.2970, 0.2831)),
        "fireplace" to FurnitureModelSpec("models/fireplace.glb", ModelBoundsRatio(1.0, 0.7881, 0.3563)),
        "plant" to FurnitureModelSpec("models/plant.glb", ModelBoundsRatio(0.6510, 1.0, 0.6510)),
        "rug" to FurnitureModelSpec("models/rug.glb", ModelBoundsRatio(0.6890, 0.0119, 1.0)),
        "floor_lamp" to FurnitureModelSpec("models/floor_lamp.glb", ModelBoundsRatio(0.4476, 1.0, 0.4706)),
        "fridge" to FurnitureModelSpec("models/fridge.glb", ModelBoundsRatio(0.3922, 1.0, 0.3935)),
        "oven" to FurnitureModelSpec("models/oven.glb", ModelBoundsRatio(0.7354, 1.0, 0.6721)),
        "kitchen_sink" to FurnitureModelSpec("models/kitchen_sink.glb", ModelBoundsRatio(0.5253, 1.0, 0.5822)),
        "bathroom_sink" to FurnitureModelSpec("models/bathroom_sink.glb", ModelBoundsRatio(0.9604, 1.0, 0.5635)),
        "toilet" to FurnitureModelSpec("models/toilet.glb", ModelBoundsRatio(0.6296, 1.0, 0.8899)),
        "washing_machine" to FurnitureModelSpec("models/washing_machine.glb", ModelBoundsRatio(0.8787, 1.0, 0.9004)),
        "bathtub" to FurnitureModelSpec("models/bathtub.glb", ModelBoundsRatio(0.4122, 0.3232, 1.0)),
        "chair" to FurnitureModelSpec("models/chair.glb", ModelBoundsRatio(0.4309, 1.0, 0.4669)),
        "nightstand" to FurnitureModelSpec("models/nightstand.glb", ModelBoundsRatio(1.0, 0.9927, 1.0)),
        "drawer" to FurnitureModelSpec("models/drawer.glb", ModelBoundsRatio(1.0, 0.4842, 0.4004))
    )

    private val typeToModel = mapOf(
        FurnitureType.SOFA to "sofa",
        FurnitureType.DAYBED to "sofa_large",
        FurnitureType.CORNER_SOFA to "sofa_corner",
        FurnitureType.CHAIR to "chair",
        FurnitureType.SINGLE_BED to "bed_single",
        FurnitureType.KIDS_BED to "bed_single",
        FurnitureType.DOUBLE_BED to "bed_double",
        FurnitureType.BUNK_BED to "bed_bunk",
        FurnitureType.NIGHTSTAND to "nightstand",
        FurnitureType.CHEST to "drawer",
        FurnitureType.DRESSER to "drawer",
        FurnitureType.TALL_DRESSER to "drawer",
        FurnitureType.COFFEE_TABLE to "table_round_small",
        FurnitureType.SIDE_TABLE to "table_round_small",
        FurnitureType.DINING_TABLE to "table_round_large",
        FurnitureType.DINING_TABLE_LARGE to "table_round_large",
        FurnitureType.ROUND_TABLE to "table_round_large",
        FurnitureType.MEETING_TABLE to "table_round_large",
        FurnitureType.BAR_STOOL to "stool",
        FurnitureType.BOOKCASE to "shelf_large",
        FurnitureType.SHELVES to "shelf_small",
        FurnitureType.TOY_SHELF to "shelf_small",
        FurnitureType.FIREPLACE to "fireplace",
        FurnitureType.PLANT to "plant",
        FurnitureType.RUG to "rug",
        FurnitureType.FLOOR_LAMP to "floor_lamp",
        FurnitureType.REFRIGERATOR to "fridge",
        FurnitureType.FRIDGE_LARGE to "fridge",
        FurnitureType.STOVE to "oven",
        FurnitureType.SINK to "kitchen_sink",
        FurnitureType.WASHBASIN to "bathroom_sink",
        FurnitureType.TOILET to "toilet",
        FurnitureType.BATHTUB to "bathtub",
        FurnitureType.WASHING_MACHINE to "washing_machine",
        FurnitureType.SIDEBOARD to "drawer",
        FurnitureType.TV_STAND to "drawer",
        FurnitureType.PRINTER_STAND to "drawer",
        FurnitureType.SHOE_SHELF to "shelf_small"
    )

    fun forType(type: FurnitureType): FurnitureModelSpec? = typeToModel[type]?.let(models::get)
    fun assetPaths(): Set<String> = models.values.mapTo(linkedSetOf()) { it.asset }
}
