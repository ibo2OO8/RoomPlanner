package com.ibrohimapk3.roomplanner.domain.ai

import com.ibrohimapk3.roomplanner.domain.model.Furniture
import com.ibrohimapk3.roomplanner.domain.model.FurnitureCatalogItem
import com.ibrohimapk3.roomplanner.domain.model.FurnitureCategory
import com.ibrohimapk3.roomplanner.domain.model.FurnitureType
import com.ibrohimapk3.roomplanner.domain.model.Room
import kotlin.math.max

/**
 * Правила, по которым ИИ может ДОПОЛНЯТЬ мебель пользователя (одни и те же и в запросе к ИИ, и при проверке ответа).
 * - Мебель пользователя обязательна и никогда не заменяется.
 * - Новый предмет можно добавить, только если такого типа у пользователя ещё нет: второй диван не появится.
 *   «Такой же» значит и близкий по назначению: к обычному дивану не добавят угловой, к столу ещё один стол.
 * - Исключение: стулья, тумбочки и кухонные шкафы идут комплектом (до 4, 2 и 3 штук).
 * - Если пользователь написал, на сколько человек нужна комната ([seats]), стульев можно столько же (до 10),
 *   а лимит добавок растёт на это число: пожелание важнее обычных ограничений.
 * - Иначе количество добавок ограничено площадью комнаты.
 * - Кухня целым гарнитуром и кухня из отдельных модулей (плита, мойка, шкафы) не смешиваются.
 */
object AiAdditionPolicy {

    private const val DEFAULT_CHAIRS = 4
    private const val MAX_CHAIRS = 10
    private const val MAX_ADDITIONS = 14

    /** Отдельные кухонные модули. Если у пользователя есть готовый гарнитур, ИИ их не добавляет, и наоборот. */
    val modularKitchen: Set<FurnitureType> = setOf(
        FurnitureType.STOVE, FurnitureType.SINK, FurnitureType.DISHWASHER, FurnitureType.HOOD,
        FurnitureType.WALL_CABINET, FurnitureType.BASE_CABINET, FurnitureType.CORNER_CABINET
    )

    /** Группы предметов одного назначения: в комнате достаточно одного из группы. */
    private val families: List<List<FurnitureType>> = listOf(
        listOf(FurnitureType.SOFA, FurnitureType.CORNER_SOFA),
        listOf(FurnitureType.WARDROBE, FurnitureType.SLIDING_WARDROBE),
        listOf(FurnitureType.DINING_TABLE, FurnitureType.DINING_TABLE_LARGE, FurnitureType.ROUND_TABLE),
        listOf(FurnitureType.SINGLE_BED, FurnitureType.DOUBLE_BED)
    )

    /** Все типы той же группы (или только сам тип, если группы нет). */
    fun familyOf(type: FurnitureType): Set<FurnitureType> =
        families.firstOrNull { type in it }?.toSet() ?: setOf(type)

    /** Один и тот же ключ для всех типов группы. */
    fun familyKey(type: FurnitureType): FurnitureType =
        families.firstOrNull { type in it }?.first() ?: type

    private fun setLimit(type: FurnitureType, seats: Int?): Int? = when (type) {
        FurnitureType.CHAIR -> max(DEFAULT_CHAIRS, (seats ?: 0).coerceAtMost(MAX_CHAIRS))
        FurnitureType.NIGHTSTAND -> 2
        FurnitureType.BASE_CABINET, FurnitureType.WALL_CABINET -> 3
        else -> null
    }

    /** Сколько стульев всего должно быть для [seats] человек (но не меньше 1). */
    fun chairsFor(seats: Int): Int = seats.coerceIn(1, MAX_CHAIRS)

    fun maxAdditions(areaSqMeters: Double, seats: Int? = null): Int {
        val base = (areaSqMeters / 4.0).toInt().coerceIn(1, 6)
        return if (seats == null) base else (base + chairsFor(seats)).coerceAtMost(MAX_ADDITIONS)
    }

    /** Есть ли среди мебели пользователя отдельные кухонные модули. */
    fun hasModularKitchen(furniture: List<Furniture>): Boolean = furniture.any { it.type in modularKitchen }

    /** Сколько ещё предметов этого типа можно добавить к мебели пользователя. */
    fun remainingFor(type: FurnitureType, userFurniture: List<Furniture>, seats: Int? = null): Int {
        if (type == FurnitureType.KITCHEN_SET && hasModularKitchen(userFurniture)) return 0
        if (type in modularKitchen && userFurniture.any { it.type == FurnitureType.KITCHEN_SET }) return 0

        val family = familyOf(type)
        val have = userFurniture.count { it.type in family }
        val limit = setLimit(type, seats)
        return when {
            limit != null -> (limit - userFurniture.count { it.type == type }).coerceAtLeast(0)
            have > 0 -> 0
            else -> 1
        }
    }

    /** Каталог для добавок: подходящий тип комнаты и только то, что не повторяет мебель пользователя. */
    fun candidates(room: Room, roomType: FurnitureCategory, seats: Int? = null): List<FurnitureCatalogItem> =
        AiLayoutPrompt.catalogFor(roomType, includeModular = hasModularKitchen(room.furniture))
            .filter { remainingFor(it.type, room.furniture, seats) > 0 }
}
