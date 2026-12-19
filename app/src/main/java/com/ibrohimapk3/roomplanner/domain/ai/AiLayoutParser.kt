package com.ibrohimapk3.roomplanner.domain.ai

import com.ibrohimapk3.roomplanner.domain.model.FurnitureType
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * Разбирает ответ ИИ. Терпим к мелочам: обёртка ```json, русские названия типов и сторон света,
 * числа со строкой и запятой. Всё непонятное отбрасывается и считается в [AiParseResult.skippedItems].
 */
object AiLayoutParser {

    private val json = Json { isLenient = true; ignoreUnknownKeys = true }

    fun parse(text: String): AiParseResult {
        val empty = AiParseResult(emptyList(), 0)
        val payload = extractJson(text) ?: return empty
        val root = runCatching { json.parseToJsonElement(payload) }.getOrNull() ?: return empty
        val layouts = when (root) {
            is JsonObject -> root["layouts"] as? JsonArray
            is JsonArray -> root
            else -> null
        } ?: return empty

        var skipped = 0
        val variants = layouts.mapIndexedNotNull { index, element ->
            val obj = element as? JsonObject ?: return@mapIndexedNotNull null
            val items = (obj["furniture"] as? JsonArray).orEmpty().mapNotNull { raw ->
                parseItem(raw).also { if (it == null) skipped++ }
            }
            if (items.isEmpty()) return@mapIndexedNotNull null
            AiLayoutVariant(
                name = obj.string("name")?.trim()?.takeIf { it.isNotEmpty() } ?: "Вариант ${index + 1}",
                description = obj.string("description")?.trim().orEmpty(),
                items = items
            )
        }
        return AiParseResult(variants, skipped)
    }

    private fun parseItem(raw: JsonElement): AiPlacedItem? {
        val obj = raw as? JsonObject ?: return null
        val type = parseType(obj.string("type")) ?: return null
        val x = obj["x"].asDouble() ?: return null
        val y = obj["y"].asDouble() ?: return null
        if (kotlin.math.abs(x) > 1000.0 || kotlin.math.abs(y) > 1000.0) return null
        val facing = Facing.parse(obj.string("facing"))
            ?: obj["rotation"].asDouble()?.let { Facing.fromRotation(it) }
        return AiPlacedItem(type, x, y, facing)
    }

    private fun parseType(raw: String?): FurnitureType? {
        val key = raw?.trim() ?: return null
        if (key.isEmpty()) return null
        val normalized = key.uppercase().replace('-', '_').replace(' ', '_')
        return FurnitureType.entries.firstOrNull { it.name == normalized }
            ?: FurnitureType.entries.firstOrNull { it.displayName.equals(key, ignoreCase = true) }
    }

    /** Вырезает JSON из ответа: убирает Markdown-ограждения и текст вокруг. */
    private fun extractJson(text: String): String? {
        val start = text.indexOfFirst { it == '{' || it == '[' }
        val end = text.indexOfLast { it == '}' || it == ']' }
        if (start < 0 || end <= start) return null
        return text.substring(start, end + 1)
    }

    private fun JsonObject.string(key: String): String? =
        (this[key] as? JsonPrimitive)?.takeIf { it.isString || it.content != "null" }?.content

    private fun JsonElement?.asDouble(): Double? {
        val value = (this as? JsonPrimitive)?.content?.replace(',', '.')?.toDoubleOrNull() ?: return null
        return value.takeIf { it.isFinite() }
    }
}
