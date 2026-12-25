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
            FurnitureType.SOFA, FurnitureType.ARMCHAIR -> {
                val seat = h * 0.5
                val armW = min(0.14, w * 0.15)
                ctx.box(0.0, 0.0, w, d, 0.05, seat, base)
                ctx.box(0.0, -d / 2 + d * 0.11, w, d * 0.22, seat, h, dark)
                ctx.box(-w / 2 + armW / 2, d * 0.05, armW, d * 0.9, seat, seat + h * 0.22, dark)
                ctx.box(w / 2 - armW / 2, d * 0.05, armW, d * 0.9, seat, seat + h * 0.22, dark)
                ctx.box(0.0, d * 0.1, w - 2 * armW, d * 0.65, seat, seat + 0.1, light)
            }

            FurnitureType.SINGLE_BED, FurnitureType.DOUBLE_BED -> {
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

            FurnitureType.CHAIR, FurnitureType.BAR_STOOL -> {
                val seatZ = h * 0.5
                val leg = 0.04
                legs(ctx, w, d, leg, seatZ, dark)
                ctx.box(0.0, 0.0, w, d, seatZ, seatZ + 0.04, base)
                ctx.box(0.0, -d / 2 + 0.02, w, 0.04, seatZ + 0.04, h, base)
            }

            FurnitureType.DINING_TABLE, FurnitureType.DESK, FurnitureType.COFFEE_TABLE -> {
                legs(ctx, w, d, 0.05, h - 0.04, dark)
                ctx.box(0.0, 0.0, w, d, h - 0.04, h, base)
            }

            FurnitureType.KITCHEN_SET, FurnitureType.BAR_COUNTER, FurnitureType.KITCHEN_ISLAND -> {
                ctx.box(0.0, 0.0, w, d, 0.0, h - 0.04, base)
                ctx.box(0.0, 0.0, w + 0.02, d + 0.02, h - 0.04, h, 0xFFCFD3D6.toInt())
            }

            FurnitureType.STOVE -> {
                ctx.box(0.0, 0.0, w, d, 0.0, h * 0.92, base)
                ctx.box(0.0, 0.0, w + 0.015, d + 0.015, h * 0.92, h, 0xFFECEFF1.toInt())
                val burner = min(w, d) * 0.22
                for (sx in listOf(-1.0, 1.0)) for (sy in listOf(-1.0, 1.0)) {
                    ctx.box(sx * w * 0.24, sy * d * 0.24, burner, burner, h, h + 0.018, 0xFF263238.toInt())
                }
                ctx.box(0.0, d * 0.35, w * 0.7, 0.02, h * 0.25, h * 0.7, dark)
            }

            FurnitureType.SINK -> {
                ctx.box(0.0, 0.0, w, d, 0.0, h * 0.9, base)
                ctx.box(0.0, 0.0, w + 0.015, d + 0.015, h * 0.9, h, 0xFFCFD8DC.toInt())
                ctx.box(0.0, 0.0, w * 0.58, d * 0.54, h + 0.008, h + 0.02, 0xFF607D8B.toInt())
            }

            FurnitureType.OVEN, FurnitureType.DISHWASHER -> {
                ctx.box(0.0, 0.0, w, d, 0.0, h, base)
                ctx.box(0.0, d / 2 + 0.008, w * 0.78, 0.016, h * 0.2, h * 0.75, 0xFF263238.toInt())
                ctx.box(0.0, d / 2 + 0.02, w * 0.34, 0.018, h * 0.82, h * 0.87, 0xFFECEFF1.toInt())
            }

            FurnitureType.MICROWAVE, FurnitureType.RANGE_HOOD -> {
                ctx.box(0.0, 0.0, w, d, 0.0, h, base)
                ctx.box(0.0, d / 2 + 0.008, w * 0.68, 0.016, h * 0.18, h * 0.78, 0xFF455A64.toInt())
            }

            FurnitureType.WARDROBE, FurnitureType.REFRIGERATOR, FurnitureType.PANTRY, FurnitureType.BOOKCASE,
            FurnitureType.DRESSER, FurnitureType.NIGHTSTAND, FurnitureType.TV_STAND,
            FurnitureType.SHELVES -> {
                ctx.box(0.0, 0.0, w, d, 0.0, h, base)
                // тонкая «дверца» на лицевой стороне, чтобы было видно, где перед
                ctx.box(0.0, d / 2 + 0.005, w * 0.94, 0.01, h * 0.06, h * 0.94, dark)
            }

            FurnitureType.TV -> ctx.box(0.0, 0.0, w, d, 0.0, h, 0xFF263238.toInt())

            FurnitureType.RUG -> ctx.box(0.0, 0.0, w, d, 0.0, 0.02, base, layer = 1)

            FurnitureType.PLANT -> {
                val pot = h * 0.3
                ctx.box(0.0, 0.0, w * 0.55, d * 0.55, 0.0, pot, 0xFF8D6E63.toInt())
                ctx.box(0.0, 0.0, w, d, pot, h, 0xFF4CAF50.toInt())
            }

            FurnitureType.DECOR, FurnitureType.CUSTOM_ITEM -> ctx.box(0.0, 0.0, w, d, 0.0, h, base)
        }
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
