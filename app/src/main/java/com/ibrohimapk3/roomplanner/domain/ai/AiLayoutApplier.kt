package com.ibrohimapk3.roomplanner.domain.ai

import com.ibrohimapk3.roomplanner.domain.geometry.GeometryEngine
import com.ibrohimapk3.roomplanner.domain.model.Furniture
import com.ibrohimapk3.roomplanner.domain.model.FurnitureCatalog
import com.ibrohimapk3.roomplanner.domain.model.FurnitureCategory
import com.ibrohimapk3.roomplanner.domain.model.FurnitureType
import com.ibrohimapk3.roomplanner.domain.model.Room
import com.ibrohimapk3.roomplanner.domain.placement.AutoPlacer
import java.util.UUID
import kotlin.math.abs
import kotlin.math.round

/**
 * Превращает «замысел» ИИ в проверенную расстановку.
 *
 * ИИ часто ошибается на пару сантиметров, поэтому каждый предмет:
 * 1. ставится ровно туда, куда просил ИИ, если [AutoPlacer.fits] согласен;
 * 2. иначе чуть сдвигается (до 30 см) в ближайшее допустимое место;
 * 3. иначе отбрасывается, а его место ищет [AutoPlacer].
 * Так итоговый вариант всегда проходит все проверки, а красивая идея ИИ сохраняется.
 */
object AiLayoutApplier {

    private const val MAX_ITEMS = 24
    private val nudgeSteps = listOf(0.05, 0.1, 0.15, 0.2, 0.3)
    private val directions = listOf(
        0.0 to -1.0, 0.0 to 1.0, -1.0 to 0.0, 1.0 to 0.0,
        -0.7071 to -0.7071, 0.7071 to -0.7071, -0.7071 to 0.7071, 0.7071 to 0.7071
    )

    /**
     * @param baseRoom комната (мебель в ней игнорируется);
     * @param templates мебель пользователя, которую нужно переставить. Если список пуст,
     *        ИИ сам выбирает набор и размеры берутся из каталога.
     */
    fun apply(
        baseRoom: Room,
        variant: AiLayoutVariant,
        templates: List<Furniture>,
        roomType: FurnitureCategory? = null,
        seats: Int? = null
    ): AppliedVariant {
        var room = baseRoom.copy(furniture = emptyList())
        val keepUserSet = templates.isNotEmpty()
        val queues: Map<FurnitureType, ArrayDeque<Furniture>> =
            templates.groupBy { it.type }.mapValues { ArrayDeque(it.value) }
        val bounds = GeometryEngine.calculateBounds(room)

        val rejected = mutableListOf<Furniture>()
        var exact = 0
        var adjusted = 0
        val maxAdditions = AiAdditionPolicy.maxAdditions(GeometryEngine.calculateArea(room), seats)
        val allowedAdditionTypes = roomType?.let { type -> AiLayoutPrompt.catalogFor(type, AiAdditionPolicy.hasModularKitchen(templates)).map { it.type }.toSet() }
        val addedByType = mutableMapOf<FurnitureType, Int>()
        var added = 0

        for (item in variant.items) {
            if (room.furniture.size >= MAX_ITEMS) break
            val template = if (keepUserSet) queues[item.type]?.removeFirstOrNull() else null
            // У пользователя уже есть мебель, а этого предмета среди неё нет (или он закончился) — это добавка от ИИ.
            val isAddition = keepUserSet && template == null
            if (isAddition) {
                val allowed = added < maxAdditions &&
                    (allowedAdditionTypes == null || item.type in allowedAdditionTypes) &&
                    (addedByType[AiAdditionPolicy.familyKey(item.type)] ?: 0) < AiAdditionPolicy.remainingFor(item.type, templates, seats)
                if (!allowed) continue
            }

            val facing = item.facing ?: facingTowards(bounds.centerX - item.x, bounds.centerY - item.y)
            val start = (template ?: fromCatalog(item.type)).copy(
                x = round2(item.x),
                y = round2(item.y),
                rotation = facing.rotationDegrees
            )
            val fit = findFit(room, start)
            if (fit == null) {
                // Предмет пользователя ищет место по правилам, а необязательная добавка от ИИ просто отбрасывается.
                if (!isAddition) rejected += start
                continue
            }
            if (isAddition) {
                added++
                val key = AiAdditionPolicy.familyKey(item.type)
                addedByType[key] = (addedByType[key] ?: 0) + 1
            }
            room = room.copy(furniture = room.furniture + fit.first)
            if (fit.second) adjusted++ else exact++
        }

        // Предметы пользователя, которые ИИ пропустил, тоже нужно расставить
        queues.values.forEach { queue -> rejected += queue }

        val filled = if (rejected.isEmpty()) null else AutoPlacer.placeExisting(room, rejected)
        return AppliedVariant(
            name = variant.name,
            description = variant.description,
            room = filled?.room ?: room,
            aiExact = exact,
            aiAdjusted = adjusted,
            filledByRules = filled?.placed?.size ?: 0,
            unplaced = filled?.unplaced.orEmpty(),
            fromAi = true,
            addedCount = added
        )
    }

    /** Предмет как есть или, если не подходит, сдвинутый на несколько сантиметров. Второе значение — «был сдвиг». */
    private fun findFit(room: Room, item: Furniture): Pair<Furniture, Boolean>? {
        if (AutoPlacer.fits(room, item)) return item to false
        for (step in nudgeSteps) {
            for ((dx, dy) in directions) {
                val moved = item.copy(x = round2(item.x + dx * step), y = round2(item.y + dy * step))
                if (AutoPlacer.fits(room, moved)) return moved to true
            }
        }
        return null
    }

    private fun facingTowards(dx: Double, dy: Double): Facing =
        if (abs(dx) > abs(dy)) {
            if (dx > 0) Facing.EAST else Facing.WEST
        } else {
            if (dy > 0) Facing.SOUTH else Facing.NORTH
        }

    private fun fromCatalog(type: FurnitureType): Furniture {
        val c = FurnitureCatalog.find(type)
        return Furniture(
            id = UUID.randomUUID().toString(),
            type = type,
            name = c.defaultName,
            x = 0.0,
            y = 0.0,
            width = c.defaultWidth,
            depth = c.defaultDepth,
            rotation = 0.0,
            colorHex = c.defaultColorHex,
            elevation = c.defaultElevation,
            itemHeight = c.defaultHeight
        )
    }

    private fun round2(value: Double): Double = round(value * 100.0) / 100.0
}
