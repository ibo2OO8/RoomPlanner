package com.ibrohimapk3.roomplanner.domain.render3d

import com.ibrohimapk3.roomplanner.domain.model.Furniture
import com.ibrohimapk3.roomplanner.domain.model.FurnitureType
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Простые 3D-модели мебели из параллелепипедов (без файлов, поэтому не занимают места и быстрые).
 * Локальные оси предмета: X — ширина, Y — глубина; «перед» — это +Y, «спинка» — −Y.
 */
object FurnitureModels {

    fun add(out: MutableList<Face>, f: Furniture) {
        val ctx = Ctx(out, f)
        val w = f.width
        val d = f.depth
        val h = f.itemHeight.coerceAtLeast(0.02)
        val base = f.colorHex.toInt()
        val dark = shade(base, 0.75)
        val light = shade(base, 1.15)
        when (f.type) {
            FurnitureType.SOFA, FurnitureType.ARMCHAIR, FurnitureType.RECLINER, FurnitureType.DAYBED -> {
                val seat = h * 0.5
                val armW = min(0.14, w * 0.15)
                ctx.box(0.0, 0.0, w, d, 0.05, seat, base)
                ctx.box(0.0, -d / 2 + d * 0.11, w, d * 0.22, seat, h, dark)
                ctx.box(-w / 2 + armW / 2, d * 0.05, armW, d * 0.9, seat, seat + h * 0.22, dark)
                ctx.box(w / 2 - armW / 2, d * 0.05, armW, d * 0.9, seat, seat + h * 0.22, dark)
                ctx.box(0.0, d * 0.1, w - 2 * armW, d * 0.65, seat, seat + 0.1, light)
            }

            FurnitureType.SINGLE_BED, FurnitureType.DOUBLE_BED, FurnitureType.KIDS_BED -> {
                val frameH = 0.28
                ctx.box(0.0, 0.0, w, d, 0.0, frameH, dark)
                ctx.box(0.0, d * 0.03, w - 0.06, d - 0.1, frameH, frameH + 0.2, base)
                ctx.box(0.0, -d / 2 + 0.04, w, 0.08, 0.0, min(1.0, max(0.8, h)), dark)
                val pillows = if (f.type == FurnitureType.DOUBLE_BED) 2 else 1
                val pillowW = (w - 0.2) / pillows - 0.06
                for (i in 0 until pillows) {
                    val px = -w / 2 + 0.1 + (pillowW + 0.06) * (i + 0.5) - 0.03
                    ctx.box(px, -d / 2 + 0.3, pillowW, 0.35, frameH + 0.2, frameH + 0.3, 0xFFF5F5F5.toInt())
                }
            }

            FurnitureType.CHAIR, FurnitureType.FOLDING_CHAIR, FurnitureType.HIGH_CHAIR -> {
                val seatZ = h * 0.5
                val leg = 0.04
                legs(ctx, w, d, leg, seatZ, dark)
                ctx.box(0.0, 0.0, w, d, seatZ, seatZ + 0.04, base)
                ctx.box(0.0, -d / 2 + 0.02, w, 0.04, seatZ + 0.04, h, base)
            }

            FurnitureType.DINING_TABLE, FurnitureType.DESK, FurnitureType.COFFEE_TABLE, FurnitureType.DINING_TABLE_LARGE,
            FurnitureType.SIDE_TABLE, FurnitureType.BENCH, FurnitureType.CONSOLE, FurnitureType.OFFICE_DESK,
            FurnitureType.MEETING_TABLE, FurnitureType.STANDING_DESK, FurnitureType.KIDS_DESK, FurnitureType.FOLDING_TABLE,
            FurnitureType.DINING_BENCH, FurnitureType.TEA_TROLLEY, FurnitureType.TROLLEY, FurnitureType.IRONING_BOARD,
            FurnitureType.SHOE_BENCH -> {
                legs(ctx, w, d, 0.05, h - 0.04, dark)
                ctx.box(0.0, 0.0, w, d, h - 0.04, h, base)
            }

            FurnitureType.KITCHEN_SET, FurnitureType.BAR_COUNTER, FurnitureType.BASE_CABINET, FurnitureType.CORNER_CABINET,
            FurnitureType.KITCHEN_ISLAND, FurnitureType.DRAWER_ISLAND -> {
                ctx.box(0.0, 0.0, w, d, 0.0, h - 0.04, base)
                ctx.box(0.0, 0.0, w + 0.02, d + 0.02, h - 0.04, h, 0xFFCFD3D6.toInt())
            }

            FurnitureType.WARDROBE, FurnitureType.REFRIGERATOR, FurnitureType.BOOKCASE,
            FurnitureType.DRESSER, FurnitureType.NIGHTSTAND, FurnitureType.TV_STAND,
            FurnitureType.SHELVES, FurnitureType.SLIDING_WARDROBE, FurnitureType.HALL_WARDROBE,
            FurnitureType.DISPLAY_CABINET, FurnitureType.PANTRY, FurnitureType.BATH_CABINET,
            FurnitureType.SHOE_RACK, FurnitureType.WALL_CABINET, FurnitureType.DISHWASHER,
            FurnitureType.WASHING_MACHINE, FurnitureType.TALL_DRESSER, FurnitureType.CHEST, FurnitureType.SIDEBOARD,
            FurnitureType.CHINA_CABINET, FurnitureType.WINE_RACK, FurnitureType.FRIDGE_LARGE, FurnitureType.OVEN_TOWER,
            FurnitureType.FILING_CABINET, FurnitureType.PRINTER_STAND, FurnitureType.TOY_BOX, FurnitureType.TOY_SHELF,
            FurnitureType.KIDS_WARDROBE, FurnitureType.CHANGING_TABLE, FurnitureType.WARDROBE_SHELVES,
            FurnitureType.SHOE_SHELF, FurnitureType.STORAGE_BOX, FurnitureType.FLOWER_STAND, FurnitureType.AQUARIUM -> {
                ctx.box(0.0, 0.0, w, d, 0.0, h, base)
                // тонкая «дверца» на лицевой стороне, чтобы было видно, где перед
                ctx.box(0.0, d / 2 + 0.005, w * 0.94, 0.01, h * 0.06, h * 0.94, dark)
            }

            FurnitureType.TV -> ctx.box(0.0, 0.0, w, d, 0.0, h, 0xFF263238.toInt())

            FurnitureType.CORNER_SOFA -> {
                val seat = h * 0.5
                // длинная часть вдоль спинки и «лежанка» с левого края
                ctx.box(0.0, -d / 2 + d * 0.275, w, d * 0.55, 0.05, seat, base)
                ctx.box(-w / 2 + w * 0.19, d / 2 - d * 0.225, w * 0.38, d * 0.45, 0.05, seat, base)
                ctx.box(0.0, -d / 2 + d * 0.07, w, d * 0.14, seat, h, dark)
                ctx.box(-w / 2 + 0.07, d * 0.05, 0.14, d * 0.9, seat, seat + h * 0.22, dark)
                ctx.box(w / 2 - 0.07, -d / 2 + d * 0.3, 0.14, d * 0.55, seat, seat + h * 0.22, dark)
                ctx.box(w * 0.1, -d / 2 + d * 0.32, w * 0.7, d * 0.3, seat, seat + 0.1, light)
            }

            FurnitureType.FIREPLACE -> {
                ctx.box(0.0, 0.0, w, d, 0.0, h * 0.92, base)
                ctx.box(0.0, 0.0, w + 0.1, d + 0.06, h * 0.92, h, light)
                ctx.box(0.0, d / 2 + 0.005, w * 0.5, 0.01, 0.12, h * 0.55, 0xFF263238.toInt())
            }

            FurnitureType.DRESSING_TABLE -> {
                legs(ctx, w, d, 0.04, h - 0.04, dark)
                ctx.box(0.0, 0.0, w, d, h - 0.04, h, base)
                ctx.box(0.0, -d / 2 + 0.015, w * 0.6, 0.03, h, h + 0.65, 0xFF90CAF9.toInt())
            }

            FurnitureType.CRIB -> {
                ctx.box(0.0, 0.0, w, d, 0.2, 0.3, base)
                ctx.box(-w / 2 + 0.02, 0.0, 0.04, d, 0.0, h, dark)
                ctx.box(w / 2 - 0.02, 0.0, 0.04, d, 0.0, h, dark)
                ctx.box(0.0, -d / 2 + 0.02, w, 0.04, 0.0, h, dark)
                ctx.box(0.0, d / 2 - 0.02, w, 0.04, 0.0, h * 0.8, dark)
                ctx.box(0.0, 0.0, w - 0.08, d - 0.08, 0.3, 0.38, light)
            }

            FurnitureType.OFFICE_CHAIR -> {
                ctx.box(0.0, 0.0, 0.08, 0.08, 0.0, h * 0.45, dark)
                roundBox(ctx, w * 0.9, d * 0.9, 0.0, 0.05, dark)
                ctx.box(0.0, 0.0, w * 0.85, d * 0.85, h * 0.45, h * 0.5, base)
                ctx.box(0.0, -d / 2 + 0.05, w * 0.8, 0.08, h * 0.5, h, base)
            }

            FurnitureType.BAR_STOOL -> {
                val leg = 0.03
                legs(ctx, w * 0.8, d * 0.8, leg, h - 0.06, dark)
                roundBox(ctx, w, d, h - 0.06, h, base)
            }

            FurnitureType.ROUND_TABLE -> {
                ctx.box(0.0, 0.0, 0.1, 0.1, 0.0, h - 0.04, dark)
                roundBox(ctx, w * 0.5, d * 0.5, 0.0, 0.03, dark)
                roundBox(ctx, w, d, h - 0.04, h, base)
            }

            FurnitureType.POUF -> roundBox(ctx, w, d, 0.0, h, base)

            FurnitureType.FLOOR_LAMP -> {
                roundBox(ctx, w, d, 0.0, 0.03, dark)
                ctx.box(0.0, 0.0, 0.03, 0.03, 0.03, h * 0.82, dark)
                ctx.box(0.0, 0.0, w, d, h * 0.78, h, base)
            }

            FurnitureType.STOVE -> {
                ctx.box(0.0, 0.0, w, d, 0.0, h - 0.04, base)
                ctx.box(0.0, 0.0, w, d, h - 0.04, h, 0xFF263238.toInt())
                ctx.box(0.0, d / 2 + 0.005, w * 0.8, 0.01, 0.12, h * 0.6, dark)
                val bx = w * 0.22
                val by = d * 0.22
                for (sx in intArrayOf(-1, 1)) for (sy in intArrayOf(-1, 1)) {
                    ctx.box(sx * bx, sy * by, w * 0.28, d * 0.28, h, h + 0.01, 0xFF616161.toInt())
                }
            }

            FurnitureType.SINK -> {
                ctx.box(0.0, 0.0, w, d, 0.0, h - 0.04, base)
                ctx.box(0.0, 0.0, w + 0.02, d + 0.02, h - 0.04, h, 0xFFCFD3D6.toInt())
                ctx.box(-w * 0.12, 0.0, w * 0.55, d * 0.7, h, h + 0.01, 0xFF90A4AE.toInt())
                ctx.box(-w * 0.12, -d / 2 + 0.08, 0.03, 0.03, h, h + 0.22, 0xFFB0BEC5.toInt())
            }

            FurnitureType.HOOD -> {
                ctx.box(0.0, 0.0, w, d, 0.0, h * 0.45, base)
                ctx.box(0.0, -d / 2 + 0.12, w * 0.4, 0.2, h * 0.45, h + 0.6, dark)
            }

            FurnitureType.BATHTUB, FurnitureType.CORNER_BATH -> {
                ctx.box(0.0, 0.0, w, d, 0.0, h, base)
                ctx.box(0.0, 0.0, w - 0.14, d - 0.14, h, h + 0.005, 0xFFB3E5FC.toInt())
                ctx.box(-w / 2 + 0.1, 0.0, 0.05, 0.05, h, h + 0.15, 0xFFB0BEC5.toInt())
            }

            FurnitureType.SHOWER -> {
                ctx.box(0.0, 0.0, w, d, 0.0, 0.08, base)
                legs(ctx, w, d, 0.04, h, 0xFFB0BEC5.toInt())
                ctx.box(0.0, 0.0, w, d, h - 0.03, h, 0xFFB0BEC5.toInt())
                ctx.box(0.0, d / 2 - 0.01, w, 0.02, 0.08, h - 0.03, 0xFFB3E5FC.toInt())
            }

            FurnitureType.TOILET, FurnitureType.BIDET -> {
                val tank = if (f.type == FurnitureType.TOILET) 0.8 else h
                ctx.box(0.0, -d / 2 + 0.1, w * 0.9, 0.2, 0.0, tank, base)
                ctx.box(0.0, d * 0.12, w * 0.85, d * 0.6, 0.0, h * 0.5, base)
                ctx.box(0.0, d * 0.12, w * 0.8, d * 0.55, h * 0.5, h * 0.5 + 0.02, 0xFFE0E0E0.toInt())
            }

            FurnitureType.WASHBASIN, FurnitureType.DOUBLE_SINK -> {
                ctx.box(0.0, 0.0, w, d, 0.0, h - 0.07, 0xFFA1887F.toInt())
                ctx.box(0.0, 0.0, w, d, h - 0.07, h, base)
                ctx.box(0.0, -d / 2 + 0.06, 0.03, 0.03, h, h + 0.2, 0xFFB0BEC5.toInt())
            }

            FurnitureType.PIANO -> {
                ctx.box(0.0, 0.0, w, d, 0.0, h * 0.68, base)
                ctx.box(0.0, -d / 2 + d * 0.22, w, d * 0.44, h * 0.68, h, base)
                ctx.box(0.0, d / 2 - 0.12, w * 0.9, 0.22, h * 0.68, h * 0.7, 0xFFF5F5F5.toInt())
            }

            FurnitureType.KITCHEN_NOOK -> {
                ctx.box(0.0, -d / 2 + 0.25, w, 0.5, 0.0, 0.45, base)
                ctx.box(0.0, -d / 2 + 0.25, w, 0.08, 0.45, h, dark)
                ctx.box(-w / 2 + 0.25, 0.0, 0.5, d, 0.0, 0.45, base)
                ctx.box(-w / 2 + 0.04, 0.0, 0.08, d, 0.45, h, dark)
                legs(ctx, w * 0.45, d * 0.45, 0.05, 0.72, dark)
                ctx.box(w * 0.12, d * 0.12, w * 0.5, d * 0.5, 0.72, 0.76, light)
            }

            FurnitureType.TOWEL_WARMER -> {
                for (i in 0 until 5) ctx.box(0.0, 0.0, w, 0.03, i * h / 5.0, i * h / 5.0 + 0.03, base)
                ctx.box(-w / 2 + 0.015, 0.0, 0.03, 0.03, 0.0, h, dark)
                ctx.box(w / 2 - 0.015, 0.0, 0.03, 0.03, 0.0, h, dark)
            }

            FurnitureType.LAUNDRY_BASKET -> roundBox(ctx, w, d, 0.0, h, base)

            FurnitureType.UMBRELLA_STAND -> roundBox(ctx, w, d, 0.0, h, base)

            FurnitureType.COAT_STAND -> {
                roundBox(ctx, w, d, 0.0, 0.04, dark)
                ctx.box(0.0, 0.0, 0.04, 0.04, 0.04, h, base)
                ctx.box(0.0, 0.0, w * 0.8, 0.03, h - 0.12, h - 0.09, base)
                ctx.box(0.0, 0.0, 0.03, d * 0.8, h - 0.12, h - 0.09, base)
            }

            FurnitureType.BUNK_BED -> {
                legs(ctx, w, d, 0.06, h, dark)
                for (level in listOf(0.3, 1.0)) {
                    ctx.box(0.0, 0.0, w - 0.08, d - 0.08, level, level + 0.12, base)
                    ctx.box(0.0, 0.0, w - 0.14, d - 0.14, level + 0.12, level + 0.2, light)
                }
                ctx.box(w / 2 - 0.02, d * 0.25, 0.04, 0.35, 0.0, 1.0, dark)
            }

            FurnitureType.PLAY_TENT -> {
                ctx.box(0.0, 0.0, w, d, 0.0, h * 0.35, base)
                ctx.box(0.0, 0.0, w * 0.7, d * 0.7, h * 0.35, h * 0.7, light)
                ctx.box(0.0, 0.0, w * 0.4, d * 0.4, h * 0.7, h, dark)
            }

            FurnitureType.CORNER_DESK -> {
                legs(ctx, w, d, 0.05, h - 0.04, dark)
                ctx.box(0.0, -d / 2 + 0.4, w, 0.8, h - 0.04, h, base)
                ctx.box(-w / 2 + 0.4, 0.0, 0.8, d, h - 0.04, h, base)
            }

            FurnitureType.WHITEBOARD -> {
                ctx.box(0.0, 0.0, w, d, 0.0, h, dark)
                ctx.box(0.0, d / 2 + 0.004, w - 0.08, 0.01, 0.04, h - 0.04, base)
            }

            FurnitureType.LOUNGER -> {
                ctx.box(0.0, 0.0, w, d * 0.7, 0.2, 0.28, base)
                ctx.box(0.0, -d / 2 + 0.2, w, 0.4, 0.28, h, base)
                legs(ctx, w, d, 0.04, 0.2, dark)
            }

            FurnitureType.CLOTHES_DRYER -> {
                legs(ctx, w, d * 0.6, 0.03, h, base)
                for (i in -2..2) ctx.box(0.0, i * d * 0.2, w, 0.02, h - 0.03, h, dark)
                ctx.box(0.0, 0.0, w, d * 0.6, h * 0.5, h * 0.5 + 0.02, dark)
            }

            FurnitureType.HAMMOCK_CHAIR -> {
                ctx.box(0.0, 0.0, 0.05, 0.05, 0.0, h, dark)
                ctx.box(0.0, 0.0, w * 0.5, 0.05, h - 0.05, h, dark)
                roundBox(ctx, w * 0.75, d * 0.75, h * 0.25, h * 0.35, base)
            }

            FurnitureType.CLOTHES_RAIL -> {
                ctx.box(-w / 2 + 0.02, 0.0, 0.04, d * 0.9, 0.0, h, dark)
                ctx.box(w / 2 - 0.02, 0.0, 0.04, d * 0.9, 0.0, h, dark)
                ctx.box(0.0, 0.0, w, 0.03, h - 0.12, h - 0.09, base)
                ctx.box(0.0, 0.0, w * 0.6, 0.05, h * 0.2, h - 0.12, light)
            }

            FurnitureType.COAT_RACK -> {
                ctx.box(0.0, -d / 2 + 0.01, w, 0.02, h - 0.35, h, base)
                for (i in -1..1) ctx.box(i * w * 0.3, -d / 2 + 0.1, 0.03, 0.16, h - 0.2, h - 0.17, dark)
            }

            FurnitureType.MIRROR -> {
                ctx.box(0.0, 0.0, w, d, 0.0, h, dark)
                ctx.box(0.0, d / 2 + 0.004, w - 0.1, 0.01, 0.06, h - 0.06, base)
            }

            FurnitureType.RUG -> ctx.box(0.0, 0.0, w, d, 0.0, 0.02, base, layer = 1)

            FurnitureType.PLANT -> {
                val pot = h * 0.3
                ctx.box(0.0, 0.0, w * 0.55, d * 0.55, 0.0, pot, 0xFF8D6E63.toInt())
                ctx.box(0.0, 0.0, w, d, pot, h, 0xFF4CAF50.toInt())
            }

            FurnitureType.DECOR, FurnitureType.CUSTOM_ITEM -> ctx.box(0.0, 0.0, w, d, 0.0, h, base)
        }
    }

    /** «Круглая» поверхность из трёх прямоугольников: контур получается восьмиугольным. */
    private fun roundBox(ctx: Ctx, w: Double, d: Double, z0: Double, z1: Double, color: Int) {
        ctx.box(0.0, 0.0, w, d * 0.62, z0, z1, color)
        ctx.box(0.0, 0.0, w * 0.62, d, z0, z1, color)
        ctx.box(0.0, 0.0, w * 0.88, d * 0.88, z0, z1, color)
    }

    private fun legs(ctx: Ctx, w: Double, d: Double, leg: Double, topZ: Double, color: Int) {
        val ox = w / 2 - leg / 2
        val oy = d / 2 - leg / 2
        for (sx in intArrayOf(-1, 1)) for (sy in intArrayOf(-1, 1)) {
            ctx.box(sx * ox, sy * oy, leg, leg, 0.0, topZ, color)
        }
    }

    fun shade(argb: Int, k: Double): Int {
        val r = (((argb shr 16) and 0xFF) * k).toInt().coerceIn(0, 255)
        val g = (((argb shr 8) and 0xFF) * k).toInt().coerceIn(0, 255)
        val b = ((argb and 0xFF) * k).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    private class Ctx(val out: MutableList<Face>, val f: Furniture) {
        private val c = cos(Math.toRadians(f.rotation))
        private val s = sin(Math.toRadians(f.rotation))

        /** Параллелепипед в локальных координатах предмета; z отсчитывается от пола + подъём предмета. */
        fun box(lx: Double, ly: Double, w: Double, d: Double, z0: Double, z1: Double, color: Int, layer: Int = SceneBuilder.FURNITURE_LAYER) {
            val px = f.x + lx * c - ly * s
            val py = f.y + lx * s + ly * c
            SceneBuilder.addBox(out, px, py, w, d, f.rotation, f.elevation + z0, f.elevation + z1, color, layer)
        }
    }
}
