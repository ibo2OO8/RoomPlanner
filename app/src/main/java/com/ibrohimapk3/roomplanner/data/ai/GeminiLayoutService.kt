package com.ibrohimapk3.roomplanner.data.ai

import com.ibrohimapk3.roomplanner.domain.ai.AiSpeed
import com.ibrohimapk3.roomplanner.domain.ai.LayoutAiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import kotlin.coroutines.cancellation.CancellationException

/**
 * Клиент Gemini REST API (generateContent).
 *
 * @param baseUrl адрес API или вашего прокси, например https://generativelanguage.googleapis.com/v1beta;
 * @param model имя модели (проверьте актуальное в Google AI Studio). Можно перечислить несколько
 *        через запятую: если первая перегружена (503) или не найдена, пробуется следующая;
 * @param fastModel быстрая лёгкая модель для режима «Быстро» (она же запасная в режиме «Лучше»);
 * @param apiKey ключ API. Для выпуска приложения лучше оставить пустым и направить [baseUrl] на свой
 *        прокси, который подставляет ключ на сервере: ключ внутри приложения можно извлечь.
 */
class GeminiLayoutService(
    private val baseUrl: String,
    private val model: String,
    private val apiKey: String,
    private val fastModel: String = ""
) : LayoutAiService {

    override suspend fun generate(prompt: String, speed: AiSpeed): Result<String> = withContext(Dispatchers.IO) {
        if (baseUrl.isBlank() || (model.isBlank() && fastModel.isBlank())) {
            return@withContext Result.failure(IllegalStateException("ИИ не настроен (адрес или модель не заданы)"))
        }
        if (apiKey.isBlank() && baseUrl.contains("googleapis.com")) {
            return@withContext Result.failure(IllegalStateException("не задан ключ API (ai.apiKey в local.properties)"))
        }
        try {
            Result.success(requestWithFallback(prompt, speed))
        } catch (e: CancellationException) {
            throw e
        } catch (e: UnknownHostException) {
            Result.failure(IOException("нет подключения к интернету"))
        } catch (e: Exception) {
            Result.failure(IOException(e.message ?: "сбой при обращении к ИИ"))
        }
    }

    private fun requestWithFallback(prompt: String, speed: AiSpeed): String {
        val models = speed.modelsFor(model, fastModel)
        var last: IOException? = null
        for (name in models) {
            // Перегрузка (503/500) часто проходит сама: до трёх попыток на модель.
            for (attempt in 0 until 3) {
                try {
                    return request(prompt, name, speed.readTimeoutMs)
                } catch (e: SocketTimeoutException) {
                    // Модель слишком долго думает: не ждём ещё раз, пробуем следующую.
                    last = IOException("сервер ИИ слишком долго отвечает ($name)")
                    break
                } catch (e: HttpFailure) {
                    last = e
                    val transient = e.code == 503 || e.code == 500
                    if (!transient) break
                    if (attempt < 2) Thread.sleep(1500L * (attempt + 1))
                }
            }
        }
        throw last ?: IOException("модель не задана")
    }

    private class HttpFailure(val code: Int, message: String) : IOException(message)

    private fun request(prompt: String, model: String, readTimeoutMs: Int): String {
        val url = URL("${baseUrl.trimEnd('/')}/models/$model:generateContent")
        val connection = url.openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 15_000
            connection.readTimeout = readTimeoutMs
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            if (apiKey.isNotBlank()) connection.setRequestProperty("x-goog-api-key", apiKey)

            connection.outputStream.use { it.write(GeminiResponse.buildRequestBody(prompt).toByteArray(Charsets.UTF_8)) }

            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()

            if (code !in 200..299) throw HttpFailure(code, GeminiResponse.friendlyError(code, body))
            GeminiResponse.extractText(body)?.let { return it }

            val reason = GeminiResponse.blockReason(body)
            throw IOException(
                if (reason != null) "запрос отклонён сервером ($reason)" else "пустой ответ от ИИ"
            )
        } finally {
            connection.disconnect()
        }
    }
}
