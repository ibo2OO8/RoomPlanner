package com.ibrohimapk3.roomplanner.domain.ai

import com.ibrohimapk3.roomplanner.domain.geometry.GeometryEngine
import com.ibrohimapk3.roomplanner.domain.model.Furniture
import com.ibrohimapk3.roomplanner.domain.model.FurnitureCategory
import com.ibrohimapk3.roomplanner.domain.model.FurnitureType
import com.ibrohimapk3.roomplanner.domain.placement.AutoPlacer
import kotlin.math.max
import kotlin.math.min

/**
 * Страховка от «ленивого» ответа ИИ: если к мебели пользователя ИИ почти ничего не добавил,
 * недостающее до нормального набора (обеденная зона на кухне, тумбочки у кровати, столик у дивана)
 * и до нужного числа мест ставит [AutoPlacer], соблюдая те же правила, что и [AiAdditionPolicy].
 */
object AiSetCompleter {

    fun complete(
        variant: AppliedVariant,
        userFurniture: List<Furniture>,
        roomType: FurnitureCategory,
        seats: Int? = null
    ): AppliedVariant {
        if (userFurniture.isEmpty()) return variant

        val room = variant.room
        val area = GeometryEngine.calculateArea(room)
        var budget = AiAdditionPolicy.maxAdditions(area, seats) - variant.addedCount
        if (budget <= 0) return variant

        val allowed = AiLayoutPrompt.catalogFor(roomType, AiAdditionPolicy.hasModularKitchen(userFurniture)).map { it.type }.toSet()
        val wanted = AutoPlacer.suggestedSet(roomType, area).groupingBy { it }.eachCount().toMutableMap()
        if (seats != null && FurnitureType.CHAIR in allowed) {
            wanted[FurnitureType.CHAIR] = max(wanted[FurnitureType.CHAIR] ?: 0, AiAdditionPolicy.chairsFor(seats))
            if (FurnitureType.DINING_TABLE in allowed) wanted.putIfAbsent(FurnitureType.DINING_TABLE, 1)
            // За стол на 6 и больше человек нужен большой стол
            if (seats >= 6 && FurnitureType.DINING_TABLE_LARGE in allowed && wanted.remove(FurnitureType.DINING_TABLE) != null) {
                wanted[FurnitureType.DINING_TABLE_LARGE] = 1
            }
        }

        // «Есть» считаем по группе: уже стоящий круглый стол закрывает потребность в обеденном
        fun haveOf(type: FurnitureType) = room.furniture.count { it.type in AiAdditionPolicy.familyOf(type) }
        fun userHaveOf(type: FurnitureType) = userFurniture.count { it.type in AiAdditionPolicy.familyOf(type) }
        val toAdd = mutableListOf<FurnitureType>()
        // Сначала главное: стол, потом стулья и остальное
        val order = wanted.keys.sortedBy {
            if (it == FurnitureType.DINING_TABLE || it == FurnitureType.DINING_TABLE_LARGE) 0 else 1
        }
        for (type in order) {
            if (type !in allowed) continue
            val alreadyAdded = max(0, haveOf(type) - userHaveOf(type))
            val canAdd = AiAdditionPolicy.remainingFor(type, userFurniture, seats) - alreadyAdded
            val missing = (wanted.getValue(type) - haveOf(type))
            val take = min(min(missing, canAdd), budget)
            repeat(take.coerceAtLeast(0)) { toAdd += type }
            budget -= take.coerceAtLeast(0)
            if (budget <= 0) break
        }
        if (toAdd.isEmpty()) return variant

        val result = AutoPlacer.place(room, toAdd)
        if (result.placed.isEmpty()) return variant
        return variant.copy(room = result.room, addedCount = variant.addedCount + result.placed.size)
    }

    /** Сколько мест (стульев) в варианте. */
    fun seatsIn(variant: AppliedVariant): Int = variant.room.furniture.count { it.type == FurnitureType.CHAIR }
}
