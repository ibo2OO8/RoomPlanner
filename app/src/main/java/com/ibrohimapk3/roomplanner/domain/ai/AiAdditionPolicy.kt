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
 * - Исключение: стулья и тумбочки идут комплектом, их можно докомплектовать до 4 и до 2.
 * - Если пользователь написал, на сколько человек нужна комната ([seats]), стульев можно столько же (до 10),
 *   а лимит добавок растёт на это число: пожелание важнее обычных ограничений.
 * - Иначе количество добавок ограничено площадью комнаты.
 */
object AiAdditionPolicy {

    private const val DEFAULT_CHAIRS = 4
    private const val MAX_CHAIRS = 10
    private const val MAX_ADDITIONS = 14

    private fun setLimit(type: FurnitureType, seats: Int?): Int? = when (type) {
        FurnitureType.CHAIR -> max(DEFAULT_CHAIRS, (seats ?: 0).coerceAtMost(MAX_CHAIRS))
        FurnitureType.NIGHTSTAND -> 2
        else -> null
    }

    /** Сколько стульев всего должно быть для [seats] человек (но не меньше 1). */
    fun chairsFor(seats: Int): Int = seats.coerceIn(1, MAX_CHAIRS)

    fun maxAdditions(areaSqMeters: Double, seats: Int? = null): Int {
        val base = (areaSqMeters / 4.0).toInt().coerceIn(1, 6)
        return if (seats == null) base else (base + chairsFor(seats)).coerceAtMost(MAX_ADDITIONS)
    }

    /** Сколько ещё предметов этого типа можно добавить к мебели пользователя. */
    fun remainingFor(type: FurnitureType, userFurniture: List<Furniture>, seats: Int? = null): Int {
        val have = userFurniture.count { it.type == type }
        val limit = setLimit(type, seats)
        return when {
            limit != null -> (limit - have).coerceAtLeast(0)
            have > 0 -> 0
            else -> 1
        }
    }

    /** Каталог для добавок: подходящий тип комнаты и только то, что не повторяет мебель пользователя. */
    fun candidates(room: Room, roomType: FurnitureCategory, seats: Int? = null): List<FurnitureCatalogItem> =
        AiLayoutPrompt.catalogFor(roomType).filter { remainingFor(it.type, room.furniture, seats) > 0 }
}
