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
        FurnitureCatalogItem(FurnitureType.CORNER_SOFA, "Угловой диван", 2.6, 1.6, 0.85, 0.0, 0xFF5C6BC0),
        FurnitureCatalogItem(FurnitureType.FIREPLACE, "Камин", 1.2, 0.4, 1.1, 0.0, 0xFF90A4AE),
        FurnitureCatalogItem(FurnitureType.SIDE_TABLE, "Приставной столик", 0.5, 0.5, 0.55, 0.0, 0xFFA1887F),
        FurnitureCatalogItem(FurnitureType.DISPLAY_CABINET, "Витрина", 1.0, 0.4, 1.9, 0.0, 0xFF8D6E63),

        // Спальня
        FurnitureCatalogItem(FurnitureType.SINGLE_BED, "Односпальная кровать", 0.9, 2.0, 0.55, 0.0, 0xFF4DB6AC),
        FurnitureCatalogItem(FurnitureType.DOUBLE_BED, "Двуспальная кровать", 1.6, 2.0, 0.55, 0.0, 0xFF26A69A),
        FurnitureCatalogItem(FurnitureType.WARDROBE, "Шкаф", 1.8, 0.6, 2.2, 0.0, 0xFF8D6E63),
        FurnitureCatalogItem(FurnitureType.NIGHTSTAND, "Тумбочка", 0.45, 0.45, 0.55, 0.0, 0xFFA1887F),
        FurnitureCatalogItem(FurnitureType.DRESSER, "Комод", 1.2, 0.5, 0.9, 0.0, 0xFF795548),
        FurnitureCatalogItem(FurnitureType.DESK, "Рабочий стол", 1.4, 0.7, 0.75, 0.0, 0xFF90A4AE),
        FurnitureCatalogItem(FurnitureType.SLIDING_WARDROBE, "Шкаф-купе", 2.0, 0.65, 2.4, 0.0, 0xFF9E9E9E),
        FurnitureCatalogItem(FurnitureType.DRESSING_TABLE, "Туалетный столик", 1.0, 0.45, 0.75, 0.0, 0xFFBCAAA4),
        FurnitureCatalogItem(FurnitureType.CRIB, "Детская кроватка", 0.7, 1.3, 0.95, 0.0, 0xFF80CBC4),
        FurnitureCatalogItem(FurnitureType.OFFICE_CHAIR, "Офисное кресло", 0.6, 0.6, 1.0, 0.0, 0xFF455A64),

        // Кухня
        FurnitureCatalogItem(FurnitureType.KITCHEN_SET, "Кухонный гарнитур", 2.4, 0.6, 0.85, 0.0, 0xFF78909C),
        FurnitureCatalogItem(FurnitureType.REFRIGERATOR, "Холодильник", 0.65, 0.65, 1.9, 0.0, 0xFFB0BEC5),
        FurnitureCatalogItem(FurnitureType.DINING_TABLE, "Обеденный стол", 1.4, 0.85, 0.75, 0.0, 0xFFA1887F),
        FurnitureCatalogItem(FurnitureType.CHAIR, "Стул", 0.45, 0.45, 0.85, 0.0, 0xFFBCAAA4),
        FurnitureCatalogItem(FurnitureType.BAR_COUNTER, "Барная стойка", 1.6, 0.5, 1.05, 0.0, 0xFF6D4C41),
        FurnitureCatalogItem(FurnitureType.DINING_TABLE_LARGE, "Большой обеденный стол", 1.8, 0.9, 0.75, 0.0, 0xFFA1887F),
        FurnitureCatalogItem(FurnitureType.ROUND_TABLE, "Круглый стол", 1.0, 1.0, 0.75, 0.0, 0xFFA1887F),
        FurnitureCatalogItem(FurnitureType.BAR_STOOL, "Барный стул", 0.4, 0.4, 1.0, 0.0, 0xFF8D6E63),
        FurnitureCatalogItem(FurnitureType.STOVE, "Плита", 0.6, 0.6, 0.85, 0.0, 0xFF607D8B),
        FurnitureCatalogItem(FurnitureType.SINK, "Мойка", 0.8, 0.6, 0.85, 0.0, 0xFF90A4AE),
        FurnitureCatalogItem(FurnitureType.DISHWASHER, "Посудомоечная машина", 0.6, 0.6, 0.85, 0.0, 0xFFB0BEC5),
        FurnitureCatalogItem(FurnitureType.HOOD, "Вытяжка", 0.6, 0.5, 0.4, 1.5, 0xFF78909C),
        FurnitureCatalogItem(FurnitureType.BASE_CABINET, "Нижний шкаф", 0.6, 0.6, 0.85, 0.0, 0xFF78909C),
        FurnitureCatalogItem(FurnitureType.CORNER_CABINET, "Угловой шкаф", 0.9, 0.9, 0.85, 0.0, 0xFF78909C),
        FurnitureCatalogItem(FurnitureType.WALL_CABINET, "Навесной шкаф", 0.8, 0.35, 0.7, 1.4, 0xFF78909C),
        FurnitureCatalogItem(FurnitureType.PANTRY, "Пенал", 0.6, 0.6, 2.1, 0.0, 0xFF78909C),
        FurnitureCatalogItem(FurnitureType.KITCHEN_ISLAND, "Кухонный остров", 1.8, 0.9, 0.9, 0.0, 0xFF6D4C41),

        // Ванная
        FurnitureCatalogItem(FurnitureType.BATHTUB, "Ванна", 1.7, 0.75, 0.6, 0.0, 0xFFECEFF1),
        FurnitureCatalogItem(FurnitureType.SHOWER, "Душевая кабина", 0.9, 0.9, 2.0, 0.0, 0xFF80DEEA),
        FurnitureCatalogItem(FurnitureType.TOILET, "Унитаз", 0.4, 0.7, 0.8, 0.0, 0xFFECEFF1),
        FurnitureCatalogItem(FurnitureType.WASHBASIN, "Раковина с тумбой", 0.6, 0.5, 0.85, 0.0, 0xFFB0BEC5),
        FurnitureCatalogItem(FurnitureType.WASHING_MACHINE, "Стиральная машина", 0.6, 0.6, 0.85, 0.0, 0xFFCFD8DC),
        FurnitureCatalogItem(FurnitureType.BATH_CABINET, "Шкаф для ванной", 0.5, 0.3, 1.7, 0.0, 0xFFA1887F),

        // Прихожая
        FurnitureCatalogItem(FurnitureType.SHOE_RACK, "Обувница", 0.8, 0.35, 0.5, 0.0, 0xFF8D6E63),
        FurnitureCatalogItem(FurnitureType.COAT_RACK, "Вешалка", 0.8, 0.3, 1.8, 0.0, 0xFF6D4C41),
        FurnitureCatalogItem(FurnitureType.BENCH, "Банкетка", 0.9, 0.4, 0.45, 0.0, 0xFFA1887F),
        FurnitureCatalogItem(FurnitureType.MIRROR, "Зеркало", 0.6, 0.08, 1.7, 0.0, 0xFF81D4FA),
        FurnitureCatalogItem(FurnitureType.CONSOLE, "Консоль", 1.0, 0.35, 0.8, 0.0, 0xFF8D6E63),
        FurnitureCatalogItem(FurnitureType.HALL_WARDROBE, "Шкаф для прихожей", 1.2, 0.45, 2.2, 0.0, 0xFF8D6E63),

        // Другое
        FurnitureCatalogItem(FurnitureType.RUG, "Ковёр", 2.0, 1.4, 0.02, 0.0, 0xFFD7CCC8),
        FurnitureCatalogItem(FurnitureType.PLANT, "Растение", 0.45, 0.45, 1.2, 0.0, 0xFF66BB6A),
        FurnitureCatalogItem(FurnitureType.POUF, "Пуф", 0.45, 0.45, 0.4, 0.0, 0xFFBA68C8),
        FurnitureCatalogItem(FurnitureType.FLOOR_LAMP, "Торшер", 0.35, 0.35, 1.6, 0.0, 0xFFFFD54F),
        FurnitureCatalogItem(FurnitureType.DECOR, "Декор", 0.5, 0.5, 0.6, 0.0, 0xFFFFB74D),
        FurnitureCatalogItem(FurnitureType.CUSTOM_ITEM, "Предмет", 1.0, 0.6, 0.8, 0.0, 0xFF9E9E9E)
    )

    fun byCategory(category: FurnitureCategory): List<FurnitureCatalogItem> =
        items.filter { it.type.category == category }

    fun find(type: FurnitureType): FurnitureCatalogItem =
        items.first { it.type == type }
}
