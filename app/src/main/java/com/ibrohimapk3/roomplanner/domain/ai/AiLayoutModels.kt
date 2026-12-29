package com.ibrohimapk3.roomplanner.domain.ai

import com.ibrohimapk3.roomplanner.domain.model.FurnitureType
import com.ibrohimapk3.roomplanner.domain.model.Room
import kotlin.math.roundToInt

/**
 * Куда смотрит «перед» предмета. Север — вверх по экрану (Y уменьшается).
 * Углы совпадают с соглашением приложения: при rotation = 0 предмет смотрит вниз (на юг).
 */
enum class Facing(val rotationDegrees: Double) {
    SOUTH(0.0),
    WEST(90.0),
    NORTH(180.0),
    EAST(270.0);

    companion object {
        fun parse(raw: String?): Facing? = when (raw?.trim()?.lowercase()) {
            "north", "n", "up", "север", "с" -> NORTH
            "south", "s", "down", "юг", "ю" -> SOUTH
            "east", "e", "right", "восток", "в" -> EAST
            "west", "w", "left", "запад", "з" -> WEST
            else -> null
        }

        /** Ближайшее из четырёх направлений для угла поворота в градусах. */
        fun fromRotation(degrees: Double): Facing {
            val quarter = ((degrees % 360.0 + 360.0) % 360.0 / 90.0).roundToInt() % 4
            return entries[quarter]
        }
    }
}

/** Один предмет из ответа ИИ: [x], [y] — центр предмета в метрах в координатах комнаты. */
data class AiPlacedItem(
    val type: FurnitureType,
    val x: Double,
    val y: Double,
    val facing: Facing?
)

/** Один вариант расстановки из ответа ИИ (до проверки). */
data class AiLayoutVariant(
    val name: String,
    val description: String,
    val items: List<AiPlacedItem>
)

data class AiParseResult(
    val variants: List<AiLayoutVariant>,
    val skippedItems: Int
)

/**
 * Проверенный вариант: все предметы гарантированно проходят [com.ibrohimapk3.roomplanner.domain.geometry.ConstraintChecker].
 *
 * @property room комната с расставленной мебелью;
 * @property aiExact сколько предметов встали ровно так, как предложил ИИ;
 * @property aiAdjusted сколько предметов пришлось чуть сдвинуть (ИИ ошибся на несколько сантиметров);
 * @property filledByRules сколько предметов поставила авторасстановка вместо отброшенных вариантов ИИ;
 * @property unplaced типы мебели, для которых места не нашлось;
 * @property addedCount сколько предметов ИИ добавил к мебели пользователя.
 * @property fromAi false для запасного варианта «по правилам».
 */
data class AppliedVariant(
    val name: String,
    val description: String,
    val room: Room,
    val aiExact: Int,
    val aiAdjusted: Int,
    val filledByRules: Int,
    val unplaced: List<FurnitureType>,
    val fromAi: Boolean,
    val addedCount: Int = 0
) {
    val furnitureCount: Int get() = room.furniture.size
}

/** Результат работы планировщика: варианты и пояснение для пользователя (если нужно). */
data class AiPlan(
    val variants: List<AppliedVariant>,
    val notice: String?
)

/** Источник ответов ИИ. Возвращает текст ответа модели (ожидается JSON) или ошибку с понятным сообщением. */
interface LayoutAiService {
    suspend fun generate(prompt: String, speed: AiSpeed = AiSpeed.BETTER): Result<String>
}
