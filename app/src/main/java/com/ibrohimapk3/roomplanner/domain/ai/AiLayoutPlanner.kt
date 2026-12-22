package com.ibrohimapk3.roomplanner.domain.ai

import com.ibrohimapk3.roomplanner.domain.model.FurnitureCategory
import com.ibrohimapk3.roomplanner.domain.model.Room
import com.ibrohimapk3.roomplanner.domain.placement.AutoPlacer
import kotlin.coroutines.cancellation.CancellationException

/**
 * Главный сценарий «ИИ-дизайн»:
 * запрос к ИИ → разбор ответа → проверка и подгонка каждого варианта → список готовых вариантов.
 *
 * Если ИИ недоступен (нет интернета, не задан ключ, лимит) или ответил непонятно,
 * возвращается один запасной вариант по правилам [AutoPlacer] и пояснение для пользователя.
 */
class AiLayoutPlanner(private val service: LayoutAiService) {

    suspend fun plan(room: Room, roomType: FurnitureCategory, wishes: String): AiPlan {
        val prompt = AiLayoutPrompt.build(room, roomType, wishes)
        val answer = try {
            service.generate(prompt)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }

        val text = answer.getOrElse { error ->
            return fallback(room, roomType, "ИИ сейчас недоступен: ${error.message ?: "неизвестная ошибка"}.")
        }

        val parsed = AiLayoutParser.parse(text)
        if (parsed.variants.isEmpty()) {
            return fallback(room, roomType, "ИИ ответил в неожиданном формате.")
        }

        val applied = parsed.variants
            .map { AiLayoutApplier.apply(room, it, room.furniture, roomType) }
            .filter { it.furnitureCount > 0 }
            .distinctBy { variant ->
                variant.room.furniture.map { "${it.type}:${it.x}:${it.y}:${it.rotation}" }.sorted()
            }

        if (applied.isEmpty()) {
            return fallback(room, roomType, "ИИ не смог предложить подходящую расстановку.")
        }
        return AiPlan(applied, notice = null)
    }

    /** Запасной вариант без ИИ: то же, что делает кнопка «Авторасстановка». */
    private fun fallback(room: Room, roomType: FurnitureCategory, reason: String): AiPlan {
        val base = room.copy(furniture = emptyList())
        val result = if (room.furniture.isNotEmpty()) {
            AutoPlacer.placeExisting(base, room.furniture)
        } else {
            AutoPlacer.arrange(base, roomType)
        }
        val variant = AppliedVariant(
            name = "Расстановка по правилам",
            description = "Простая расстановка без ИИ: мебель у стен, проходы свободны.",
            room = result.room,
            aiExact = 0,
            aiAdjusted = 0,
            filledByRules = result.placed.size,
            unplaced = result.unplaced,
            fromAi = false
        )
        val variants = if (result.placed.isEmpty()) emptyList() else listOf(variant)
        return AiPlan(variants, notice = "$reason Показан запасной вариант по правилам.")
    }
}
