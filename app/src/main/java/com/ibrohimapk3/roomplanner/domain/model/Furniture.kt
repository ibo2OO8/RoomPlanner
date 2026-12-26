package com.ibrohimapk3.roomplanner.domain.model

enum class FurnitureCategory(val displayName: String) {
    LIVING_ROOM("Гостиная"),
    BEDROOM("Спальня"),
    KITCHEN("Кухня"),
    DINING_ROOM("Столовая"),
    KIDS_ROOM("Детская"),
    OFFICE("Кабинет"),
    BATHROOM("Ванная"),
    HALLWAY("Прихожая"),
    DRESSING_ROOM("Гардеробная"),
    BALCONY("Балкон"),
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
    CORNER_SOFA("Угловой диван", FurnitureCategory.LIVING_ROOM),
    FIREPLACE("Камин", FurnitureCategory.LIVING_ROOM),
    SIDE_TABLE("Приставной столик", FurnitureCategory.LIVING_ROOM),
    DISPLAY_CABINET("Витрина", FurnitureCategory.LIVING_ROOM),
    RECLINER("Кресло-реклайнер", FurnitureCategory.LIVING_ROOM),
    PIANO("Пианино", FurnitureCategory.LIVING_ROOM),
    AQUARIUM("Аквариум", FurnitureCategory.LIVING_ROOM),
    DAYBED("Софа-кушетка", FurnitureCategory.LIVING_ROOM),

    // Спальня
    SINGLE_BED("Односпальная кровать", FurnitureCategory.BEDROOM),
    DOUBLE_BED("Двуспальная кровать", FurnitureCategory.BEDROOM),
    WARDROBE("Шкаф", FurnitureCategory.BEDROOM),
    NIGHTSTAND("Тумбочка", FurnitureCategory.BEDROOM),
    DRESSER("Комод", FurnitureCategory.BEDROOM),
    DESK("Рабочий стол", FurnitureCategory.BEDROOM),
    SLIDING_WARDROBE("Шкаф-купе", FurnitureCategory.BEDROOM),
    DRESSING_TABLE("Туалетный столик", FurnitureCategory.BEDROOM),
    CHEST("Сундук", FurnitureCategory.BEDROOM),
    TALL_DRESSER("Высокий комод", FurnitureCategory.BEDROOM),

    // Кухня
    KITCHEN_SET("Кухонный гарнитур", FurnitureCategory.KITCHEN),
    REFRIGERATOR("Холодильник", FurnitureCategory.KITCHEN),
    DINING_TABLE("Обеденный стол", FurnitureCategory.KITCHEN),
    CHAIR("Стул", FurnitureCategory.KITCHEN),
    BAR_COUNTER("Барная стойка", FurnitureCategory.KITCHEN),
    DINING_TABLE_LARGE("Большой обеденный стол", FurnitureCategory.KITCHEN),
    ROUND_TABLE("Круглый стол", FurnitureCategory.KITCHEN),
    BAR_STOOL("Барный стул", FurnitureCategory.KITCHEN),
    STOVE("Плита", FurnitureCategory.KITCHEN),
    SINK("Мойка", FurnitureCategory.KITCHEN),
    DISHWASHER("Посудомоечная машина", FurnitureCategory.KITCHEN),
    HOOD("Вытяжка", FurnitureCategory.KITCHEN),
    BASE_CABINET("Нижний шкаф", FurnitureCategory.KITCHEN),
    CORNER_CABINET("Угловой шкаф", FurnitureCategory.KITCHEN),
    WALL_CABINET("Навесной шкаф", FurnitureCategory.KITCHEN),
    PANTRY("Пенал", FurnitureCategory.KITCHEN),
    KITCHEN_ISLAND("Кухонный остров", FurnitureCategory.KITCHEN),
    KITCHEN_NOOK("Кухонный уголок", FurnitureCategory.KITCHEN),
    FRIDGE_LARGE("Двухдверный холодильник", FurnitureCategory.KITCHEN),
    OVEN_TOWER("Колонна с духовкой", FurnitureCategory.KITCHEN),
    TROLLEY("Кухонная тележка", FurnitureCategory.KITCHEN),

    // Столовая
    SIDEBOARD("Буфет", FurnitureCategory.DINING_ROOM),
    CHINA_CABINET("Сервант", FurnitureCategory.DINING_ROOM),
    DINING_BENCH("Скамья к столу", FurnitureCategory.DINING_ROOM),
    WINE_RACK("Винный шкаф", FurnitureCategory.DINING_ROOM),
    TEA_TROLLEY("Сервировочный столик", FurnitureCategory.DINING_ROOM),
    HIGH_CHAIR("Детский стульчик", FurnitureCategory.DINING_ROOM),

    // Детская
    CRIB("Детская кроватка", FurnitureCategory.KIDS_ROOM),
    KIDS_BED("Детская кровать", FurnitureCategory.KIDS_ROOM),
    BUNK_BED("Двухъярусная кровать", FurnitureCategory.KIDS_ROOM),
    KIDS_DESK("Детский стол", FurnitureCategory.KIDS_ROOM),
    TOY_BOX("Ящик для игрушек", FurnitureCategory.KIDS_ROOM),
    TOY_SHELF("Стеллаж для игрушек", FurnitureCategory.KIDS_ROOM),
    PLAY_TENT("Игровая палатка", FurnitureCategory.KIDS_ROOM),
    CHANGING_TABLE("Пеленальный комод", FurnitureCategory.KIDS_ROOM),
    KIDS_WARDROBE("Детский шкаф", FurnitureCategory.KIDS_ROOM),

    // Кабинет
    OFFICE_DESK("Офисный стол", FurnitureCategory.OFFICE),
    CORNER_DESK("Угловой стол", FurnitureCategory.OFFICE),
    STANDING_DESK("Стол для работы стоя", FurnitureCategory.OFFICE),
    OFFICE_CHAIR("Офисное кресло", FurnitureCategory.OFFICE),
    FILING_CABINET("Картотечный шкаф", FurnitureCategory.OFFICE),
    PRINTER_STAND("Тумба для принтера", FurnitureCategory.OFFICE),
    MEETING_TABLE("Стол для переговоров", FurnitureCategory.OFFICE),
    WHITEBOARD("Маркерная доска", FurnitureCategory.OFFICE),

    // Ванная
    BATHTUB("Ванна", FurnitureCategory.BATHROOM),
    SHOWER("Душевая кабина", FurnitureCategory.BATHROOM),
    TOILET("Унитаз", FurnitureCategory.BATHROOM),
    WASHBASIN("Раковина с тумбой", FurnitureCategory.BATHROOM),
    WASHING_MACHINE("Стиральная машина", FurnitureCategory.BATHROOM),
    BATH_CABINET("Шкаф для ванной", FurnitureCategory.BATHROOM),
    BIDET("Биде", FurnitureCategory.BATHROOM),
    DOUBLE_SINK("Двойная раковина", FurnitureCategory.BATHROOM),
    CORNER_BATH("Угловая ванна", FurnitureCategory.BATHROOM),
    TOWEL_WARMER("Полотенцесушитель", FurnitureCategory.BATHROOM),
    LAUNDRY_BASKET("Корзина для белья", FurnitureCategory.BATHROOM),

    // Прихожая
    SHOE_RACK("Обувница", FurnitureCategory.HALLWAY),
    COAT_RACK("Вешалка", FurnitureCategory.HALLWAY),
    COAT_STAND("Напольная вешалка", FurnitureCategory.HALLWAY),
    SHOE_BENCH("Банкетка для обуви", FurnitureCategory.HALLWAY),
    UMBRELLA_STAND("Подставка для зонтов", FurnitureCategory.HALLWAY),
    BENCH("Банкетка", FurnitureCategory.HALLWAY),
    MIRROR("Зеркало", FurnitureCategory.HALLWAY),
    CONSOLE("Консоль", FurnitureCategory.HALLWAY),
    HALL_WARDROBE("Шкаф для прихожей", FurnitureCategory.HALLWAY),

    // Гардеробная
    CLOTHES_RAIL("Штанга для одежды", FurnitureCategory.DRESSING_ROOM),
    WARDROBE_SHELVES("Стеллаж для одежды", FurnitureCategory.DRESSING_ROOM),
    SHOE_SHELF("Полки для обуви", FurnitureCategory.DRESSING_ROOM),
    DRAWER_ISLAND("Островок с ящиками", FurnitureCategory.DRESSING_ROOM),
    IRONING_BOARD("Гладильная доска", FurnitureCategory.DRESSING_ROOM),

    // Балкон
    LOUNGER("Шезлонг", FurnitureCategory.BALCONY),
    FOLDING_TABLE("Складной столик", FurnitureCategory.BALCONY),
    FOLDING_CHAIR("Складной стул", FurnitureCategory.BALCONY),
    FLOWER_STAND("Подставка для цветов", FurnitureCategory.BALCONY),
    STORAGE_BOX("Ящик для хранения", FurnitureCategory.BALCONY),
    CLOTHES_DRYER("Сушилка для белья", FurnitureCategory.BALCONY),
    HAMMOCK_CHAIR("Подвесное кресло", FurnitureCategory.BALCONY),

    // Другое
    RUG("Ковёр", FurnitureCategory.OTHER),
    PLANT("Растение", FurnitureCategory.OTHER),
    POUF("Пуф", FurnitureCategory.OTHER),
    FLOOR_LAMP("Торшер", FurnitureCategory.OTHER),
    DECOR("Декор", FurnitureCategory.OTHER),
    CUSTOM_ITEM("Другой предмет", FurnitureCategory.OTHER)
}

/** Предметы с круглым основанием: на плане рисуются кругом. */
val FurnitureType.isRound: Boolean
    get() = this == FurnitureType.PLANT || this == FurnitureType.ROUND_TABLE ||
        this == FurnitureType.POUF || this == FurnitureType.FLOOR_LAMP || this == FurnitureType.BAR_STOOL ||
        this == FurnitureType.COAT_STAND || this == FurnitureType.UMBRELLA_STAND ||
        this == FurnitureType.LAUNDRY_BASKET || this == FurnitureType.HAMMOCK_CHAIR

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
) {
    /** Высота верхней грани над полом. */
    val topZ: Double get() = elevation + itemHeight

    /**
     * Занимают ли предметы одну и ту же высоту. Навесной шкаф над нижним, телевизор на тумбе или вытяжка над плитой
     * стоят «друг над другом», а не пересекаются.
     */
    fun overlapsVertically(other: Furniture): Boolean =
        elevation < other.topZ - VERTICAL_EPS && other.elevation < topZ - VERTICAL_EPS

    private companion object {
        const val VERTICAL_EPS = 0.02
    }
}
