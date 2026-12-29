package com.ibrohimapk3.roomplanner.domain.ai

import com.ibrohimapk3.roomplanner.core.geometry.GeometryMath
import com.ibrohimapk3.roomplanner.domain.geometry.GeometryEngine
import com.ibrohimapk3.roomplanner.domain.model.ArchitecturalElement
import com.ibrohimapk3.roomplanner.domain.model.ArchitecturalElementType
import com.ibrohimapk3.roomplanner.domain.model.FurnitureCatalog
import com.ibrohimapk3.roomplanner.domain.model.FurnitureCatalogItem
import com.ibrohimapk3.roomplanner.domain.model.FurnitureCategory
import com.ibrohimapk3.roomplanner.domain.model.FurnitureType
import com.ibrohimapk3.roomplanner.domain.model.Room
import com.ibrohimapk3.roomplanner.domain.model.RoomProfiles
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

/**
 * Собирает запрос к ИИ. ИИ получает точную геометрию комнаты в координатах приложения и
 * возвращает только «замысел» (что, где, куда смотрит): размеры предметов приложение берёт из каталога.
 */
object AiLayoutPrompt {

    private const val DOOR_CLEAR_ZONE = 1.0
    private const val WINDOW_CLEAR_ZONE = 0.6

    /** Предметы, которые ИИ может выбирать сам, когда в комнате ещё нет мебели. */
    fun catalogFor(roomType: FurnitureCategory, includeModular: Boolean = false): List<FurnitureCatalogItem> =
        FurnitureCatalog.items.filter { item ->
            item.type != FurnitureType.TV &&
                item.type != FurnitureType.CUSTOM_ITEM &&
                // отдельные кухонные модули ИИ получает, только если пользователь сам собирает кухню из модулей
                (includeModular || item.type !in AiAdditionPolicy.modularKitchen) &&
                RoomProfiles.allows(roomType, item.type)
        }

    /** Какой тип комнаты вероятнее всего у пользователя, судя по мебели, которую он уже добавил. */
    fun dominantCategory(room: Room): FurnitureCategory? =
        room.furniture
            .map { it.type.category }
            .filter { it != FurnitureCategory.OTHER }
            .groupingBy { it }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key

    /** Короткий список мебели пользователя для окна ИИ, например «Диван, Стул ×4, ТВ-тумба». */
    fun furnitureSummary(room: Room): String =
        room.furniture
            .groupingBy { it.type.displayName }
            .eachCount()
            .entries
            .joinToString(", ") { (name, count) -> if (count > 1) "$name ×$count" else name }

    fun maxItemsFor(areaSqMeters: Double): Int =
        max(4, min(14, (areaSqMeters / 2.0).toInt() + 3))

    fun roomTypeName(roomType: FurnitureCategory): String = when (roomType) {
        FurnitureCategory.LIVING_ROOM -> "гостиная"
        FurnitureCategory.BEDROOM -> "спальня"
        FurnitureCategory.KITCHEN -> "кухня"
        FurnitureCategory.DINING_ROOM -> "столовая"
        FurnitureCategory.KIDS_ROOM -> "детская"
        FurnitureCategory.OFFICE -> "кабинет"
        FurnitureCategory.BATHROOM -> "ванная"
        FurnitureCategory.HALLWAY -> "прихожая"
        FurnitureCategory.DRESSING_ROOM -> "гардеробная"
        FurnitureCategory.BALCONY -> "балкон"
        FurnitureCategory.OTHER -> "универсальная комната"
    }

    fun build(room: Room, roomType: FurnitureCategory, wishes: String, variants: Int = 3): String = buildString {
        val points = GeometryEngine.toPoints(room.vertices)
        val bounds = GeometryMath.boundingBox(points)
        val area = GeometryEngine.calculateArea(room)
        val halfWall = room.wallThickness / 2.0
        val seats = AiWishes.parseSeats(wishes)
        val modular = AiAdditionPolicy.hasModularKitchen(room.furniture)
        val needsSeats = seats != null && catalogFor(roomType).any { it.type == FurnitureType.CHAIR }

        appendLine("Ты — профессиональный дизайнер интерьеров. Предложи 3 РАЗНЫХ красивых и практичных варианта расстановки мебели в комнате.")
        appendLine()
        appendLine("КОМНАТА")
        appendLine("Тип комнаты: ${roomTypeName(roomType)}.")
        appendLine("Система координат: метры, X вправо, Y вниз. Север — вверх (Y уменьшается), юг — вниз, восток — вправо, запад — влево.")
        appendLine("Контур комнаты (по порядку обхода): " + points.joinToString(", ") { "(${fmt(it.x)}; ${fmt(it.y)})" } + ".")
        appendLine(
            "Габариты: x от ${fmt(bounds.minX)} до ${fmt(bounds.maxX)}, y от ${fmt(bounds.minY)} до ${fmt(bounds.maxY)}, " +
                "площадь ${fmt(area)} м². Высота потолка ${fmt(room.height)} м."
        )
        appendLine(
            "Стена — это линия контура толщиной ${fmt(room.wallThickness)} м: по ${fmt(halfWall)} м в обе стороны от линии заняты. " +
                "Предмет «вплотную к стене» имеет край на расстоянии ${fmt(halfWall + 0.02)} м от линии контура."
        )

        val doors = room.architecturalElements.filter { it.type == ArchitecturalElementType.DOOR }
        val windows = room.architecturalElements.filter { it.type == ArchitecturalElementType.WINDOW }
        val obstacles = room.architecturalElements.filter { !it.type.requiresWallAttachment }

        if (doors.isEmpty() && windows.isEmpty()) {
            appendLine("Дверей и окон в комнате не отмечено.")
        }
        doors.forEach {
            appendLine(
                "Дверь: центр (${fmt(it.x)}; ${fmt(it.y)}), ширина ${fmt(it.width)} м, ${wallSide(bounds.minX, bounds.maxX, bounds.minY, bounds.maxY, it)}. " +
                    "Зона перед дверью ${fmt(DOOR_CLEAR_ZONE)} м вглубь комнаты должна быть свободна."
            )
        }
        windows.forEach {
            appendLine(
                "Окно: центр (${fmt(it.x)}; ${fmt(it.y)}), ширина ${fmt(it.width)} м, ${wallSide(bounds.minX, bounds.maxX, bounds.minY, bounds.maxY, it)}. " +
                    "Перед окном (${fmt(WINDOW_CLEAR_ZONE)} м вглубь) высокую мебель выше 1 м не ставь."
            )
        }
        obstacles.forEach {
            appendLine(
                "${it.type.displayName}: центр (${fmt(it.x)}; ${fmt(it.y)}), размер ${fmt(it.width)} × ${fmt(it.depth)} м, " +
                    "поворот ${fmt(it.rotation)}°. Это препятствие, ставить сюда мебель нельзя."
            )
        }
        if (wishes.isNotBlank()) {
            appendLine("ГЛАВНОЕ ПОЖЕЛАНИЕ ПОЛЬЗОВАТЕЛЯ: «${wishes.trim().take(300).replace('\n', ' ')}».")
            appendLine("Пожелание важнее всех ограничений на добавки ниже: чтобы его выполнить, добавляй мебель из списка, даже если комната небольшая (проходы при этом оставляй свободными).")
        }
        if (needsSeats) {
            appendLine(
                "Нужно $seats мест за столом: в КАЖДОМ варианте должны быть обеденный стол и не меньше ${AiAdditionPolicy.chairsFor(seats!!)} стульев, " +
                    "если они есть в списке. Столько стульев ставь вокруг стола (можно часть у стены или скамьёй у стены не заменять)."
            )
        }
        appendLine()

        appendLine("МЕБЕЛЬ")
        if (room.furniture.isNotEmpty()) {
            appendLine("ОБЯЗАТЕЛЬНЫЕ предметы пользователя. Он выбрал их сам: используй каждый, не заменяй другими и не убирай, размеры не меняй (одна запись в ответе на один предмет):")
            room.furniture.forEach { f ->
                appendLine("- ${f.type.name} (${f.type.displayName}): ширина ${fmt(f.width)} м × глубина ${fmt(f.depth)} м, высота ${fmt(f.itemHeight)} м${hangingNote(f.elevation)}")
            }
            val extras = AiAdditionPolicy.candidates(room, roomType, seats)
            val extraLimit = AiAdditionPolicy.maxAdditions(area, seats)
            if (extras.isNotEmpty()) {
                appendLine()
                appendLine(
                    "ДОБАВЬ недостающее: до $extraLimit новых предметов, только из этого списка. " +
                        "Комната должна выглядеть законченной и жилой: если не хватает основных предметов (обеденной зоны на кухне, тумбочек у кровати, " +
                        "столика у дивана и т. п.), добавь их в каждом варианте, если проходы остаются свободными. " +
                        "Два предмета пользователя без добавок — это плохой результат. Не добавляй только то, что реально не помещается. " +
                        "Не повторяй то, что уже есть у пользователя: второй диван, второй шкаф и т. п. не добавляй. " +
                        "Стулья и тумбочки можно докомплектовать до набора (стульев всего не больше ${AiAdditionPolicy.chairsFor(max(seats ?: 4, 4))}). " +
                        "Каждый вариант должен отличаться от других:"
                )
                extras.forEach { c ->
                    appendLine("- ${c.type.name} (${c.type.displayName}): ширина ${fmt(c.defaultWidth)} м × глубина ${fmt(c.defaultDepth)} м, высота ${fmt(c.defaultHeight)} м${hangingNote(c.defaultElevation)}")
                }
            }
        } else {
            val limit = maxItemsFor(area)
            appendLine("Мебели в комнате пока нет. Сам выбери подходящий набор из каталога, не больше $limit предметов (несколько одинаковых — несколько записей):")
            catalogFor(roomType, includeModular = modular).forEach { c ->
                appendLine("- ${c.type.name} (${c.type.displayName}): ширина ${fmt(c.defaultWidth)} м × глубина ${fmt(c.defaultDepth)} м, высота ${fmt(c.defaultHeight)} м${hangingNote(c.defaultElevation)}")
            }
        }
        appendLine()

        appendLine("КАК ЗАДАВАТЬ ПОЛОЖЕНИЕ")
        appendLine("- x, y — координаты ЦЕНТРА предмета в координатах комнаты (см. выше).")
        appendLine("- facing — куда смотрит ПЕРЕД предмета: north, south, east или west. Спинка дивана, изголовье кровати, задняя стенка шкафа и тумбы — с противоположной стороны. Предмет у стены стоит спиной к стене и смотрит в комнату.")
        appendLine("- «Ширина» — вдоль фронта предмета, «глубина» — от спинки к фронту. При facing north или south предмет занимает по X ширину, по Y глубину. При east или west — по X глубину, по Y ширину.")
        appendLine("- Предмет целиком внутри комнаты, не пересекается с другими предметами и препятствиями (ковёр — исключение, он лежит под мебелью).")
        appendLine()

        appendLine("ПРАВИЛА ДИЗАЙНА")
        appendLine("1. Основные проходы не уже 0.9 м, второстепенные не уже 0.7 м. Перед дверью и окном свободно.")
        appendLine("2. Гостиная: диван спинкой к стене или как зонирующий элемент; ТВ-тумба напротив дивана на расстоянии 2–3.5 м и смотрит на него; журнальный столик перед диваном на 0.4–0.5 м; ковёр под столиком; кресла сбоку лицом к столику.")
        appendLine("3. Спальня: кровать изголовьем к стене, по бокам тумбочки (с боков кровати оставь проход); шкаф в углу или вдоль глухой стены; комод и стол — вдоль свободных стен.")
        appendLine("4. Кухня: гарнитур вдоль стены, холодильник у края гарнитура, обеденный стол с проходом не менее 0.8 м вокруг.")
        appendLine("5. Особенности комнаты (${roomTypeName(roomType)}): ${roomHint(roomType)}")
        appendLine("6. Кухня из отдельных модулей: плита и мойка в одну линию вдоль стены с нижними шкафами между ними, вытяжка строго над плитой. Предметы с подъёмом (навесные шкафы, вытяжка) висят над нижними и на плане могут занимать то же место.")
        appendLine("7. Используй симметрию и ось композиции, группируй предметы в зоны. Не ставь мебель «как попало».")
        appendLine("8. Варианты должны отличаться идеей (например: классическая у стен, свободная с зонированием, акцент у окна), а не просто сдвигом на несколько сантиметров.")
        appendLine("9. Если комната маленькая — выбирай компактное расположение, но предметы пользователя и его пожелание важнее: их не убирай.")
        appendLine()

        appendLine("ФОРМАТ ОТВЕТА")
        appendLine("Верни ТОЛЬКО корректный JSON без Markdown и пояснений. Ровно $variants варианта. Поле type — только имя из списка выше (например SOFA). Размеры предметов не указывай.")
        appendLine("{\"layouts\":[{\"name\":\"Короткое название\",\"description\":\"1–2 предложения: чем красиво и удобно\",\"furniture\":[{\"type\":\"SOFA\",\"x\":2.5,\"y\":0.6,\"facing\":\"south\"}]}]}")
    }

    private fun wallSide(minX: Double, maxX: Double, minY: Double, maxY: Double, e: ArchitecturalElement): String {
        val distances = listOf(
            "в северной стене (верх)" to kotlin.math.abs(e.y - minY),
            "в южной стене (низ)" to kotlin.math.abs(e.y - maxY),
            "в западной стене (лево)" to kotlin.math.abs(e.x - minX),
            "в восточной стене (право)" to kotlin.math.abs(e.x - maxX)
        )
        return distances.minBy { it.second }.first
    }

    /** Короткий совет по расстановке для типа комнаты. */
    fun roomHint(roomType: FurnitureCategory): String = when (roomType) {
        FurnitureCategory.LIVING_ROOM -> "диван напротив ТВ или камина, вокруг журнального столика проход не уже 0.6 м."
        FurnitureCategory.BEDROOM -> "изголовье кровати у стены, тумбочки по бокам, шкаф не мешает двери."
        FurnitureCategory.KITCHEN -> "рабочий треугольник: мойка, плита и холодильник рядом, обеденная зона отдельно."
        FurnitureCategory.DINING_ROOM -> "стол в центре, вокруг него не меньше 0.8 м свободно для стульев, буфет и сервант у стены."
        FurnitureCategory.KIDS_ROOM -> "кровать подальше от двери, рабочий стол у окна, в центре свободное место для игр, острых углов в проходе нет."
        FurnitureCategory.OFFICE -> "стол боком или лицом к окну, кресло с запасом 0.9 м позади, стеллажи у стены."
        FurnitureCategory.BATHROOM -> "ванна или душ вдоль стены или в углу, унитаз и раковина рядом, перед сантехникой свободно не меньше 0.6 м."
        FurnitureCategory.HALLWAY -> "обувница и вешалка у входа, зеркало на свободной стене, проход не уже 0.9 м."
        FurnitureCategory.DRESSING_ROOM -> "хранение вдоль стен буквой П или Г, посередине проход не уже 0.9 м, зеркало на свободной стене."
        FurnitureCategory.BALCONY -> "лёгкая мебель вдоль стены, проход к двери и окну свободен, цветы и ящики у края."
        FurnitureCategory.OTHER -> "расставляй по назначению предметов."
    }

    /** Пометка для предметов, которые висят над полом (навесной шкаф, вытяжка). */
    private fun hangingNote(elevation: Double): String =
        if (elevation > 0.05) ", висит на высоте ${fmt(elevation)} м от пола" else ""

    private fun fmt(value: Double): String =
        String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.').ifEmpty { "0" }
}
