package com.ibrohimapk3.roomplanner.data.ai

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/** Сборка запроса и разбор ответа Gemini REST API (generateContent). Без сети — легко тестировать. */
internal object GeminiResponse {

    private val json = Json { isLenient = true; ignoreUnknownKeys = true }

    fun buildRequestBody(prompt: String, temperature: Double = 0.8): String =
        buildJsonObject {
            putJsonArray("contents") {
                addJsonObject {
                    putJsonArray("parts") {
                        addJsonObject { put("text", prompt) }
                    }
                }
            }
            putJsonObject("generationConfig") {
                put("responseMimeType", "application/json")
                put("temperature", temperature)
            }
        }.toString()

    /** Текст первого кандидата или null, если ответ пустой/заблокирован. */
    fun extractText(body: String): String? {
        val root = parse(body) ?: return null
        val candidate = ((root["candidates"] as? JsonArray)?.firstOrNull()) as? JsonObject ?: return null
        val parts = (candidate["content"] as? JsonObject)?.get("parts") as? JsonArray ?: return null
        val text = parts.mapNotNull { ((it as? JsonObject)?.get("text") as? JsonPrimitive)?.content }
            .joinToString("")
        return text.takeIf { it.isNotBlank() }
    }

    /** Причина блокировки запроса (если сервер отказал по правилам безопасности). */
    fun blockReason(body: String): String? {
        val feedback = parse(body)?.get("promptFeedback") as? JsonObject ?: return null
        return (feedback["blockReason"] as? JsonPrimitive)?.content
    }

    /** Сообщение об ошибке из тела ответа сервера. */
    fun errorMessage(body: String): String? {
        val error = parse(body)?.get("error") as? JsonObject ?: return null
        return (error["message"] as? JsonPrimitive)?.content
    }

    /** Понятное пользователю объяснение по коду ответа сервера. */
    fun friendlyError(httpCode: Int, body: String): String = when (httpCode) {
        400 -> if (errorMessage(body)?.contains("API key", ignoreCase = true) == true) {
            "неверный ключ API"
        } else {
            "сервер не принял запрос (400)"
        }

        401, 403 -> "нет доступа: проверьте ключ API"
        404 -> "модель не найдена: проверьте имя модели в настройках"
        429 -> "исчерпан бесплатный лимит запросов, попробуйте позже"
        in 500..599 -> "сервер ИИ временно не работает ($httpCode)"
        else -> "ошибка сервера ($httpCode)"
    }

    private fun parse(body: String): JsonObject? =
        runCatching { json.parseToJsonElement(body) }.getOrNull() as? JsonObject
}
