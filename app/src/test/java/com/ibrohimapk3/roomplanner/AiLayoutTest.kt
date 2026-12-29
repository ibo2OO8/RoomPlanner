package com.ibrohimapk3.roomplanner

import com.ibrohimapk3.roomplanner.data.ai.GeminiResponse
import com.ibrohimapk3.roomplanner.domain.ai.AiLayoutApplier
import com.ibrohimapk3.roomplanner.domain.ai.AiLayoutParser
import com.ibrohimapk3.roomplanner.domain.ai.AiLayoutPlanner
import com.ibrohimapk3.roomplanner.domain.ai.AiAdditionPolicy
import com.ibrohimapk3.roomplanner.domain.ai.AiLayoutPrompt
import com.ibrohimapk3.roomplanner.domain.ai.AiLayoutVariant
import com.ibrohimapk3.roomplanner.domain.ai.AiSetCompleter
import com.ibrohimapk3.roomplanner.domain.ai.AiSpeed
import com.ibrohimapk3.roomplanner.domain.ai.AiWishes
import com.ibrohimapk3.roomplanner.domain.ai.AiPlacedItem
import com.ibrohimapk3.roomplanner.domain.ai.Facing
import com.ibrohimapk3.roomplanner.domain.ai.LayoutAiService
import com.ibrohimapk3.roomplanner.domain.geometry.ConstraintChecker
import com.ibrohimapk3.roomplanner.domain.geometry.GeometryEngine
import com.ibrohimapk3.roomplanner.domain.geometry.PolygonBuilder
import com.ibrohimapk3.roomplanner.domain.model.ArchitecturalElement
import com.ibrohimapk3.roomplanner.domain.model.ArchitecturalElementType
import com.ibrohimapk3.roomplanner.domain.model.DoorSwingDirection
import com.ibrohimapk3.roomplanner.domain.model.Furniture
import com.ibrohimapk3.roomplanner.domain.model.FurnitureCategory
import com.ibrohimapk3.roomplanner.domain.model.FurnitureType
import com.ibrohimapk3.roomplanner.domain.model.Room
import com.ibrohimapk3.roomplanner.domain.placement.AutoPlacer
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AiLayoutTest {

    private class FakeService(private val answer: Result<String>) : LayoutAiService {
        var lastPrompt: String? = null
        var lastSpeed: AiSpeed? = null
        override suspend fun generate(prompt: String, speed: AiSpeed): Result<String> {
            lastPrompt = prompt
            lastSpeed = speed
            return answer
        }
    }

    private fun livingRoom(): Room = PolygonBuilder.createRectangle("Гостиная", 5.0, 4.0, 2.7)

    private fun assertNoWarnings(room: Room) {
        val warnings = ConstraintChecker.validateRoom(room)
        assertTrue("Ожидали 0 предупреждений, а есть: ${warnings.map { it.message }}", warnings.isEmpty())
    }

    private fun roomWithDoorAndWindow(): Room {
        val base = PolygonBuilder.createRectangle("Комната", 5.0, 6.0, 2.7)
        val door = ArchitecturalElement(
            id = "door", type = ArchitecturalElementType.DOOR, x = 2.5, y = 6.0,
            width = 0.9, depth = base.wallThickness, wallId = base.walls[2].id, wallOffsetRatio = 0.5,
            swingDirection = DoorSwingDirection.LEFT_INWARD
        )
        val window = ArchitecturalElement(
            id = "window", type = ArchitecturalElementType.WINDOW, x = 2.5, y = 0.0,
            width = 1.4, depth = base.wallThickness, wallId = base.walls[0].id, wallOffsetRatio = 0.5
        )
        return GeometryEngine.syncWallAttachedElements(base.copy(architecturalElements = listOf(door, window)))
    }

    // ---------- Промт ----------

    @Test
    fun `prompt describes room doors windows and catalog for an empty room`() {
        val prompt = AiLayoutPrompt.build(roomWithDoorAndWindow(), FurnitureCategory.LIVING_ROOM, "скандинавский стиль")

        assertTrue(prompt.contains("гостиная"))
        assertTrue(prompt.contains("(0; 0), (5; 0), (5; 6), (0; 6)"))
        assertTrue(prompt.contains("Дверь: центр (2.5; 6)"))
        assertTrue(prompt.contains("в южной стене"))
        assertTrue(prompt.contains("Окно: центр (2.5; 0)"))
        assertTrue(prompt.contains("в северной стене"))
        assertTrue(prompt.contains("скандинавский стиль"))
        assertTrue(prompt.contains("- SOFA (Диван)"))
        assertTrue("кухонные предметы не нужны гостиной", !prompt.contains("KITCHEN_SET"))
        assertTrue("ТВ стоит на тумбе, отдельно не предлагаем", !prompt.contains("- TV ("))
    }

    @Test
    fun `prompt for room with furniture asks to rearrange exactly that set`() {
        val room = AutoPlacer.place(livingRoom(), listOf(FurnitureType.SOFA, FurnitureType.TV_STAND)).room
        val prompt = AiLayoutPrompt.build(room, FurnitureCategory.LIVING_ROOM, "")

        val required = prompt.substringAfter("ОБЯЗАТЕЛЬНЫЕ").substringBefore("ДОБАВЬ недостающее")
        val extras = prompt.substringAfter("ДОБАВЬ недостающее")
        assertTrue(required.contains("- SOFA"))
        assertTrue(required.contains("- TV_STAND"))
        assertFalse(required.contains("- ARMCHAIR"))
        assertTrue("кресло можно добавить", extras.contains("- ARMCHAIR"))
        assertFalse("второй диван добавлять нельзя", extras.contains("- SOFA"))
        assertFalse("вторую ТВ-тумбу добавлять нельзя", extras.contains("- TV_STAND"))
    }

    // ---------- Разбор ответа ----------

    @Test
    fun `parser understands fences russian words and comma numbers`() {
        val text = """
            Вот варианты:
            ```json
            {"layouts":[{"name":"Уют","description":"Описание","furniture":[
              {"type":"SOFA","x":2.5,"y":"0,6","facing":"юг"},
              {"type":"Диван","x":1,"y":1,"rotation":90},
              {"type":"coffee-table","x":2.5,"y":1.7,"facing":"SOUTH"},
              {"type":"UNICORN","x":1,"y":1,"facing":"north"},
              {"type":"RUG","x":"abc","y":1}
            ]}]}
            ```
        """.trimIndent()

        val result = AiLayoutParser.parse(text)

        assertEquals(1, result.variants.size)
        val items = result.variants.single().items
        assertEquals(3, items.size)
        assertEquals(0.6, items[0].y, 1e-9)
        assertEquals(Facing.SOUTH, items[0].facing)
        assertEquals(Facing.WEST, items[1].facing)
        assertEquals(FurnitureType.COFFEE_TABLE, items[2].type)
        assertEquals(2, result.skippedItems)
    }

    @Test
    fun `parser returns nothing for garbage`() {
        assertTrue(AiLayoutParser.parse("извините, не могу").variants.isEmpty())
        assertTrue(AiLayoutParser.parse("{\"layouts\": 5}").variants.isEmpty())
        assertTrue(AiLayoutParser.parse("").variants.isEmpty())
    }

    @Test
    fun `facing converts to the app rotation convention`() {
        assertEquals(0.0, Facing.SOUTH.rotationDegrees, 0.0)
        assertEquals(90.0, Facing.WEST.rotationDegrees, 0.0)
        assertEquals(Facing.NORTH, Facing.fromRotation(180.0))
        assertEquals(Facing.EAST, Facing.fromRotation(-90.0))
        assertEquals(Facing.SOUTH, Facing.fromRotation(359.0))
    }

    // ---------- Проверка и подгонка ----------

    @Test
    fun `item placed exactly as AI asked is kept as is`() {
        val room = livingRoom()
        val variant = AiLayoutVariant("v", "", listOf(AiPlacedItem(FurnitureType.SOFA, 2.5, 0.55, Facing.SOUTH)))

        val applied = AiLayoutApplier.apply(room, variant, emptyList())

        assertEquals(1, applied.aiExact)
        assertEquals(0, applied.aiAdjusted)
        val sofa = applied.room.furniture.single()
        assertEquals(2.5, sofa.x, 1e-9)
        assertEquals(0.55, sofa.y, 1e-9)
        assertEquals(0.0, sofa.rotation, 1e-9)
    }

    @Test
    fun `item that is a few centimetres off is nudged to a valid place`() {
        val room = livingRoom()
        // Центр y = 0.45 → задний край в стене (нужно ≥ 0.095)
        val variant = AiLayoutVariant("v", "", listOf(AiPlacedItem(FurnitureType.SOFA, 2.5, 0.45, Facing.SOUTH)))

        val applied = AiLayoutApplier.apply(room, variant, emptyList())

        assertEquals(0, applied.aiExact)
        assertEquals(1, applied.aiAdjusted)
        assertTrue(applied.room.furniture.single().y in 0.5..0.8)
        assertNoWarnings(applied.room)
    }

    @Test
    fun `overlapping item is rejected and placed by rules instead`() {
        val room = livingRoom()
        val variant = AiLayoutVariant(
            "v", "",
            listOf(
                AiPlacedItem(FurnitureType.SOFA, 2.5, 0.55, Facing.SOUTH),
                AiPlacedItem(FurnitureType.WARDROBE, 2.5, 0.7, Facing.SOUTH) // прямо на диване
            )
        )

        val applied = AiLayoutApplier.apply(room, variant, emptyList())

        assertEquals(2, applied.furnitureCount)
        assertTrue(applied.filledByRules + applied.aiAdjusted >= 1)
        assertNoWarnings(applied.room)
    }

    @Test
    fun `item outside the room is replaced by rules`() {
        val room = livingRoom()
        val variant = AiLayoutVariant("v", "", listOf(AiPlacedItem(FurnitureType.SOFA, 9.0, 9.0, Facing.SOUTH)))

        val applied = AiLayoutApplier.apply(room, variant, emptyList())

        assertEquals(1, applied.filledByRules)
        assertNoWarnings(applied.room)
    }

    @Test
    fun `missing facing defaults to looking into the room`() {
        val room = livingRoom()
        val variant = AiLayoutVariant("v", "", listOf(AiPlacedItem(FurnitureType.SOFA, 2.5, 0.55, null)))

        val sofa = AiLayoutApplier.apply(room, variant, emptyList()).room.furniture.single()

        assertEquals(0.0, sofa.rotation, 1e-9) // у северной стены — смотрит на юг, в комнату
    }

    @Test
    fun `user furniture is kept with its ids foreign-room extras are ignored and skipped items are placed`() {
        val start = AutoPlacer.place(livingRoom(), listOf(FurnitureType.SOFA, FurnitureType.TV_STAND)).room
        val ids = start.furniture.map { it.id }.toSet()
        val variant = AiLayoutVariant(
            "v", "",
            listOf(
                AiPlacedItem(FurnitureType.SOFA, 2.5, 0.55, Facing.SOUTH),
                AiPlacedItem(FurnitureType.WARDROBE, 4.5, 2.0, Facing.WEST) // шкаф — не для гостиной, добавка отклоняется
                // ТВ-тумбу ИИ «забыл»
            )
        )

        val applied = AiLayoutApplier.apply(start, variant, start.furniture, FurnitureCategory.LIVING_ROOM)

        assertEquals(ids, applied.room.furniture.map { it.id }.toSet().intersect(ids))
        assertEquals(2, applied.furnitureCount)
        assertTrue(applied.room.furniture.none { it.type == FurnitureType.WARDROBE })
        assertEquals(1, applied.filledByRules)
        assertNoWarnings(applied.room)
    }

    @Test
    fun `ai may add new items but keeps all user items and never repeats their types`() {
        val start = AutoPlacer.place(livingRoom(), listOf(FurnitureType.SOFA, FurnitureType.TV_STAND)).room
        val userIds = start.furniture.map { it.id }.toSet()
        val variant = AiLayoutVariant(
            "v", "",
            listOf(
                AiPlacedItem(FurnitureType.SOFA, 2.5, 0.55, Facing.SOUTH),
                AiPlacedItem(FurnitureType.TV_STAND, 2.5, 3.68, Facing.NORTH),
                AiPlacedItem(FurnitureType.COFFEE_TABLE, 2.5, 1.75, Facing.SOUTH), // новая добавка
                AiPlacedItem(FurnitureType.SOFA, 0.6, 2.0, Facing.EAST),          // второй диван — запрещено
                AiPlacedItem(FurnitureType.COFFEE_TABLE, 4.0, 2.0, Facing.SOUTH)  // второй столик — запрещено
            )
        )

        val applied = AiLayoutApplier.apply(start, variant, start.furniture, FurnitureCategory.LIVING_ROOM)
        val types = applied.room.furniture.map { it.type }

        assertEquals(userIds, applied.room.furniture.map { it.id }.toSet().intersect(userIds))
        assertEquals(1, types.count { it == FurnitureType.SOFA })
        assertEquals(1, types.count { it == FurnitureType.TV_STAND })
        assertEquals(1, types.count { it == FurnitureType.COFFEE_TABLE })
        assertEquals(1, applied.addedCount)
        assertNoWarnings(applied.room)
    }

    @Test
    fun `addition policy tops up chairs to a set but not past it`() {
        fun chair(i: Int) = Furniture("c$i", FurnitureType.CHAIR, "Стул", 1.0, 1.0, 0.45, 0.45)
        assertEquals(4, AiAdditionPolicy.remainingFor(FurnitureType.CHAIR, emptyList()))
        assertEquals(1, AiAdditionPolicy.remainingFor(FurnitureType.CHAIR, listOf(chair(1), chair(2), chair(3))))
        assertEquals(0, AiAdditionPolicy.remainingFor(FurnitureType.CHAIR, (1..5).map { chair(it) }))
        assertEquals(1, AiAdditionPolicy.remainingFor(FurnitureType.RUG, emptyList()))
        assertEquals(1, AiAdditionPolicy.maxAdditions(3.0))
        assertEquals(6, AiAdditionPolicy.maxAdditions(60.0))
    }

    // ---------- Пожелания: число людей и «ленивый» ответ ИИ ----------

    @Test
    fun `wishes parser finds number of people`() {
        assertEquals(6, AiWishes.parseSeats("нужна комната для 6 людей"))
        assertEquals(6, AiWishes.parseSeats("кухня на 6 человек"))
        assertEquals(6, AiWishes.parseSeats("Нужна кухня для шести человек"))
        assertEquals(5, AiWishes.parseSeats("семья из 5 человек, светлая"))
        assertEquals(4, AiWishes.parseSeats("на четверых"))
        assertNull(AiWishes.parseSeats("скандинавский стиль, светлые тона"))
        assertNull(AiWishes.parseSeats("шкаф 3 метра"))
        assertNull(AiWishes.parseSeats(""))
    }

    @Test
    fun `seats widen chair and addition limits`() {
        assertEquals(6, AiAdditionPolicy.remainingFor(FurnitureType.CHAIR, emptyList(), 6))
        assertEquals(4, AiAdditionPolicy.remainingFor(FurnitureType.CHAIR, emptyList(), 2))
        assertEquals(10, AiAdditionPolicy.remainingFor(FurnitureType.CHAIR, emptyList(), 12))
        assertTrue(AiAdditionPolicy.maxAdditions(8.0, 6) >= 8)
        assertEquals(AiAdditionPolicy.maxAdditions(8.0), AiAdditionPolicy.maxAdditions(8.0, null))
    }

    @Test
    fun `prompt makes wishes the main goal and asks for seats`() {
        val base = PolygonBuilder.createRectangle("Кухня", 4.0, 3.5, 2.7)
        val room = AutoPlacer.place(base, listOf(FurnitureType.KITCHEN_SET, FurnitureType.REFRIGERATOR)).room
        val prompt = AiLayoutPrompt.build(room, FurnitureCategory.KITCHEN, "нужна комната для 6 людей")
        assertTrue(prompt.contains("ГЛАВНОЕ ПОЖЕЛАНИЕ"))
        assertTrue(prompt.contains("Нужно 6 мест"))
        assertTrue(prompt.contains("стульев всего не больше 6"))
        assertFalse(prompt.contains("обойтись без добавок"))
    }

    @Test
    fun `lazy ai answer is topped up with dining table and six chairs`() {
        val base = PolygonBuilder.createRectangle("Кухня", 4.5, 4.0, 2.7)
        val start = AutoPlacer.place(base, listOf(FurnitureType.KITCHEN_SET, FurnitureType.REFRIGERATOR)).room
        // ИИ вернул только то, что уже есть
        val variant = AiLayoutVariant(
            "ленивый", "",
            start.furniture.map { AiPlacedItem(it.type, it.x, it.y, null) }
        )
        val applied = AiLayoutApplier.apply(start, variant, start.furniture, FurnitureCategory.KITCHEN, 6)
        assertEquals(0, applied.addedCount)

        val done = AiSetCompleter.complete(applied, start.furniture, FurnitureCategory.KITCHEN, 6)

        assertEquals(1, done.room.furniture.count { it.type == FurnitureType.DINING_TABLE_LARGE })
        assertEquals(6, AiSetCompleter.seatsIn(done))
        assertEquals(done.room.furniture.size - start.furniture.size, done.addedCount)
        assertEquals(1, done.room.furniture.count { it.type == FurnitureType.KITCHEN_SET })
        assertEquals(1, done.room.furniture.count { it.type == FurnitureType.REFRIGERATOR })
        assertNoWarnings(done.room)
    }

    @Test
    fun `completer adds the usual set without seats and never repeats user types`() {
        val start = AutoPlacer.place(livingRoom(), listOf(FurnitureType.SOFA)).room
        val variant = AiLayoutVariant("v", "", start.furniture.map { AiPlacedItem(it.type, it.x, it.y, null) })
        val applied = AiLayoutApplier.apply(start, variant, start.furniture, FurnitureCategory.LIVING_ROOM)

        val done = AiSetCompleter.complete(applied, start.furniture, FurnitureCategory.LIVING_ROOM)

        assertEquals(1, done.room.furniture.count { it.type == FurnitureType.SOFA })
        assertTrue(done.room.furniture.any { it.type == FurnitureType.TV_STAND })
        assertTrue(done.addedCount <= AiAdditionPolicy.maxAdditions(GeometryEngine.calculateArea(start)))
        assertNoWarnings(done.room)
    }

    @Test
    fun `planner warns when there is no room for all seats`() {
        val tiny = PolygonBuilder.createRectangle("Кухня", 2.6, 2.4, 2.7)
        val start = AutoPlacer.place(tiny, listOf(FurnitureType.KITCHEN_SET)).room
        val answer = """{"layouts":[{"name":"a","description":"","furniture":[{"type":"KITCHEN_SET","x":1.3,"y":0.4,"facing":"south"}]}]}"""
        val plan = runBlocking { AiLayoutPlanner(FakeService(Result.success(answer))).plan(start, FurnitureCategory.KITCHEN, "на 6 человек") }
        assertNotNull(plan.notice)
        assertTrue(plan.notice!!.contains("не хватило места"))
    }

    // ---------- Планировщик ----------

    private val goodAnswer = """
        {"layouts":[
          {"name":"Классика","description":"Диван у стены, ТВ напротив.","furniture":[
            {"type":"SOFA","x":2.5,"y":0.55,"facing":"south"},
            {"type":"COFFEE_TABLE","x":2.5,"y":1.75,"facing":"south"},
            {"type":"TV_STAND","x":2.5,"y":3.68,"facing":"north"},
            {"type":"RUG","x":2.5,"y":1.75,"facing":"south"}]},
          {"name":"У окна","description":"Диван сбоку.","furniture":[
            {"type":"SOFA","x":0.55,"y":2.0,"facing":"east"},
            {"type":"ARMCHAIR","x":4.4,"y":2.0,"facing":"west"},
            {"type":"COFFEE_TABLE","x":1.75,"y":2.0,"facing":"east"}]},
          {"name":"С ошибками","description":"Диван вросший в стену.","furniture":[
            {"type":"SOFA","x":2.5,"y":0.3,"facing":"south"},
            {"type":"BOOKCASE","x":4.7,"y":0.3,"facing":"south"}]}
        ]}
    """.trimIndent()

    @Test
    fun `planner returns validated variants for a good answer`() = runBlocking {
        val service = FakeService(Result.success(goodAnswer))
        val plan = AiLayoutPlanner(service).plan(livingRoom(), FurnitureCategory.LIVING_ROOM, "")

        assertNull(plan.notice)
        assertEquals(3, plan.variants.size)
        assertTrue(plan.variants.all { it.fromAi })
        plan.variants.forEach { assertNoWarnings(it.room) }
        assertTrue(plan.variants[0].aiExact >= 3)
        assertNotNull(service.lastPrompt)
    }

    @Test
    fun `planner falls back to rules when the service fails`() = runBlocking {
        val service = FakeService(Result.failure(java.io.IOException("нет подключения к интернету")))
        val plan = AiLayoutPlanner(service).plan(livingRoom(), FurnitureCategory.LIVING_ROOM, "")

        assertEquals(1, plan.variants.size)
        assertFalse(plan.variants.single().fromAi)
        assertTrue(plan.notice!!.contains("нет подключения к интернету"))
        assertNoWarnings(plan.variants.single().room)
    }

    @Test
    fun `planner falls back to rules when the answer is garbage`() = runBlocking {
        val plan = AiLayoutPlanner(FakeService(Result.success("Конечно! Вот ваша комната."))).plan(
            livingRoom(), FurnitureCategory.BEDROOM, ""
        )

        assertFalse(plan.variants.single().fromAi)
        assertTrue(plan.notice!!.contains("неожиданном формате"))
        assertTrue(plan.variants.single().room.furniture.any { it.type == FurnitureType.DOUBLE_BED })
    }

    @Test
    fun `planner rearranges the user furniture and keeps the whole set`() = runBlocking {
        val start = AutoPlacer.place(livingRoom(), listOf(FurnitureType.SOFA, FurnitureType.COFFEE_TABLE, FurnitureType.TV_STAND)).room
        val plan = AiLayoutPlanner(FakeService(Result.success(goodAnswer))).plan(start, FurnitureCategory.LIVING_ROOM, "")

        assertTrue(plan.variants.isNotEmpty())
        plan.variants.forEach { variant ->
            val types = variant.room.furniture.map { it.type }
            // все предметы пользователя на месте, каждый ровно один раз
            start.furniture.forEach { assertEquals(1, types.count { type -> type == it.type }) }
            // ИИ мог добавить только новое (ковёр), без повторов
            assertEquals(types.size, types.toSet().size)
            assertTrue(variant.room.furniture.size - start.furniture.size == variant.addedCount)
            assertNoWarnings(variant.room)
        }
    }

    // ---------- Gemini ----------

    @Test
    fun `gemini response text is extracted`() {
        val body = """{"candidates":[{"content":{"parts":[{"text":"{\"layouts\":"},{"text":"[]}"}]}}]}"""
        assertEquals("{\"layouts\":[]}", GeminiResponse.extractText(body))
        assertNull(GeminiResponse.extractText("""{"candidates":[]}"""))
        assertNull(GeminiResponse.extractText("не json"))
    }

    @Test
    fun `gemini errors are explained`() {
        val keyError = """{"error":{"code":400,"message":"API key not valid. Please pass a valid API key."}}"""
        assertEquals("неверный ключ API", GeminiResponse.friendlyError(400, keyError))
        assertTrue(GeminiResponse.friendlyError(429, "").contains("лимит"))
        assertTrue(GeminiResponse.friendlyError(404, "").contains("модель"))
        assertEquals("PROHIBITED_CONTENT", GeminiResponse.blockReason("""{"promptFeedback":{"blockReason":"PROHIBITED_CONTENT"}}"""))
    }

    @Test
    fun `gemini request asks for json and carries the prompt`() {
        val body = GeminiResponse.buildRequestBody("привет \"мир\"\nстрока")
        assertTrue(body.contains("\"responseMimeType\":\"application/json\""))
        assertTrue(body.contains("привет \\\"мир\\\"\\nстрока"))
    }

    @Test
    fun `dominant category and furniture summary come from user furniture`() {
        val base = PolygonBuilder.createRectangle("Комната", 5.0, 4.0, 2.7)
        fun f(id: String, type: FurnitureType) = Furniture(id, type, type.displayName, 1.0, 1.0, 1.0, 1.0)
        val room = base.copy(
            furniture = listOf(
                f("a", FurnitureType.SOFA), f("b", FurnitureType.TV_STAND),
                f("c", FurnitureType.CHAIR), f("d", FurnitureType.CHAIR), f("e", FurnitureType.RUG)
            )
        )
        assertEquals(FurnitureCategory.LIVING_ROOM, AiLayoutPrompt.dominantCategory(room.copy(furniture = room.furniture.take(2))))
        assertEquals(null, AiLayoutPrompt.dominantCategory(base))
        val summary = AiLayoutPrompt.furnitureSummary(room)
        assertTrue(summary, summary.contains("Диван") && summary.contains("Стул ×2"))
        assertTrue(AiLayoutPrompt.build(room, FurnitureCategory.LIVING_ROOM, "").contains("Он выбрал их сам"))
    }

    // ---------- Скорость: «Быстро» / «Лучше» ----------

    @Test
    fun `fast mode tries the fast model first and better mode the strong ones`() {
        val configured = "gemini-3.5-flash, gemini-3.5-flash-lite"
        val fast = "gemini-3.5-flash-lite"
        assertEquals(listOf("gemini-3.5-flash-lite", "gemini-3.5-flash"), AiSpeed.FAST.modelsFor(configured, fast))
        assertEquals(listOf("gemini-3.5-flash", "gemini-3.5-flash-lite"), AiSpeed.BETTER.modelsFor(configured, fast))
        // Если быстрая модель не задана, работает основной список
        assertEquals(listOf("a", "b"), AiSpeed.FAST.modelsFor("a,b", ""))
        // Если не задан основной список, остаётся только быстрая
        assertEquals(listOf("lite"), AiSpeed.BETTER.modelsFor("", "lite"))
    }

    @Test
    fun `fast mode waits less and asks for fewer variants`() {
        assertTrue(AiSpeed.FAST.readTimeoutMs < AiSpeed.BETTER.readTimeoutMs)
        assertTrue(AiSpeed.FAST.variants < AiSpeed.BETTER.variants)
    }

    @Test
    fun `planner passes the chosen speed to the service and the prompt asks for matching variants count`() {
        val service = FakeService(Result.success(goodAnswer))
        runBlocking { AiLayoutPlanner(service).plan(livingRoom(), FurnitureCategory.LIVING_ROOM, "", AiSpeed.FAST) }
        assertEquals(AiSpeed.FAST, service.lastSpeed)
        assertTrue(service.lastPrompt!!.contains("Ровно 2 варианта"))

        runBlocking { AiLayoutPlanner(service).plan(livingRoom(), FurnitureCategory.LIVING_ROOM, "") }
        assertEquals(AiSpeed.BETTER, service.lastSpeed)
        assertTrue(service.lastPrompt!!.contains("Ровно 3 варианта"))
    }
}
