package com.ibrohimapk3.roomplanner.domain.model

enum class FurnitureCategory(val displayName: String) {
    LIVING_ROOM("Гостиная"),
    BEDROOM("Спальня"),
    KITCHEN("Кухня"),
    OTHER("Другое")
}

enum class FurnitureType(
    val displayName: String,
    val category: FurnitureCategory
) {
    // Гостиная
    SOFA("Диван", FurnitureCategory.LIVING_ROOM),
    ARMCHAIR("Кресло", FurnitureCategory.LIVING_ROOM),
    COFFEE_TABLE("Журнальный столик", FurnitureCategory.LIVING_ROOM),
    TV("Телевизор", FurnitureCategory.LIVING_ROOM),
    TV_STAND("ТВ-тумба", FurnitureCategory.LIVING_ROOM),
    BOOKCASE("Книжный шкаф", FurnitureCategory.LIVING_ROOM),
    SHELVES("Полки", FurnitureCategory.LIVING_ROOM),

    // Спальня
    SINGLE_BED("Односпальная кровать", FurnitureCategory.BEDROOM),
    DOUBLE_BED("Двуспальная кровать", FurnitureCategory.BEDROOM),
    WARDROBE("Шкаф", FurnitureCategory.BEDROOM),
    NIGHTSTAND("Тумбочка", FurnitureCategory.BEDROOM),
    DRESSER("Комод", FurnitureCategory.BEDROOM),
    DESK("Рабочий стол", FurnitureCategory.BEDROOM),

    // Кухня
    KITCHEN_SET("Кухонный гарнитур", FurnitureCategory.KITCHEN),
    REFRIGERATOR("Холодильник", FurnitureCategory.KITCHEN),
    STOVE("Плита", FurnitureCategory.KITCHEN),
    OVEN("Духовой шкаф", FurnitureCategory.KITCHEN),
    SINK("Мойка", FurnitureCategory.KITCHEN),
    DISHWASHER("Посудомоечная машина", FurnitureCategory.KITCHEN),
    MICROWAVE("Микроволновка", FurnitureCategory.KITCHEN),
    RANGE_HOOD("Вытяжка", FurnitureCategory.KITCHEN),
    KITCHEN_ISLAND("Кухонный остров", FurnitureCategory.KITCHEN),
    PANTRY("Кладовая колонна", FurnitureCategory.KITCHEN),
    DINING_TABLE("Обеденный стол", FurnitureCategory.KITCHEN),
    CHAIR("Стул", FurnitureCategory.KITCHEN),
    BAR_STOOL("Барный табурет", FurnitureCategory.KITCHEN),
    BAR_COUNTER("Барная стойка", FurnitureCategory.KITCHEN),

    // Другое
    RUG("Ковёр", FurnitureCategory.OTHER),
    PLANT("Растение", FurnitureCategory.OTHER),
    DECOR("Декор", FurnitureCategory.OTHER),
    CUSTOM_ITEM("Другой предмет", FurnitureCategory.OTHER)
}

/**
 * Предмет мебели в мировых координатах (метры).
 * [x], [y] задают центр объекта, [rotation] — угол поворота в градусах по часовой стрелке.
 * [elevation] и [itemHeight] заложены для будущего 3D-представления.
 */
data class Furniture(
    val id: String,
    val type: FurnitureType,
    val name: String,
    val x: Double,
    val y: Double,
    val width: Double,
    val depth: Double,
    val rotation: Double = 0.0,
    val colorHex: Long = 0xFF8D6E63,
    val elevation: Double = 0.0,
    val itemHeight: Double = 0.8
)
