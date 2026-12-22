package com.ibrohimapk3.roomplanner.domain.ai

import com.ibrohimapk3.roomplanner.domain.model.Furniture
import com.ibrohimapk3.roomplanner.domain.model.FurnitureCatalogItem
import com.ibrohimapk3.roomplanner.domain.model.FurnitureCategory
import com.ibrohimapk3.roomplanner.domain.model.FurnitureType
import com.ibrohimapk3.roomplanner.domain.model.Room

/**
 * Правила, по которым ИИ может ДОПОЛНЯТЬ мебель пользователя (одни и те же и в запросе к ИИ, и при проверке ответа).
 * - Мебель пользователя обязательна и никогда не заменяется.
 * - Новый предмет можно добавить, только если такого типа у пользователя ещё нет: второй диван не появится.
 * - Исключение: стулья и тумбочки идут комплектом, их можно докомплектовать до 4 и до 2.
 * - Количество добавок ограничено площадью комнаты.
 */
object AiAdditionPolicy {

    private val setLimits = mapOf(FurnitureType.CHAIR to 4, FurnitureType.NIGHTSTAND to 2)

    fun maxAdditions(areaSqMeters: Double): Int = (areaSqMeters / 4.0).toInt().coerceIn(1, 6)

    /** Сколько ещё предметов этого типа можно добавить к мебели пользователя. */
    fun remainingFor(type: FurnitureType, userFurniture: List<Furniture>): Int {
        val have = userFurniture.count { it.type == type }
        val limit = setLimits[type]
        return when {
            limit != null -> (limit - have).coerceAtLeast(0)
            have > 0 -> 0
            else -> 1
        }
    }

    /** Каталог для добавок: подходящий тип комнаты и только то, что не повторяет мебель пользователя. */
    fun candidates(room: Room, roomType: FurnitureCategory): List<FurnitureCatalogItem> =
        AiLayoutPrompt.catalogFor(roomType).filter { remainingFor(it.type, room.furniture) > 0 }
}
