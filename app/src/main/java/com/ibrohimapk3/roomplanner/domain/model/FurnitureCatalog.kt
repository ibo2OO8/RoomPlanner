package com.ibrohimapk3.roomplanner.domain.model

data class FurnitureCatalogItem(
    val type: FurnitureType,
    val defaultName: String,
    val defaultWidth: Double,
    val defaultDepth: Double,
    val defaultHeight: Double,
    val defaultElevation: Double = 0.0,
    val defaultColorHex: Long
)

object FurnitureCatalog {
    val items: List<FurnitureCatalogItem> = listOf(
        // Гостиная
        FurnitureCatalogItem(FurnitureType.SOFA, "Диван", 2.0, 0.9, 0.85, 0.0, 0xFF5C6BC0),
        FurnitureCatalogItem(FurnitureType.ARMCHAIR, "Кресло", 0.85, 0.85, 0.85, 0.0, 0xFF7986CB),
        FurnitureCatalogItem(FurnitureType.COFFEE_TABLE, "Журнальный столик", 1.1, 0.6, 0.45, 0.0, 0xFFA1887F),
        FurnitureCatalogItem(FurnitureType.TV, "Телевизор", 1.2, 0.12, 0.7, 0.6, 0xFF37474F),
        FurnitureCatalogItem(FurnitureType.TV_STAND, "ТВ-тумба", 1.6, 0.45, 0.5, 0.0, 0xFF8D6E63),
        FurnitureCatalogItem(FurnitureType.BOOKCASE, "Книжный шкаф", 1.0, 0.38, 2.0, 0.0, 0xFF795548),
        FurnitureCatalogItem(FurnitureType.SHELVES, "Полки", 1.2, 0.3, 0.35, 1.4, 0xFFBCAAA4),

        // Спальня
        FurnitureCatalogItem(FurnitureType.SINGLE_BED, "Односпальная кровать", 0.9, 2.0, 0.55, 0.0, 0xFF4DB6AC),
        FurnitureCatalogItem(FurnitureType.DOUBLE_BED, "Двуспальная кровать", 1.6, 2.0, 0.55, 0.0, 0xFF26A69A),
        FurnitureCatalogItem(FurnitureType.WARDROBE, "Шкаф", 1.8, 0.6, 2.2, 0.0, 0xFF8D6E63),
        FurnitureCatalogItem(FurnitureType.NIGHTSTAND, "Тумбочка", 0.45, 0.45, 0.55, 0.0, 0xFFA1887F),
        FurnitureCatalogItem(FurnitureType.DRESSER, "Комод", 1.2, 0.5, 0.9, 0.0, 0xFF795548),
        FurnitureCatalogItem(FurnitureType.DESK, "Рабочий стол", 1.4, 0.7, 0.75, 0.0, 0xFF90A4AE),

        // Кухня
        FurnitureCatalogItem(FurnitureType.KITCHEN_SET, "Кухонный гарнитур", 2.4, 0.6, 0.85, 0.0, 0xFF78909C),
        FurnitureCatalogItem(FurnitureType.REFRIGERATOR, "Холодильник", 0.65, 0.65, 1.9, 0.0, 0xFFB0BEC5),
        FurnitureCatalogItem(FurnitureType.STOVE, "Плита", 0.6, 0.6, 0.9, 0.0, 0xFF455A64),
        FurnitureCatalogItem(FurnitureType.OVEN, "Духовой шкаф", 0.6, 0.6, 0.85, 0.0, 0xFF546E7A),
        FurnitureCatalogItem(FurnitureType.SINK, "Мойка", 0.6, 0.6, 0.9, 0.0, 0xFF90A4AE),
        FurnitureCatalogItem(FurnitureType.DISHWASHER, "Посудомоечная машина", 0.6, 0.6, 0.85, 0.0, 0xFF78909C),
        FurnitureCatalogItem(FurnitureType.MICROWAVE, "Микроволновка", 0.5, 0.4, 0.3, 1.0, 0xFF607D8B),
        FurnitureCatalogItem(FurnitureType.RANGE_HOOD, "Вытяжка", 0.6, 0.35, 0.45, 1.65, 0xFF90A4AE),
        FurnitureCatalogItem(FurnitureType.KITCHEN_ISLAND, "Кухонный остров", 1.5, 0.8, 0.9, 0.0, 0xFF8D6E63),
        FurnitureCatalogItem(FurnitureType.PANTRY, "Кладовая колонна", 0.7, 0.6, 2.1, 0.0, 0xFF795548),
        FurnitureCatalogItem(FurnitureType.DINING_TABLE, "Обеденный стол", 1.4, 0.85, 0.75, 0.0, 0xFFA1887F),
        FurnitureCatalogItem(FurnitureType.CHAIR, "Стул", 0.45, 0.45, 0.85, 0.0, 0xFFBCAAA4),
        FurnitureCatalogItem(FurnitureType.BAR_STOOL, "Барный табурет", 0.42, 0.42, 0.75, 0.0, 0xFFBCAAA4),
        FurnitureCatalogItem(FurnitureType.BAR_COUNTER, "Барная стойка", 1.6, 0.5, 1.05, 0.0, 0xFF6D4C41),

        // Другое
        FurnitureCatalogItem(FurnitureType.RUG, "Ковёр", 2.0, 1.4, 0.02, 0.0, 0xFFD7CCC8),
        FurnitureCatalogItem(FurnitureType.PLANT, "Растение", 0.45, 0.45, 1.2, 0.0, 0xFF66BB6A),
        FurnitureCatalogItem(FurnitureType.DECOR, "Декор", 0.5, 0.5, 0.6, 0.0, 0xFFFFB74D),
        FurnitureCatalogItem(FurnitureType.CUSTOM_ITEM, "Предмет", 1.0, 0.6, 0.8, 0.0, 0xFF9E9E9E)
    )

    fun byCategory(category: FurnitureCategory): List<FurnitureCatalogItem> =
        items.filter { it.type.category == category }

    fun find(type: FurnitureType): FurnitureCatalogItem =
        items.first { it.type == type }
}
