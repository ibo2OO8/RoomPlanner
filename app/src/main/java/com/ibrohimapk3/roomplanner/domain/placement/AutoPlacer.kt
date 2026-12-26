package com.ibrohimapk3.roomplanner.domain.placement

import com.ibrohimapk3.roomplanner.core.geometry.GeometryMath
import com.ibrohimapk3.roomplanner.core.geometry.Point2D
import com.ibrohimapk3.roomplanner.domain.geometry.ConstraintChecker
import com.ibrohimapk3.roomplanner.domain.geometry.GeometryEngine
import com.ibrohimapk3.roomplanner.domain.model.ArchitecturalElement
import com.ibrohimapk3.roomplanner.domain.model.ArchitecturalElementType
import com.ibrohimapk3.roomplanner.domain.model.Furniture
import com.ibrohimapk3.roomplanner.domain.model.FurnitureCatalog
import com.ibrohimapk3.roomplanner.domain.model.FurnitureCatalogItem
import com.ibrohimapk3.roomplanner.domain.model.FurnitureCategory
import com.ibrohimapk3.roomplanner.domain.model.FurnitureType
import com.ibrohimapk3.roomplanner.domain.model.Room
import java.util.UUID
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round
import kotlin.math.sin

/**
 * Результат автоматической расстановки.
 *
 * @property room комната с добавленной мебелью (если ничего не поместилось — исходная комната);
 * @property placed мебель, которая была добавлена;
 * @property unplaced типы мебели, для которых не нашлось подходящего места.
 */
data class AutoPlacementResult(
    val room: Room,
    val placed: List<Furniture>,
    val unplaced: List<FurnitureType>
)

/**
 * Автоматическая расстановка мебели без ИИ: перебор вариантов + простые правила.
 *
 * Как это работает:
 * 1. Для каждого предмета строятся варианты положения (у стены, рядом с «якорем» вроде дивана
 *    или кровати, в центре комнаты).
 * 2. Каждый вариант проверяет [ConstraintChecker]: если есть хоть одно предупреждение
 *    про этот предмет — вариант отбрасывается.
 * 3. Из оставшихся выбирается вариант с лучшей оценкой по правилам ([Profile]).
 *
 * Соглашение о повороте: «перед» предмета — локальная ось +Y (при rotation = 0 предмет смотрит вниз по Y,
 * его «спинка» — сверху). Так же нарисованы подушки кровати и спинка дивана в [RoomCanvasRenderer].
 */
object AutoPlacer {

    private const val WALL_GAP = 0.02
    private const val STEP = 0.25
    private const val FRONT_CLEARANCE = 0.6
    private const val CENTER_MARGIN = 0.6
    private const val TABLE_GAP = 0.45
    private const val SIDE_GAP = 0.05
    private const val ANCHOR_BONUS = 5.0

    /** Правила для одного типа мебели. */
    private data class Profile(
        val wall: Boolean = false,
        val center: Boolean = false,
        val corner: Boolean = false,
        val centeredOnWall: Boolean = false,
        val longWall: Boolean = false,
        val facing: FurnitureType? = null,
        val near: FurnitureType? = null,
        val nearWindow: Boolean = false
    )

    private val profiles: Map<FurnitureType, Profile> = mapOf(
        FurnitureType.SOFA to Profile(wall = true, centeredOnWall = true, longWall = true, facing = FurnitureType.TV_STAND),
        FurnitureType.ARMCHAIR to Profile(wall = true, corner = true),
        FurnitureType.COFFEE_TABLE to Profile(center = true),
        FurnitureType.TV to Profile(wall = true, facing = FurnitureType.SOFA),
        FurnitureType.TV_STAND to Profile(wall = true, centeredOnWall = true, longWall = true, facing = FurnitureType.SOFA),
        FurnitureType.BOOKCASE to Profile(wall = true, corner = true),
        FurnitureType.SHELVES to Profile(wall = true),
        FurnitureType.SINGLE_BED to Profile(wall = true, corner = true, longWall = true),
        FurnitureType.DOUBLE_BED to Profile(wall = true, centeredOnWall = true, longWall = true),
        FurnitureType.WARDROBE to Profile(wall = true, corner = true, longWall = true),
        FurnitureType.NIGHTSTAND to Profile(wall = true, corner = true),
        FurnitureType.DRESSER to Profile(wall = true, centeredOnWall = true),
        FurnitureType.DESK to Profile(wall = true, nearWindow = true),
        FurnitureType.KITCHEN_SET to Profile(wall = true, corner = true, longWall = true),
        FurnitureType.REFRIGERATOR to Profile(wall = true, corner = true, near = FurnitureType.KITCHEN_SET),
        FurnitureType.DINING_TABLE to Profile(center = true),
        FurnitureType.CHAIR to Profile(wall = true),
        FurnitureType.BAR_COUNTER to Profile(wall = true),
        FurnitureType.RUG to Profile(center = true),
        FurnitureType.PLANT to Profile(wall = true, corner = true),
        FurnitureType.DECOR to Profile(wall = true, corner = true),
        FurnitureType.CUSTOM_ITEM to Profile(wall = true),
        // Гостиная
        FurnitureType.CORNER_SOFA to Profile(wall = true, corner = true, longWall = true, facing = FurnitureType.TV_STAND),
        FurnitureType.FIREPLACE to Profile(wall = true, centeredOnWall = true),
        FurnitureType.SIDE_TABLE to Profile(wall = true, near = FurnitureType.SOFA),
        FurnitureType.DISPLAY_CABINET to Profile(wall = true, corner = true),
        // Спальня
        FurnitureType.SLIDING_WARDROBE to Profile(wall = true, corner = true, longWall = true),
        FurnitureType.DRESSING_TABLE to Profile(wall = true, nearWindow = true),
        FurnitureType.CRIB to Profile(wall = true, corner = true),
        FurnitureType.OFFICE_CHAIR to Profile(center = true, near = FurnitureType.DESK),
        // Кухня
        FurnitureType.DINING_TABLE_LARGE to Profile(center = true),
        FurnitureType.ROUND_TABLE to Profile(center = true),
        FurnitureType.BAR_STOOL to Profile(wall = true, near = FurnitureType.BAR_COUNTER),
        FurnitureType.STOVE to Profile(wall = true, near = FurnitureType.SINK),
        FurnitureType.SINK to Profile(wall = true, corner = true),
        FurnitureType.DISHWASHER to Profile(wall = true, near = FurnitureType.SINK),
        FurnitureType.HOOD to Profile(wall = true, near = FurnitureType.STOVE),
        FurnitureType.BASE_CABINET to Profile(wall = true, corner = true),
        FurnitureType.CORNER_CABINET to Profile(wall = true, corner = true),
        FurnitureType.WALL_CABINET to Profile(wall = true, corner = true),
        FurnitureType.PANTRY to Profile(wall = true, corner = true),
        FurnitureType.KITCHEN_ISLAND to Profile(center = true),
        // Ванная
        FurnitureType.BATHTUB to Profile(wall = true, corner = true, longWall = true),
        FurnitureType.SHOWER to Profile(wall = true, corner = true),
        FurnitureType.TOILET to Profile(wall = true, corner = true),
        FurnitureType.WASHBASIN to Profile(wall = true, centeredOnWall = true),
        FurnitureType.WASHING_MACHINE to Profile(wall = true, corner = true),
        FurnitureType.BATH_CABINET to Profile(wall = true, corner = true),
        // Прихожая
        FurnitureType.SHOE_RACK to Profile(wall = true, corner = true),
        FurnitureType.COAT_RACK to Profile(wall = true, corner = true),
        FurnitureType.BENCH to Profile(wall = true),
        FurnitureType.MIRROR to Profile(wall = true, centeredOnWall = true),
        FurnitureType.CONSOLE to Profile(wall = true, centeredOnWall = true),
        FurnitureType.HALL_WARDROBE to Profile(wall = true, corner = true, longWall = true),
        // Другое
        FurnitureType.POUF to Profile(center = true, near = FurnitureType.SOFA),
        // Гостиная и спальня
        FurnitureType.RECLINER to Profile(wall = true, facing = FurnitureType.TV_STAND),
        FurnitureType.PIANO to Profile(wall = true, centeredOnWall = true),
        FurnitureType.AQUARIUM to Profile(wall = true, centeredOnWall = true),
        FurnitureType.DAYBED to Profile(wall = true, longWall = true),
        FurnitureType.CHEST to Profile(wall = true),
        FurnitureType.TALL_DRESSER to Profile(wall = true, corner = true),
        // Кухня и столовая
        FurnitureType.KITCHEN_NOOK to Profile(wall = true, corner = true),
        FurnitureType.FRIDGE_LARGE to Profile(wall = true, corner = true),
        FurnitureType.OVEN_TOWER to Profile(wall = true, corner = true),
        FurnitureType.TROLLEY to Profile(wall = true),
        FurnitureType.SIDEBOARD to Profile(wall = true, centeredOnWall = true),
        FurnitureType.CHINA_CABINET to Profile(wall = true, corner = true),
        FurnitureType.DINING_BENCH to Profile(wall = true),
        FurnitureType.WINE_RACK to Profile(wall = true, corner = true),
        FurnitureType.TEA_TROLLEY to Profile(wall = true),
        FurnitureType.HIGH_CHAIR to Profile(center = true, near = FurnitureType.DINING_TABLE),
        // Детская
        FurnitureType.CRIB to Profile(wall = true, corner = true),
        FurnitureType.KIDS_BED to Profile(wall = true, corner = true, longWall = true),
        FurnitureType.BUNK_BED to Profile(wall = true, corner = true, longWall = true),
        FurnitureType.KIDS_DESK to Profile(wall = true, nearWindow = true),
        FurnitureType.TOY_BOX to Profile(wall = true),
        FurnitureType.TOY_SHELF to Profile(wall = true),
        FurnitureType.PLAY_TENT to Profile(wall = true, corner = true),
        FurnitureType.CHANGING_TABLE to Profile(wall = true),
        FurnitureType.KIDS_WARDROBE to Profile(wall = true, corner = true),
        // Кабинет
        FurnitureType.OFFICE_DESK to Profile(wall = true, nearWindow = true),
        FurnitureType.CORNER_DESK to Profile(wall = true, corner = true, nearWindow = true),
        FurnitureType.STANDING_DESK to Profile(wall = true, nearWindow = true),
        FurnitureType.FILING_CABINET to Profile(wall = true, corner = true),
        FurnitureType.PRINTER_STAND to Profile(wall = true),
        FurnitureType.MEETING_TABLE to Profile(center = true),
        FurnitureType.WHITEBOARD to Profile(wall = true, centeredOnWall = true),
        // Ванная и прихожая
        FurnitureType.BIDET to Profile(wall = true, near = FurnitureType.TOILET),
        FurnitureType.DOUBLE_SINK to Profile(wall = true, centeredOnWall = true),
        FurnitureType.CORNER_BATH to Profile(wall = true, corner = true),
        FurnitureType.TOWEL_WARMER to Profile(wall = true),
        FurnitureType.LAUNDRY_BASKET to Profile(wall = true, corner = true),
        FurnitureType.COAT_STAND to Profile(wall = true, corner = true),
        FurnitureType.SHOE_BENCH to Profile(wall = true),
        FurnitureType.UMBRELLA_STAND to Profile(wall = true, corner = true),
        // Гардеробная
        FurnitureType.CLOTHES_RAIL to Profile(wall = true, longWall = true),
        FurnitureType.WARDROBE_SHELVES to Profile(wall = true, corner = true),
        FurnitureType.SHOE_SHELF to Profile(wall = true, corner = true),
        FurnitureType.DRAWER_ISLAND to Profile(center = true),
        FurnitureType.IRONING_BOARD to Profile(wall = true),
        // Балкон
        FurnitureType.LOUNGER to Profile(wall = true, longWall = true),
        FurnitureType.FOLDING_TABLE to Profile(wall = true),
        FurnitureType.FOLDING_CHAIR to Profile(wall = true, near = FurnitureType.FOLDING_TABLE),
        FurnitureType.FLOWER_STAND to Profile(wall = true, corner = true),
        FurnitureType.STORAGE_BOX to Profile(wall = true, corner = true),
        FurnitureType.CLOTHES_DRYER to Profile(wall = true),
        FurnitureType.HAMMOCK_CHAIR to Profile(wall = true, corner = true),
        FurnitureType.FLOOR_LAMP to Profile(wall = true, corner = true)
    )

    /** Порядок расстановки: сначала крупное и «главное», затем то, что привязано к нему. */
    private val placementOrder: List<FurnitureType> = listOf(
        FurnitureType.DOUBLE_BED, FurnitureType.SINGLE_BED, FurnitureType.SOFA,
        FurnitureType.KITCHEN_SET, FurnitureType.WARDROBE, FurnitureType.REFRIGERATOR,
        FurnitureType.BOOKCASE, FurnitureType.TV_STAND, FurnitureType.DESK,
        FurnitureType.DINING_TABLE, FurnitureType.DRESSER, FurnitureType.BAR_COUNTER,
        FurnitureType.SHELVES, FurnitureType.TV, FurnitureType.COFFEE_TABLE,
        FurnitureType.ARMCHAIR, FurnitureType.NIGHTSTAND, FurnitureType.CHAIR,
        FurnitureType.PLANT, FurnitureType.DECOR, FurnitureType.RUG, FurnitureType.CUSTOM_ITEM
    ).let { base ->
        // новые предметы: сначала крупные и «главные», мелочь в конце
        base + listOf(
            FurnitureType.CORNER_SOFA, FurnitureType.SLIDING_WARDROBE, FurnitureType.HALL_WARDROBE,
            FurnitureType.BATHTUB, FurnitureType.SHOWER, FurnitureType.KITCHEN_ISLAND,
            FurnitureType.DINING_TABLE_LARGE, FurnitureType.ROUND_TABLE, FurnitureType.FIREPLACE,
            FurnitureType.DISPLAY_CABINET, FurnitureType.PANTRY, FurnitureType.CORNER_CABINET,
            FurnitureType.SINK, FurnitureType.STOVE, FurnitureType.DISHWASHER, FurnitureType.BASE_CABINET,
            FurnitureType.WALL_CABINET, FurnitureType.HOOD, FurnitureType.WASHING_MACHINE,
            FurnitureType.TOILET, FurnitureType.WASHBASIN, FurnitureType.BATH_CABINET,
            FurnitureType.COAT_RACK, FurnitureType.SHOE_RACK, FurnitureType.CONSOLE, FurnitureType.MIRROR,
            FurnitureType.BENCH, FurnitureType.DRESSING_TABLE, FurnitureType.CRIB, FurnitureType.SIDE_TABLE,
            FurnitureType.OFFICE_CHAIR, FurnitureType.BAR_STOOL, FurnitureType.POUF, FurnitureType.FLOOR_LAMP
        )
    }

    private data class WallInfo(
        val start: Point2D,
        val length: Double,
        val tangent: Point2D,
        val inward: Point2D
    )

    private data class WallPosition(
        val length: Double,
        val s: Double,
        val lo: Double,
        val hi: Double
    )

    private data class Candidate(
        val x: Double,
        val y: Double,
        val rotation: Double,
        val bonus: Double = 0.0,
        val wall: WallPosition? = null,
        val isCenter: Boolean = false
    )

    private class Context(val room: Room, val polygon: List<Point2D>) {
        val walls: List<WallInfo> = buildWalls(room, polygon)
        val centroid: Point2D = centroidOf(polygon)
        val doors: List<ArchitecturalElement> =
            room.architecturalElements.filter { it.type == ArchitecturalElementType.DOOR }
        val windows: List<ArchitecturalElement> =
            room.architecturalElements.filter { it.type == ArchitecturalElementType.WINDOW }

        /** Углы всех «твёрдых» объектов, которые нельзя пересекать (мебель без ковров, колонны, перегородки). */
        val solids: List<List<Point2D>> = buildList {
            room.furniture.filter { it.type != FurnitureType.RUG }.forEach {
                add(GeometryMath.obbCorners(it.x, it.y, it.width, it.depth, it.rotation))
            }
            room.architecturalElements.filter {
                it.type == ArchitecturalElementType.COLUMN ||
                    it.type == ArchitecturalElementType.OBSTACLE ||
                    it.type == ArchitecturalElementType.PARTITION ||
                    it.type == ArchitecturalElementType.INNER_WALL
            }.forEach {
                add(GeometryMath.obbCorners(it.x, it.y, it.width, it.depth, it.rotation))
            }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Публичный API
    // ---------------------------------------------------------------------------------------------

    /**
     * Набор мебели «по умолчанию» для категории с учётом площади комнаты.
     * Телевизор в набор не входит: он стоит на ТВ-тумбе, а пересечение двух предметов
     * [ConstraintChecker] считает ошибкой.
     */
    fun suggestedSet(category: FurnitureCategory, areaSqMeters: Double): List<FurnitureType> =
        buildList {
            when (category) {
                FurnitureCategory.LIVING_ROOM -> {
                    add(FurnitureType.SOFA)
                    add(FurnitureType.TV_STAND)
                    if (areaSqMeters >= 10.0) add(FurnitureType.COFFEE_TABLE)
                    if (areaSqMeters >= 12.0) {
                        add(FurnitureType.BOOKCASE)
                        add(FurnitureType.RUG)
                    }
                    if (areaSqMeters >= 14.0) add(FurnitureType.ARMCHAIR)
                    if (areaSqMeters >= 16.0) add(FurnitureType.PLANT)
                }

                FurnitureCategory.BEDROOM -> {
                    if (areaSqMeters >= 9.0) {
                        add(FurnitureType.DOUBLE_BED)
                        add(FurnitureType.NIGHTSTAND)
                        add(FurnitureType.NIGHTSTAND)
                    } else {
                        add(FurnitureType.SINGLE_BED)
                        add(FurnitureType.NIGHTSTAND)
                    }
                    if (areaSqMeters >= 6.0) add(FurnitureType.WARDROBE)
                    if (areaSqMeters >= 12.0) {
                        add(FurnitureType.DRESSER)
                        add(FurnitureType.RUG)
                    }
                    if (areaSqMeters >= 14.0) add(FurnitureType.DESK)
                }

                FurnitureCategory.KITCHEN -> {
                    add(FurnitureType.KITCHEN_SET)
                    add(FurnitureType.REFRIGERATOR)
                    if (areaSqMeters >= 12.0) {
                        add(FurnitureType.DINING_TABLE)
                        repeat(4) { add(FurnitureType.CHAIR) }
                    } else if (areaSqMeters >= 7.0) {
                        add(FurnitureType.DINING_TABLE)
                        repeat(2) { add(FurnitureType.CHAIR) }
                    }
                }

                FurnitureCategory.BATHROOM -> {
                    if (areaSqMeters >= 4.5) add(FurnitureType.BATHTUB) else add(FurnitureType.SHOWER)
                    add(FurnitureType.TOILET)
                    add(FurnitureType.WASHBASIN)
                    if (areaSqMeters >= 4.0) add(FurnitureType.WASHING_MACHINE)
                }

                FurnitureCategory.HALLWAY -> {
                    add(FurnitureType.SHOE_RACK)
                    add(FurnitureType.COAT_RACK)
                    if (areaSqMeters >= 4.0) add(FurnitureType.MIRROR)
                    if (areaSqMeters >= 5.0) add(FurnitureType.BENCH)
                    if (areaSqMeters >= 7.0) add(FurnitureType.HALL_WARDROBE)
                }

                FurnitureCategory.DINING_ROOM -> {
                    if (areaSqMeters >= 14.0) {
                        add(FurnitureType.DINING_TABLE_LARGE)
                        repeat(6) { add(FurnitureType.CHAIR) }
                    } else {
                        add(FurnitureType.DINING_TABLE)
                        repeat(if (areaSqMeters >= 9.0) 4 else 2) { add(FurnitureType.CHAIR) }
                    }
                    if (areaSqMeters >= 10.0) add(FurnitureType.SIDEBOARD)
                    if (areaSqMeters >= 14.0) add(FurnitureType.CHINA_CABINET)
                    if (areaSqMeters >= 16.0) add(FurnitureType.WINE_RACK)
                }

                FurnitureCategory.KIDS_ROOM -> {
                    add(FurnitureType.KIDS_BED)
                    add(FurnitureType.KIDS_WARDROBE)
                    if (areaSqMeters >= 7.0) {
                        add(FurnitureType.KIDS_DESK)
                        add(FurnitureType.OFFICE_CHAIR)
                    }
                    if (areaSqMeters >= 8.0) add(FurnitureType.TOY_SHELF)
                    if (areaSqMeters >= 10.0) {
                        add(FurnitureType.TOY_BOX)
                        add(FurnitureType.RUG)
                    }
                    if (areaSqMeters >= 12.0) add(FurnitureType.BOOKCASE)
                }

                FurnitureCategory.OFFICE -> {
                    add(FurnitureType.OFFICE_DESK)
                    add(FurnitureType.OFFICE_CHAIR)
                    if (areaSqMeters >= 6.0) add(FurnitureType.FILING_CABINET)
                    if (areaSqMeters >= 8.0) add(FurnitureType.BOOKCASE)
                    if (areaSqMeters >= 10.0) add(FurnitureType.PLANT)
                    if (areaSqMeters >= 12.0) add(FurnitureType.PRINTER_STAND)
                    if (areaSqMeters >= 14.0) add(FurnitureType.SOFA)
                }

                FurnitureCategory.DRESSING_ROOM -> {
                    add(FurnitureType.WARDROBE_SHELVES)
                    add(FurnitureType.CLOTHES_RAIL)
                    if (areaSqMeters >= 3.0) add(FurnitureType.SHOE_SHELF)
                    if (areaSqMeters >= 4.0) add(FurnitureType.MIRROR)
                    if (areaSqMeters >= 6.0) add(FurnitureType.DRAWER_ISLAND)
                }

                FurnitureCategory.BALCONY -> {
                    add(FurnitureType.FOLDING_TABLE)
                    repeat(2) { add(FurnitureType.FOLDING_CHAIR) }
                    if (areaSqMeters >= 3.0) add(FurnitureType.FLOWER_STAND)
                    if (areaSqMeters >= 4.0) add(FurnitureType.STORAGE_BOX)
                    if (areaSqMeters >= 5.0) add(FurnitureType.LOUNGER)
                }

                FurnitureCategory.OTHER -> Unit
            }
        }

    /**
     * Расставляет набор мебели для категории. То, что уже стоит в комнате, не дублируется
     * и считается препятствием для новых предметов.
     */
    fun arrange(room: Room, category: FurnitureCategory): AutoPlacementResult {
        val wanted = suggestedSet(category, GeometryEngine.calculateArea(room))
        val left = room.furniture.groupingBy { it.type }.eachCount().toMutableMap()
        val missing = mutableListOf<FurnitureType>()
        for (type in wanted) {
            val have = left[type] ?: 0
            if (have > 0) left[type] = have - 1 else missing += type
        }
        return place(room, missing)
    }

    /**
     * Можно ли поставить [item] в [room]: предмет целиком внутри контура и [ConstraintChecker]
     * не сообщает о нём ни ошибок, ни предупреждений. Используется и для проверки раскладок от ИИ.
     */
    fun fits(room: Room, item: Furniture): Boolean {
        val polygon = GeometryEngine.toPoints(room.vertices)
        val corners = GeometryMath.obbCorners(item.x, item.y, item.width, item.depth, item.rotation)
        if (corners.any { !GeometryMath.pointInPolygon(it, polygon) }) return false
        return isValid(room, item)
    }

    /** Расставляет произвольный список мебели. Порядок в [requested] не важен. */
    fun place(room: Room, requested: List<FurnitureType>): AutoPlacementResult =
        run(room, requested.map { FurnitureCatalog.find(it) to null })

    /**
     * Расставляет уже существующие предметы: сохраняются их id, размеры, цвет и имя,
     * меняются только положение и поворот. Нужен, чтобы «переставить мебель пользователя».
     */
    fun placeExisting(room: Room, items: List<Furniture>): AutoPlacementResult =
        run(room, items.map { it.toCatalogItem() to it.id })

    private fun run(room: Room, entries: List<Pair<FurnitureCatalogItem, String?>>): AutoPlacementResult {
        val polygon = GeometryEngine.toPoints(room.vertices)
        if (polygon.size < 3) return AutoPlacementResult(room, emptyList(), entries.map { it.first.type })

        var current = room
        val placed = mutableListOf<Furniture>()
        val unplaced = mutableListOf<FurnitureType>()
        val ordered = entries.sortedBy { placementOrder.indexOf(it.first.type).let { i -> if (i < 0) Int.MAX_VALUE else i } }
        for ((catalog, forcedId) in ordered) {
            val item = chooseBest(current, polygon, catalog, forcedId)
            if (item == null) {
                unplaced += catalog.type
            } else {
                current = current.copy(furniture = current.furniture + item)
                placed += item
            }
        }
        return AutoPlacementResult(current, placed, unplaced)
    }

    private fun Furniture.toCatalogItem() = FurnitureCatalogItem(
        type = type,
        defaultName = name,
        defaultWidth = width,
        defaultDepth = depth,
        defaultHeight = itemHeight,
        defaultElevation = elevation,
        defaultColorHex = colorHex
    )

    // ---------------------------------------------------------------------------------------------
    // Выбор лучшего варианта
    // ---------------------------------------------------------------------------------------------

    private fun chooseBest(
        room: Room,
        polygon: List<Point2D>,
        catalog: FurnitureCatalogItem,
        forcedId: String?
    ): Furniture? {
        val profile = profiles.getValue(catalog.type)
        val ctx = Context(room, polygon)

        val candidates = ArrayList<Candidate>()
        candidates += anchorCandidates(room, catalog)
        if (profile.wall) candidates += wallCandidates(ctx, catalog)
        if (profile.center) candidates += centerCandidates(ctx, catalog)

        var best: Furniture? = null
        var bestScore = Double.NEGATIVE_INFINITY
        for (candidate in candidates) {
            val item = toFurniture(catalog, candidate, forcedId)
            val corners = GeometryMath.obbCorners(item.x, item.y, item.width, item.depth, item.rotation)
            if (corners.any { !GeometryMath.pointInPolygon(it, polygon) }) continue
            if (!isValid(room, item)) continue
            val score = score(ctx, item, candidate, profile)
            if (score > bestScore + 1e-9) {
                best = item
                bestScore = score
            }
        }
        return best
    }

    /** Вариант допустим, если [ConstraintChecker] не сообщает об этом предмете ни ошибок, ни предупреждений. */
    private fun isValid(room: Room, item: Furniture): Boolean {
        val test = room.copy(furniture = room.furniture + item)
        return ConstraintChecker.validateRoom(test).none { item.id in it.affectedIds }
    }

    private fun score(ctx: Context, item: Furniture, candidate: Candidate, profile: Profile): Double {
        var total = candidate.bonus
        val itemCenter = Point2D(item.x, item.y)

        candidate.wall?.let { wall ->
            if (profile.corner) {
                val distToEnd = min(wall.s - wall.lo, wall.hi - wall.s)
                total += max(0.0, 2.0 - distToEnd)
            }
            if (profile.centeredOnWall) {
                total += max(0.0, 2.0 - abs(wall.s - wall.length / 2.0))
            }
            if (profile.longWall) {
                total += min(wall.length, 6.0) * 0.3
            }
        }

        if (candidate.isCenter) {
            total -= GeometryMath.distance(itemCenter, ctx.centroid)
            val inflated = GeometryMath.obbCorners(
                item.x, item.y,
                item.width + 2 * CENTER_MARGIN, item.depth + 2 * CENTER_MARGIN,
                item.rotation
            )
            if (isFree(ctx, inflated)) total += 2.0
        }

        // Свободное место перед предметом у стены (чтобы к нему можно было подойти).
        // Для предметов, привязанных к «якорю», это не проверяем: они нарочно смотрят на него.
        if (candidate.wall != null) {
            val f = forward(item.rotation)
            val frontCenter = Point2D(
                item.x + f.x * (item.depth / 2.0 + FRONT_CLEARANCE / 2.0),
                item.y + f.y * (item.depth / 2.0 + FRONT_CLEARANCE / 2.0)
            )
            val front = GeometryMath.obbCorners(frontCenter.x, frontCenter.y, item.width, FRONT_CLEARANCE, item.rotation)
            total += if (isFree(ctx, front)) 1.0 else -1.5
        }

        // Смотреть на нужный предмет (диван — на ТВ-тумбу и наоборот)
        profile.facing?.let { target ->
            val facing = ctx.room.furniture
                .filter { it.type == target }
                .maxOfOrNull { other ->
                    val d = GeometryMath.distance(itemCenter, Point2D(other.x, other.y))
                    if (d < GeometryMath.EPSILON) 0.0
                    else {
                        val f = forward(item.rotation)
                        ((other.x - item.x) * f.x + (other.y - item.y) * f.y) / d
                    }
                }
            if (facing != null) total += facing * 2.0
        }

        // Стоять вплотную к «напарнику» (холодильник рядом с кухонным гарнитуром)
        profile.near?.let { target ->
            val adjacent = ctx.room.furniture.any {
                it.type == target &&
                    GeometryMath.distance(itemCenter, Point2D(it.x, it.y)) <=
                    (it.width + item.width) / 2.0 + 0.3
            }
            if (adjacent) total += 3.0
        }

        // Рабочий стол — ближе к окну
        if (profile.nearWindow && ctx.windows.isNotEmpty()) {
            val dist = ctx.windows.minOf { GeometryMath.distance(itemCenter, Point2D(it.x, it.y)) }
            total += max(0.0, 2.0 - dist)
        }

        // Не загораживать вход
        ctx.doors.forEach { door ->
            if (GeometryMath.distance(itemCenter, Point2D(door.x, door.y)) < 1.0) total -= 2.0
        }

        return total
    }

    /** Область целиком внутри комнаты и не пересекается с твёрдыми объектами. */
    private fun isFree(ctx: Context, corners: List<Point2D>): Boolean {
        if (corners.any { !GeometryMath.pointInPolygon(it, ctx.polygon) }) return false
        return ctx.solids.none { GeometryMath.polygonsOverlapSAT(corners, it) }
    }

    // ---------------------------------------------------------------------------------------------
    // Генерация вариантов
    // ---------------------------------------------------------------------------------------------

    /** Варианты «относительно уже стоящей мебели»: столик перед диваном, тумбочки у кровати и т. д. */
    private fun anchorCandidates(room: Room, item: FurnitureCatalogItem): List<Candidate> {
        val w = item.defaultWidth
        val d = item.defaultDepth
        return when (item.type) {
            FurnitureType.COFFEE_TABLE -> room.furniture.filter { it.type == FurnitureType.SOFA }.map { sofa ->
                val f = forward(sofa.rotation)
                val dist = sofa.depth / 2.0 + TABLE_GAP + d / 2.0
                Candidate(sofa.x + f.x * dist, sofa.y + f.y * dist, sofa.rotation, ANCHOR_BONUS)
            }

            FurnitureType.ARMCHAIR -> {
                val besideTable = room.furniture.filter { it.type == FurnitureType.COFFEE_TABLE }.flatMap { table ->
                    val r = right(table.rotation)
                    val dist = table.width / 2.0 + TABLE_GAP + d / 2.0
                    listOf(1.0, -1.0).map { sign ->
                        // Кресло стоит сбоку от столика и смотрит на него
                        val facing = Point2D(-r.x * sign, -r.y * sign)
                        Candidate(
                            table.x + r.x * sign * dist,
                            table.y + r.y * sign * dist,
                            rotationFromFacing(facing),
                            ANCHOR_BONUS
                        )
                    }
                }
                val besideSofa = room.furniture.filter { it.type == FurnitureType.SOFA }.flatMap { sofa ->
                    val r = right(sofa.rotation)
                    val dist = sofa.width / 2.0 + w / 2.0 + 0.15
                    listOf(1.0, -1.0).map { sign ->
                        Candidate(sofa.x + r.x * sign * dist, sofa.y + r.y * sign * dist, sofa.rotation, ANCHOR_BONUS - 1.0)
                    }
                }
                besideTable + besideSofa
            }

            FurnitureType.NIGHTSTAND -> room.furniture
                .filter { it.type == FurnitureType.DOUBLE_BED || it.type == FurnitureType.SINGLE_BED }
                .flatMap { bed ->
                    val r = right(bed.rotation)
                    val f = forward(bed.rotation)
                    val dx = bed.width / 2.0 + w / 2.0 + SIDE_GAP
                    // Задняя грань тумбочки — на одной линии с изголовьем
                    val dy = -bed.depth / 2.0 + d / 2.0
                    listOf(1.0, -1.0).map { sign ->
                        Candidate(
                            bed.x + r.x * sign * dx + f.x * dy,
                            bed.y + r.y * sign * dx + f.y * dy,
                            bed.rotation,
                            ANCHOR_BONUS
                        )
                    }
                }

            FurnitureType.REFRIGERATOR -> room.furniture.filter { it.type == FurnitureType.KITCHEN_SET }.flatMap { set ->
                val r = right(set.rotation)
                val f = forward(set.rotation)
                val dx = set.width / 2.0 + w / 2.0 + SIDE_GAP
                // Холодильник вплотную к гарнитуру, спинкой к той же стене
                val dy = -set.depth / 2.0 + d / 2.0
                listOf(1.0, -1.0).map { sign ->
                    Candidate(
                        set.x + r.x * sign * dx + f.x * dy,
                        set.y + r.y * sign * dx + f.y * dy,
                        set.rotation,
                        ANCHOR_BONUS - 2.0
                    )
                }
            }

            FurnitureType.CHAIR -> room.furniture.filter { it.type == FurnitureType.DINING_TABLE }.flatMap { table ->
                chairSlots(table, w, d)
            }

            FurnitureType.RUG -> {
                // Сначала точно под столиком, затем со сдвигом к дивану (передние ножки дивана на ковре)
                val underTable = room.furniture.filter { it.type == FurnitureType.COFFEE_TABLE }.flatMap { table ->
                    val f = forward(table.rotation)
                    listOf(0.0, 0.3, 0.5).map { shift ->
                        Candidate(table.x - f.x * shift, table.y - f.y * shift, table.rotation, ANCHOR_BONUS - shift)
                    }
                }
                val underBed = room.furniture
                    .filter { it.type == FurnitureType.DOUBLE_BED || it.type == FurnitureType.SINGLE_BED }
                    .map { bed ->
                        val f = forward(bed.rotation)
                        // Ковёр выступает за ножной край кровати на 0.5 м
                        val dist = bed.depth / 2.0 + 0.5 - d / 2.0
                        Candidate(bed.x + f.x * dist, bed.y + f.y * dist, bed.rotation, ANCHOR_BONUS - 1.0)
                    }
                underTable + underBed
            }

            else -> emptyList()
        }
    }

    /** Места вокруг стола: сначала длинные стороны, потом торцы. Стул всегда смотрит на стол. */
    private fun chairSlots(table: Furniture, chairWidth: Double, chairDepth: Double): List<Candidate> {
        val r = right(table.rotation)
        val f = forward(table.rotation)
        val sideDist = table.depth / 2.0 + chairDepth / 2.0 + SIDE_GAP
        val endDist = table.width / 2.0 + chairDepth / 2.0 + SIDE_GAP
        val along = table.width / 4.0
        val frontRotation = GeometryMath.normalizeAngleDegrees(table.rotation + 180.0)

        fun side(sign: Double, shift: Double, rotation: Double, order: Int) = Candidate(
            table.x + r.x * shift + f.x * sign * sideDist,
            table.y + r.y * shift + f.y * sign * sideDist,
            rotation,
            ANCHOR_BONUS - order * 0.1
        )

        fun end(sign: Double, order: Int) = Candidate(
            table.x + r.x * sign * endDist,
            table.y + r.y * sign * endDist,
            rotationFromFacing(Point2D(-r.x * sign, -r.y * sign)),
            ANCHOR_BONUS - order * 0.1
        )

        return listOf(
            side(1.0, -along, frontRotation, 0),
            side(-1.0, -along, table.rotation, 1),
            side(1.0, along, frontRotation, 2),
            side(-1.0, along, table.rotation, 3),
            end(1.0, 4),
            end(-1.0, 5)
        )
    }

    /** Варианты «спиной к стене»: перебор положений вдоль каждой стены с шагом [STEP]. */
    private fun wallCandidates(ctx: Context, item: FurnitureCatalogItem): List<Candidate> {
        val w = item.defaultWidth
        val d = item.defaultDepth
        val halfWall = ctx.room.wallThickness / 2.0
        val margin = halfWall + WALL_GAP
        val result = ArrayList<Candidate>()

        for (wall in ctx.walls) {
            val lo = w / 2.0 + margin
            val hi = wall.length - w / 2.0 - margin
            if (hi < lo - 1e-9) continue

            val positions = sortedSetOf(lo, hi)
            if (wall.length / 2.0 in lo..hi) positions += wall.length / 2.0
            var s = lo + STEP
            while (s < hi - 1e-9) {
                positions += s
                s += STEP
            }

            val rotation = rotationFromFacing(wall.inward)
            val offset = halfWall + WALL_GAP + d / 2.0
            for (pos in positions) {
                result += Candidate(
                    x = wall.start.x + wall.tangent.x * pos + wall.inward.x * offset,
                    y = wall.start.y + wall.tangent.y * pos + wall.inward.y * offset,
                    rotation = rotation,
                    wall = WallPosition(wall.length, pos, lo, hi)
                )
            }
        }
        return result
    }

    /** Варианты на сетке внутри комнаты — для предметов, которые стоят не у стены. */
    private fun centerCandidates(ctx: Context, item: FurnitureCatalogItem): List<Candidate> {
        val bounds = GeometryMath.boundingBox(ctx.polygon)
        val step = max(STEP, max(bounds.width, bounds.depth) / 40.0)
        val rotations = if (abs(item.defaultWidth - item.defaultDepth) < 1e-6) listOf(0.0) else listOf(0.0, 90.0)
        val result = ArrayList<Candidate>()
        var x = bounds.minX
        while (x <= bounds.maxX + 1e-9) {
            var y = bounds.minY
            while (y <= bounds.maxY + 1e-9) {
                for (rotation in rotations) {
                    result += Candidate(x, y, rotation, isCenter = true)
                }
                y += step
            }
            x += step
        }
        return result
    }

    // ---------------------------------------------------------------------------------------------
    // Вспомогательная геометрия
    // ---------------------------------------------------------------------------------------------

    private fun toFurniture(catalog: FurnitureCatalogItem, c: Candidate, forcedId: String? = null): Furniture = Furniture(
        id = forcedId ?: UUID.randomUUID().toString(),
        type = catalog.type,
        name = catalog.defaultName,
        x = round2(c.x),
        y = round2(c.y),
        width = catalog.defaultWidth,
        depth = catalog.defaultDepth,
        rotation = GeometryMath.normalizeAngleDegrees(round2(c.rotation)),
        colorHex = catalog.defaultColorHex,
        elevation = catalog.defaultElevation,
        itemHeight = catalog.defaultHeight
    )

    private fun round2(value: Double): Double = round(value * 100.0) / 100.0

    /** Направление «вперёд» (локальная +Y) для заданного поворота. */
    private fun forward(rotationDeg: Double): Point2D {
        val rad = rotationDeg * PI / 180.0
        return Point2D(-sin(rad), cos(rad))
    }

    /** Направление «вправо» (локальная +X) для заданного поворота. */
    private fun right(rotationDeg: Double): Point2D {
        val rad = rotationDeg * PI / 180.0
        return Point2D(cos(rad), sin(rad))
    }

    /** Угол, при котором «перед» предмета смотрит в направлении [facing]. */
    private fun rotationFromFacing(facing: Point2D): Double =
        GeometryMath.normalizeAngleDegrees(round2(Math.toDegrees(atan2(-facing.x, facing.y))))

    private fun buildWalls(room: Room, polygon: List<Point2D>): List<WallInfo> =
        GeometryEngine.wallGeometries(room).mapNotNull { wg ->
            if (wg.lengthMeters < GeometryMath.EPSILON) return@mapNotNull null
            val tx = (wg.end.x - wg.start.x) / wg.lengthMeters
            val ty = (wg.end.y - wg.start.y) / wg.lengthMeters
            val mid = GeometryMath.midpoint(wg.start, wg.end)
            // Нормаль «внутрь» определяем проверкой: шаг от середины стены должен остаться в комнате
            val n1 = Point2D(-ty, tx)
            val probe = Point2D(mid.x + n1.x * 0.1, mid.y + n1.y * 0.1)
            val inward = if (GeometryMath.pointInPolygon(probe, polygon)) n1 else Point2D(ty, -tx)
            WallInfo(wg.start, wg.lengthMeters, Point2D(tx, ty), inward)
        }

    private fun centroidOf(points: List<Point2D>): Point2D {
        var area2 = 0.0
        var cx = 0.0
        var cy = 0.0
        for (i in points.indices) {
            val p = points[i]
            val q = points[(i + 1) % points.size]
            val cross = p.x * q.y - q.x * p.y
            area2 += cross
            cx += (p.x + q.x) * cross
            cy += (p.y + q.y) * cross
        }
        if (abs(area2) < GeometryMath.EPSILON) {
            val b = GeometryMath.boundingBox(points)
            return Point2D(b.centerX, b.centerY)
        }
        return Point2D(cx / (3.0 * area2), cy / (3.0 * area2))
    }
}
