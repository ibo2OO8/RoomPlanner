package com.ibrohimapk3.roomplanner.domain.ai

/**
 * Как создавать дизайн: быстрее или лучше. Пользователь выбирает режим в окне «ИИ-дизайн».
 *
 * - [FAST]: сначала лёгкая быстрая модель, ждём ответ недолго, просим 2 варианта: ответ приходит за секунды, дизайн проще.
 * - [BETTER]: сначала более сильная модель, ждём дольше, 3 варианта: лучше расстановка, но дольше.
 * Если первая модель недоступна, пробуется следующая; конкретные имена задаются в настройках (ai.model, ai.fastModel).
 */
enum class AiSpeed(
    val label: String,
    val hint: String,
    /** Сколько вариантов просим у ИИ: чем меньше текста в ответе, тем быстрее он приходит. */
    val variants: Int,
    /** Сколько ждать ответ от одной модели, миллисекунды. */
    val readTimeoutMs: Int
) {
    FAST("Быстро", "Простой дизайн, ответ за несколько секунд", variants = 2, readTimeoutMs = 25_000),
    BETTER("Лучше", "Продуманнее, но может занять до минуты", variants = 3, readTimeoutMs = 45_000);

    /**
     * Модели в порядке попыток. [configured] это основной список из настроек (через запятую, лучшие первыми),
     * [fast] это быстрая модель. Повторы убираются, быстрая в режиме [BETTER] идёт последней как запасная.
     */
    fun modelsFor(configured: String, fast: String): List<String> {
        val quality = split(configured)
        val quick = split(fast)
        return when (this) {
            FAST -> (quick + quality).distinct()
            BETTER -> (quality + quick).distinct()
        }
    }

    private fun split(list: String): List<String> = list.split(',').map { it.trim() }.filter { it.isNotEmpty() }
}
