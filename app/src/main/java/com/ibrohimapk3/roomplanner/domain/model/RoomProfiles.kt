package com.ibrohimapk3.roomplanner.domain.model

import com.ibrohimapk3.roomplanner.domain.model.FurnitureType.*

/**
 * Какая мебель подходит комнате каждого типа. У предмета только одна категория (например, кровать в «Спальне»),
 * но в детской, кабинете или столовой нужны и предметы из других разделов. Отсюда берут и вкладки панели мебели, и каталог для ИИ.
 */
object RoomProfiles {

    private val extra: Map<FurnitureCategory, Set<FurnitureType>> = mapOf(
        FurnitureCategory.KIDS_ROOM to setOf(SINGLE_BED, WARDROBE, NIGHTSTAND, DESK, OFFICE_CHAIR, DRESSER, BOOKCASE, SHELVES, ARMCHAIR, CHAIR),
        FurnitureCategory.OFFICE to setOf(DESK, BOOKCASE, SHELVES, SOFA, ARMCHAIR, COFFEE_TABLE, CHAIR, CONSOLE, SIDE_TABLE),
        FurnitureCategory.DINING_ROOM to setOf(
            DINING_TABLE, DINING_TABLE_LARGE, ROUND_TABLE, CHAIR, BAR_STOOL, DISPLAY_CABINET, CONSOLE, DRESSER, BAR_COUNTER
        ),
        FurnitureCategory.DRESSING_ROOM to setOf(WARDROBE, SLIDING_WARDROBE, DRESSER, TALL_DRESSER, MIRROR, BENCH, DRESSING_TABLE, SHOE_RACK),
        FurnitureCategory.BALCONY to setOf(CHAIR, SIDE_TABLE, COFFEE_TABLE, BENCH, ARMCHAIR),
        FurnitureCategory.HALLWAY to setOf(WARDROBE),
        FurnitureCategory.BEDROOM to setOf(MIRROR, BENCH, ARMCHAIR, OFFICE_CHAIR, DESK, SHELVES),
        FurnitureCategory.LIVING_ROOM to setOf(CONSOLE, SIDE_TABLE, BAR_STOOL, TEA_TROLLEY),
        FurnitureCategory.KITCHEN to setOf(DINING_BENCH, HIGH_CHAIR, TEA_TROLLEY)
    )

    /** Подходит ли предмет комнате такого типа (свой, общий из «Другого» или из списка дополнительных). */
    fun allows(room: FurnitureCategory, type: FurnitureType): Boolean =
        type.category == room || type.category == FurnitureCategory.OTHER || type in (extra[room] ?: emptySet())
}
