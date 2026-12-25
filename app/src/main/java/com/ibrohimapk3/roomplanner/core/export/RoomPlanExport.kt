package com.ibrohimapk3.roomplanner.core.export

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.ibrohimapk3.roomplanner.core.geometry.BoundingBox
import com.ibrohimapk3.roomplanner.core.geometry.GeometryMath
import com.ibrohimapk3.roomplanner.core.geometry.Point2D
import com.ibrohimapk3.roomplanner.domain.geometry.GeometryEngine
import com.ibrohimapk3.roomplanner.domain.model.ArchitecturalElementType
import com.ibrohimapk3.roomplanner.domain.model.Furniture
import com.ibrohimapk3.roomplanner.domain.model.Room
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.min

data class ExportPoint(val x: Float, val y: Float)

data class ExportWallDimension(
    val start: ExportPoint,
    val end: ExportPoint,
    val extensionStart: ExportPoint,
    val extensionEnd: ExportPoint,
    val labelPosition: ExportPoint,
    val lengthMeters: Double
)

data class ExportObjectLayout(
    val corners: List<ExportPoint>,
    val name: String,
    val dimensions: String,
    val color: Int
)

data class PlanExportLayout(
    val scalePixelsPerMeter: Float,
    val roomBounds: BoundingBox,
    val roomPolygon: List<ExportPoint>,
    val wallDimensions: List<ExportWallDimension>,
    val objects: List<ExportObjectLayout>,
    val furnitureLegend: List<String>
)

/** Pure layout calculations are kept separate so they can be tested on the JVM. */
object PlanExportLayoutBuilder {
    fun build(room: Room, pageWidth: Int, pageHeight: Int): PlanExportLayout {
        require(pageWidth > 300 && pageHeight > 300)
        require(room.vertices.size >= 3)

        val worldPoints = GeometryEngine.toPoints(room.vertices)
        val bounds = GeometryMath.boundingBox(worldPoints)
        val plotLeft = pageWidth * 0.08f
        val plotRight = pageWidth * 0.92f
        val plotTop = pageHeight * 0.16f
        val plotBottom = pageHeight * 0.78f
        val safeWidth = bounds.width.coerceAtLeast(0.5).toFloat()
        val safeHeight = bounds.depth.coerceAtLeast(0.5).toFloat()
        val scale = min((plotRight - plotLeft) / safeWidth, (plotBottom - plotTop) / safeHeight)
        val drawWidth = bounds.width.toFloat() * scale
        val drawHeight = bounds.depth.toFloat() * scale
        val originX = (pageWidth - drawWidth) / 2f
        val originY = plotTop + (plotBottom - plotTop - drawHeight) / 2f

        fun screen(point: Point2D) = ExportPoint(
            originX + (point.x - bounds.minX).toFloat() * scale,
            originY + (point.y - bounds.minY).toFloat() * scale
        )

        val polygon = worldPoints.map(::screen)
        val isPositiveWinding = GeometryMath.signedPolygonArea(worldPoints) > 0.0
        val dimensions = worldPoints.indices.map { index ->
            val a = worldPoints[index]
            val b = worldPoints[(index + 1) % worldPoints.size]
            val dx = b.x - a.x
            val dy = b.y - a.y
            val length = GeometryMath.distance(a, b).coerceAtLeast(1e-9)
            val nx = (if (isPositiveWinding) dy else -dy) / length
            val ny = (if (isPositiveWinding) -dx else dx) / length
            val offset = room.wallThickness / 2.0 + 0.22
            val extOffset = 0.06
            val dimensionA = screen(Point2D(a.x + nx * offset, a.y + ny * offset))
            val dimensionB = screen(Point2D(b.x + nx * offset, b.y + ny * offset))
            val extensionA = screen(Point2D(a.x + nx * extOffset, a.y + ny * extOffset))
            val extensionB = screen(Point2D(b.x + nx * extOffset, b.y + ny * extOffset))
            ExportWallDimension(
                start = dimensionA,
                end = dimensionB,
                extensionStart = extensionA,
                extensionEnd = extensionB,
                labelPosition = ExportPoint((dimensionA.x + dimensionB.x) / 2f, (dimensionA.y + dimensionB.y) / 2f),
                lengthMeters = length
            )
        }

        val furniture = room.furniture.map { item ->
            objectLayout(
                x = item.x,
                y = item.y,
                width = item.width,
                depth = item.depth,
                rotation = item.rotation,
                name = item.name,
                color = item.colorHex.toInt(),
                screen = ::screen
            )
        }
        val architecture = room.architecturalElements.map { item ->
            val color = when (item.type) {
                ArchitecturalElementType.DOOR -> 0xFF8D6E63.toInt()
                ArchitecturalElementType.WINDOW -> 0xFF64B5F6.toInt()
                ArchitecturalElementType.COLUMN -> 0xFF9E9E9E.toInt()
                else -> 0xFF78909C.toInt()
            }
            objectLayout(item.x, item.y, item.width, item.depth, item.rotation, item.name, color, ::screen)
        }

        return PlanExportLayout(
            scalePixelsPerMeter = scale,
            roomBounds = bounds,
            roomPolygon = polygon,
            wallDimensions = dimensions,
            objects = furniture + architecture,
            furnitureLegend = room.furniture.map { item ->
                "${item.name}  ${meters(item.width)} × ${meters(item.depth)} м"
            } + room.architecturalElements.map { item ->
                "${item.name}  ${meters(item.width)} × ${meters(item.depth)} м"
            }
        )
    }

    private fun objectLayout(
        x: Double,
        y: Double,
        width: Double,
        depth: Double,
        rotation: Double,
        name: String,
        color: Int,
        screen: (Point2D) -> ExportPoint
    ): ExportObjectLayout = ExportObjectLayout(
        corners = GeometryMath.obbCorners(x, y, width, depth, rotation).map(screen),
        name = name,
        dimensions = "${meters(width)} × ${meters(depth)} м",
        color = color
    )

    private fun meters(value: Double) = String.format(Locale.US, "%.2f", value)
}

enum class RoomPlanFormat(val extension: String, val mimeType: String) {
    PNG("png", "image/png"),
    PDF("pdf", "application/pdf")
}

object RoomPlanExporter {
    private const val PNG_WIDTH = 2400
    private const val PNG_HEIGHT = 1697
    private const val PDF_WIDTH = 1191
    private const val PDF_HEIGHT = 842

    suspend fun export(context: Context, room: Room, format: RoomPlanFormat): File = withContext(Dispatchers.IO) {
        val directory = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = room.name.lowercase(Locale.ROOT)
            .replace(Regex("[^\\p{L}\\p{N}]+"), "-")
            .trim('-')
            .take(48)
            .ifBlank { "room-plan" }
        val destination = File(directory, "$safeName-${System.currentTimeMillis()}.${format.extension}")

        when (format) {
            RoomPlanFormat.PNG -> {
                val bitmap = Bitmap.createBitmap(PNG_WIDTH, PNG_HEIGHT, Bitmap.Config.ARGB_8888)
                try {
                    drawPlan(Canvas(bitmap), room, PNG_WIDTH, PNG_HEIGHT)
                    FileOutputStream(destination).use { stream ->
                        check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) { "Не удалось создать PNG" }
                    }
                } finally {
                    bitmap.recycle()
                }
            }

            RoomPlanFormat.PDF -> {
                val document = PdfDocument()
                try {
                    val page = document.startPage(
                        PdfDocument.PageInfo.Builder(PDF_WIDTH, PDF_HEIGHT, 1).create()
                    )
                    drawPlan(page.canvas, room, PDF_WIDTH, PDF_HEIGHT)
                    document.finishPage(page)
                    FileOutputStream(destination).use(document::writeTo)
                } finally {
                    document.close()
                }
            }
        }
        destination
    }

    fun share(context: Context, file: File, format: RoomPlanFormat) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = format.mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newUri(context.contentResolver, file.name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, "Отправить план комнаты"))
    }

    private fun drawPlan(canvas: Canvas, room: Room, width: Int, height: Int) {
        val layout = PlanExportLayoutBuilder.build(room, width, height)
        val unit = width / PDF_WIDTH.toFloat()
        canvas.drawColor(0xFFFFFFFF.toInt())

        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF20252B.toInt()
            textSize = 27f * unit
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(room.name, width * 0.06f, height * 0.065f, text)
        text.textSize = 13f * unit
        text.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        val meta = "Площадь ${String.format(Locale.US, "%.2f", GeometryEngine.calculateArea(room))} м²  •  " +
            "Потолок ${String.format(Locale.US, "%.2f", room.height)} м  •  " +
            "Размеры на плане указаны в метрах"
        canvas.drawText(meta, width * 0.06f, height * 0.105f, text)

        val floorPath = Path().apply {
            layout.roomPolygon.forEachIndexed { index, point ->
                if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
            }
            close()
        }
        canvas.drawPath(floorPath, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFAF9F6.toInt()
            style = Paint.Style.FILL
        })
        canvas.drawPath(floorPath, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF30343A.toInt()
            style = Paint.Style.STROKE
            strokeWidth = (room.wallThickness * layout.scalePixelsPerMeter).toFloat()
                .coerceIn(3f * unit, 18f * unit)
            strokeJoin = Paint.Join.ROUND
        })

        layout.objects.forEach { shape ->
            val path = Path().apply {
                shape.corners.forEachIndexed { index, point ->
                    if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
                }
                close()
            }
            canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = shape.color
                alpha = if (shape.name.contains("Ковёр", ignoreCase = true)) 110 else 210
                style = Paint.Style.FILL
            })
            canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF30343A.toInt()
                style = Paint.Style.STROKE
                strokeWidth = 1.4f * unit
            })
            val centerX = shape.corners.map { it.x }.average().toFloat()
            val centerY = shape.corners.map { it.y }.average().toFloat()
            val label = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF20252B.toInt()
                textAlign = Paint.Align.CENTER
                textSize = 8.5f * unit
            }
            canvas.drawText(shape.name, centerX, centerY + label.textSize * 0.35f, label)
        }

        layout.wallDimensions.forEach { dimension ->
            val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF475569.toInt()
                strokeWidth = 1.4f * unit
                style = Paint.Style.STROKE
            }
            canvas.drawLine(dimension.extensionStart.x, dimension.extensionStart.y,
                dimension.start.x, dimension.start.y, line)
            canvas.drawLine(dimension.extensionEnd.x, dimension.extensionEnd.y,
                dimension.end.x, dimension.end.y, line)
            canvas.drawLine(dimension.start.x, dimension.start.y, dimension.end.x, dimension.end.y, line)
            val label = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF20252B.toInt()
                textSize = 12f * unit
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val value = String.format(Locale.US, "%.2f м", dimension.lengthMeters)
            val labelWidth = label.measureText(value)
            val cx = dimension.labelPosition.x
            val cy = dimension.labelPosition.y
            canvas.drawRoundRect(
                RectF(cx - labelWidth / 2f - 5f * unit, cy - 11f * unit,
                    cx + labelWidth / 2f + 5f * unit, cy + 5f * unit),
                4f * unit, 4f * unit,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
            )
            canvas.drawText(value, cx, cy + 1f * unit, label)
        }

        val footerTop = height * 0.835f
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF20252B.toInt()
            textSize = 12f * unit
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("Мебель и элементы • ширина × глубина", width * 0.06f, footerTop, footerPaint)
        footerPaint.textSize = 9.5f * unit
        footerPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        val columns = 3
        val columnWidth = width * 0.88f / columns
        val rowsPerColumn = (layout.furnitureLegend.size + columns - 1) / columns
        layout.furnitureLegend.forEachIndexed { index, line ->
            val column = index / rowsPerColumn.coerceAtLeast(1)
            val row = index % rowsPerColumn.coerceAtLeast(1)
            if (column < columns) {
                val maxWidth = columnWidth - 12f * unit
                val fitted = fitText(line, maxWidth, footerPaint)
                canvas.drawText(fitted, width * 0.06f + column * columnWidth,
                    footerTop + (18f + row * 15f) * unit, footerPaint)
            }
        }
    }

    private fun fitText(value: String, maxWidth: Float, paint: Paint): String {
        if (paint.measureText(value) <= maxWidth) return value
        var end = value.length
        while (end > 3 && paint.measureText(value.substring(0, end) + "…") > maxWidth) end--
        return value.substring(0, end) + "…"
    }
}
