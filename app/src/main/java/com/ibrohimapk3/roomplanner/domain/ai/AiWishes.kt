package com.ibrohimapk3.roomplanner.domain.ai

/**
 * Достаёт из текста пожеланий то, что приложение может проверить само.
 * Сейчас это число людей: «кухня на 6 человек», «для шести персон», «семья из 5 человек».
 */
object AiWishes {

    private const val MAX_PEOPLE = 12

    private val numberWords = mapOf(
        "один" to 1,
        "одного" to 1,
        "два" to 2,
        "две" to 2,
        "двоих" to 2,
        "три" to 3,
        "трое" to 3,
        "троих" to 3,
        "четыре" to 4,
        "четверо" to 4,
        "четверых" to 4,
        "пять" to 5,
        "пятеро" to 5,
        "пятерых" to 5,
        "шесть" to 6,
        "шестеро" to 6,
        "шестерых" to 6,
        "семь" to 7,
        "семеро" to 7,
        "семерых" to 7,
        "восемь" to 8,
        "восьмеро" to 8,
        "восьмерых" to 8,
        "девять" to 9,
        "десять" to 10,
        "одиннадцать" to 11,
        "двенадцать" to 12,
        // «для шести человек»
        "двух" to 2,
        "трёх" to 3,
        "трех" to 3,
        "четырёх" to 4,
        "четырех" to 4,
        "пяти" to 5,
        "шести" to 6,
        "семи" to 7,
        "восьми" to 8,
        "девяти" to 9,
        "десяти" to 10
    )
    private const val NOUNS =
        "человек|человека|чел|людей|люди|персон|персоны|гостей|гостя|мест|места|место|едоков"

    // \b в Java не понимает кириллицу, поэтому границы слов задаём через \p{L}
    private const val END = """(?![\p{L}\d])"""
    private const val START = """(?<![\p{L}\d])"""

    private val digitsBefore = Regex("""$START(\d{1,2})\s*(?:-\s*х)?\s*(?:$NOUNS)$END""")
    private val wordsBefore =
        Regex("""$START(${numberWords.keys.joinToString("|")})\s+(?:$NOUNS)$END""")
    private val wordsAlone =
        Regex("""$START(двоих|троих|четверых|пятерых|шестерых|семерых|восьмерых)$END""")
    private val digitsAfterFamily =
        Regex("""$START(?:семья|семьи|нас|компания|компании)\s+(?:из\s+)?(\d{1,2})$END""")

    /** Сколько человек должно уместиться за столом, или null, если из текста это не понятно. */
    fun parseSeats(wishes: String): Int? {
        val text = wishes.lowercase()
        if (text.isBlank()) return null
        val found = buildList {
            digitsBefore.findAll(text).forEach { add(it.groupValues[1].toInt()) }
            digitsAfterFamily.findAll(text).forEach { add(it.groupValues[1].toInt()) }
            wordsBefore.findAll(text).forEach { numberWords[it.groupValues[1]]?.let(::add) }
            wordsAlone.findAll(text).forEach { numberWords[it.groupValues[1]]?.let(::add) }
        }.filter { it in 1..MAX_PEOPLE }
        return found.maxOrNull()
    }
}
