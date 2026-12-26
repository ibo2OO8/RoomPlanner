package com.ibrohimapk3.roomplanner.core.drawing

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.sp
import com.ibrohimapk3.roomplanner.core.coordinate_system.ViewportState
import com.ibrohimapk3.roomplanner.core.geometry.GeometryMath
import com.ibrohimapk3.roomplanner.core.geometry.Point2D
import com.ibrohimapk3.roomplanner.domain.geometry.GeometryEngine
import com.ibrohimapk3.roomplanner.domain.model.ArchitecturalElement
import com.ibrohimapk3.roomplanner.domain.model.ArchitecturalElementType
import com.ibrohimapk3.roomplanner.domain.model.DoorSwingDirection
import com.ibrohimapk3.roomplanner.domain.model.Furniture
import com.ibrohimapk3.roomplanner.domain.model.FurnitureType
import com.ibrohimapk3.roomplanner.domain.model.isRound
import com.ibrohimapk3.roomplanner.domain.model.Room
import java.util.Locale
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

data class EditorRenderStyle(
    val backgroundColor: Color = Color(0xFFF5F6F7),
    val minorGridColor: Color = Color(0xFFE9EAEC),
    val majorGridColor: Color = Color(0xFFDADCE0),
    val floorFillColor: Color = Color(0xFFFFFFFF),
    val wallColor: Color = Color(0xFF252525),
    val dimensionBgColor: Color = Color(0xF5FFFFFF),
    val dimensionBorderColor: Color = Color(0xFFE5E5E5),
    val dimensionTextColor: Color = Color(0xFF252525),
    val selectionColor: Color = Color(0xFF4A90E2),
    val accentColor: Color = Color(0xFFB89B78),
    val errorColor: Color = Color(0xFFD32F2F),
    val warningColor: Color = Color(0xFFB76E00)
)

object RoomCanvasRenderer {

    private const val ROTATION_HANDLE_OFFSET_PX = 42f

    fun rotationHandleScreenPosition(
        furniture: Furniture,
        viewport: ViewportState,
        canvasSize: Size
    ): Offset {
        val center = viewport.worldToScreen(Point2D(furniture.x, furniture.y), canvasSize)
        val halfDepthPx = viewport.metersToPixels(furniture.depth / 2.0)
        val dist = halfDepthPx + ROTATION_HANDLE_OFFSET_PX
        val rad = furniture.rotation * PI / 180.0
        // Локальная верхняя ось (0, -dist) при повороте на rotation
        val dx = (dist * sin(rad)).toFloat()
        val dy = (-dist * cos(rad)).toFloat()
        return Offset(center.x + dx, center.y + dy)
    }

    fun DrawScope.drawAdaptiveGrid(
        viewport: ViewportState,
        style: EditorRenderStyle = EditorRenderStyle()
    ) {
        val topLeftWorld = viewport.screenToWorld(Offset.Zero, size)
        val bottomRightWorld = viewport.screenToWorld(Offset(size.width, size.height), size)

        val minorStep = when {
            viewport.pixelsPerMeter >= 140f -> 0.25
            viewport.pixelsPerMeter >= 55f -> 0.5
            else -> 1.0
        }
        val majorStep = 1.0

        val startX = floor(topLeftWorld.x / minorStep) * minorStep
        val endX = ceil(bottomRightWorld.x / minorStep) * minorStep
        val startY = floor(topLeftWorld.y / minorStep) * minorStep
        val endY = ceil(bottomRightWorld.y / minorStep) * minorStep

        var x = startX
        while (x <= endX + 1e-6) {
            val sx = viewport.worldToScreen(Point2D(x, 0.0), size).x
            val isMajor = kotlin.math.abs(x % majorStep) < 1e-4 ||
                kotlin.math.abs(kotlin.math.abs(x % majorStep) - majorStep) < 1e-4
            drawLine(
                color = if (isMajor) style.majorGridColor else style.minorGridColor,
                start = Offset(sx, 0f),
                end = Offset(sx, size.height),
                strokeWidth = if (isMajor) 1.4f else 0.8f
            )
            x += minorStep
        }

        var y = startY
        while (y <= endY + 1e-6) {
            val sy = viewport.worldToScreen(Point2D(0.0, y), size).y
            val isMajor = kotlin.math.abs(y % majorStep) < 1e-4 ||
                kotlin.math.abs(kotlin.math.abs(y % majorStep) - majorStep) < 1e-4
            drawLine(
                color = if (isMajor) style.majorGridColor else style.minorGridColor,
                start = Offset(0f, sy),
                end = Offset(size.width, sy),
                strokeWidth = if (isMajor) 1.4f else 0.8f
            )
            y += minorStep
        }
    }

    fun DrawScope.drawRoomScene(
        room: Room,
        viewport: ViewportState,
        textMeasurer: TextMeasurer,
        selectedIds: Set<String> = emptySet(),
        errorIds: Set<String> = emptySet(),
        warningIds: Set<String> = emptySet(),
        showDimensions: Boolean = true,
        style: EditorRenderStyle = EditorRenderStyle()
    ) {
        val points = GeometryEngine.toPoints(room.vertices)
        if (points.size >= 3) {
            drawRoomFloorAndWalls(room, points, viewport, style)
        }

        // Ковры рисуются под остальной мебелью
        val rugs = room.furniture.filter { it.type == FurnitureType.RUG }
        val otherFurniture = room.furniture.filter { it.type != FurnitureType.RUG }

        for (rug in rugs) {
            drawFurnitureItem(
                item = rug,
                viewport = viewport,
                textMeasurer = textMeasurer,
                isSelected = rug.id in selectedIds,
                isError = rug.id in errorIds,
                isWarning = rug.id in warningIds,
                style = style
            )
        }

        // Свободные архитектурные элементы (перегородки, колонны, препятствия)
        val freestandingElements = room.architecturalElements.filter {
            !it.type.requiresWallAttachment
        }
        for (el in freestandingElements) {
            drawArchitecturalElement(
                element = el,
                viewport = viewport,
                textMeasurer = textMeasurer,
                isSelected = el.id in selectedIds,
                isError = el.id in errorIds,
                isWarning = el.id in warningIds,
                style = style
            )
        }

        // Двери и окна поверх стен
        val wallAttached = room.architecturalElements.filter {
            it.type.requiresWallAttachment
        }
        val isCcw = GeometryMath.signedPolygonArea(points) > 0.0
        for (el in wallAttached) {
            drawArchitecturalElement(
                element = el,
                viewport = viewport,
                textMeasurer = textMeasurer,
                isSelected = el.id in selectedIds,
                isError = el.id in errorIds,
                isWarning = el.id in warningIds,
                isPolygonCcw = isCcw,
                style = style
            )
        }

        // Остальная мебель
        for (item in otherFurniture) {
            drawFurnitureItem(
                item = item,
                viewport = viewport,
                textMeasurer = textMeasurer,
                isSelected = item.id in selectedIds,
                isError = item.id in errorIds,
                isWarning = item.id in warningIds,
                style = style
            )
        }

        // Размеры стен поверх
        if (showDimensions && points.size >= 3) {
            drawWallDimensions(room, viewport, textMeasurer, style)
        }
    }

    private fun DrawScope.drawRoomFloorAndWalls(
        room: Room,
        points: List<Point2D>,
        viewport: ViewportState,
        style: EditorRenderStyle
    ) {
        val screenPoints = points.map { viewport.worldToScreen(it, size) }
        val floorPath = Path().apply {
            moveTo(screenPoints.first().x, screenPoints.first().y)
            for (i in 1 until screenPoints.size) {
                lineTo(screenPoints[i].x, screenPoints[i].y)
            }
            close()
        }

        drawPath(path = floorPath, color = style.floorFillColor, style = Fill)

        val wallStrokePx = viewport.metersToPixels(room.wallThickness).coerceAtLeast(4f)
        drawPath(
            path = floorPath,
            color = style.wallColor,
            style = Stroke(
                width = wallStrokePx,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }

    private fun DrawScope.drawWallDimensions(
        room: Room,
        viewport: ViewportState,
        textMeasurer: TextMeasurer,
        style: EditorRenderStyle
    ) {
        val points = GeometryEngine.toPoints(room.vertices)
        val isCcw = GeometryMath.signedPolygonArea(points) > 0.0
        val wallGeoms = GeometryEngine.wallGeometries(room)

        for (wg in wallGeoms) {
            if (wg.lengthMeters < 0.05) continue
            val p1 = viewport.worldToScreen(wg.start, size)
            val p2 = viewport.worldToScreen(wg.end, size)
            val segLenPx = kotlin.math.hypot(p2.x - p1.x, p2.y - p1.y)
            if (segLenPx < 36f) continue

            val mid = Offset((p1.x + p2.x) / 2f, (p1.y + p2.y) / 2f)
            val dx = (p2.x - p1.x) / segLenPx
            val dy = (p2.y - p1.y) / segLenPx
            // Выносная нормаль наружу от стены
            val outX = if (isCcw) dy else -dy
            val outY = if (isCcw) -dx else dx
            val offsetDist = viewport.metersToPixels(room.wallThickness / 2.0) + 18f
            val labelCenter = Offset(mid.x + outX * offsetDist, mid.y + outY * offsetDist)

            val label = String.format(Locale.US, "%.2f м", wg.lengthMeters)
            drawLabelPill(
                text = label,
                center = labelCenter,
                textMeasurer = textMeasurer,
                bgColor = style.dimensionBgColor,
                textColor = style.dimensionTextColor
            )
        }
    }

    private fun DrawScope.drawArchitecturalElement(
        element: ArchitecturalElement,
        viewport: ViewportState,
        textMeasurer: TextMeasurer,
        isSelected: Boolean,
        isError: Boolean,
        isWarning: Boolean,
        isPolygonCcw: Boolean = true,
        style: EditorRenderStyle
    ) {
        val center = viewport.worldToScreen(Point2D(element.x, element.y), size)
        val wPx = viewport.metersToPixels(element.width).coerceAtLeast(8f)
        val dPx = viewport.metersToPixels(element.depth).coerceAtLeast(5f)

        rotate(degrees = element.rotation.toFloat(), pivot = center) {
            val topLeft = Offset(center.x - wPx / 2f, center.y - dPx / 2f)
            val rectSize = Size(wPx, dPx)

            when (element.type) {
                ArchitecturalElementType.DOOR -> {
                    // Проём в стене
                    drawRect(
                        color = style.floorFillColor,
                        topLeft = topLeft,
                        size = rectSize
                    )
                    // Коробка по краям
                    drawLine(
                        color = style.wallColor,
                        start = Offset(topLeft.x, topLeft.y),
                        end = Offset(topLeft.x, topLeft.y + dPx),
                        strokeWidth = 2.6f
                    )
                    drawLine(
                        color = style.wallColor,
                        start = Offset(topLeft.x + wPx, topLeft.y),
                        end = Offset(topLeft.x + wPx, topLeft.y + dPx),
                        strokeWidth = 2.6f
                    )

                    // Направление открывания двери
                    val inwardSign = if (isPolygonCcw) 1f else -1f
                    val swingIntoRoom = when (element.swingDirection) {
                        DoorSwingDirection.LEFT_INWARD, DoorSwingDirection.RIGHT_INWARD -> inwardSign
                        DoorSwingDirection.LEFT_OUTWARD, DoorSwingDirection.RIGHT_OUTWARD -> -inwardSign
                    }
                    val hingeLeft = element.swingDirection == DoorSwingDirection.LEFT_INWARD ||
                        element.swingDirection == DoorSwingDirection.LEFT_OUTWARD

                    val hingeX = if (hingeLeft) topLeft.x else topLeft.x + wPx
                    val hingeY = if (swingIntoRoom > 0f) topLeft.y + dPx else topLeft.y
                    val leafEndY = hingeY + swingIntoRoom * wPx

                    drawLine(
                        color = style.wallColor,
                        start = Offset(hingeX, hingeY),
                        end = Offset(hingeX, leafEndY),
                        strokeWidth = 2.8f,
                        cap = StrokeCap.Round
                    )

                    val arcTopLeft = Offset(hingeX - wPx, hingeY - wPx)
                    val startAngle = when {
                        hingeLeft && swingIntoRoom > 0f -> 0f
                        hingeLeft && swingIntoRoom < 0f -> 270f
                        !hingeLeft && swingIntoRoom > 0f -> 90f
                        else -> 180f
                    }
                    drawArc(
                        color = style.accentColor,
                        startAngle = startAngle,
                        sweepAngle = 90f,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = Size(wPx * 2f, wPx * 2f),
                        style = Stroke(
                            width = 1.6f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 5f))
                        )
                    )
                }

                ArchitecturalElementType.WINDOW -> {
                    drawRect(
                        color = Color(0xFFEDF4FC),
                        topLeft = topLeft,
                        size = rectSize
                    )
                    drawRect(
                        color = style.selectionColor,
                        topLeft = topLeft,
                        size = rectSize,
                        style = Stroke(width = 1.8f)
                    )
                    drawLine(
                        color = style.selectionColor,
                        start = Offset(topLeft.x, center.y),
                        end = Offset(topLeft.x + wPx, center.y),
                        strokeWidth = 1.4f
                    )
                }

                ArchitecturalElementType.PARTITION,
                ArchitecturalElementType.INNER_WALL -> {
                    drawRect(
                        color = Color(0xFF4B4E53),
                        topLeft = topLeft,
                        size = rectSize
                    )
                    drawRect(
                        color = style.wallColor,
                        topLeft = topLeft,
                        size = rectSize,
                        style = Stroke(width = 1.4f)
                    )
                }

                ArchitecturalElementType.COLUMN -> {
                    drawRect(
                        color = Color(0xFFE6E8EB),
                        topLeft = topLeft,
                        size = rectSize
                    )
                    drawRect(
                        color = style.wallColor,
                        topLeft = topLeft,
                        size = rectSize,
                        style = Stroke(width = 1.8f)
                    )
                    drawLine(
                        color = Color(0xFF858585),
                        start = topLeft,
                        end = Offset(topLeft.x + wPx, topLeft.y + dPx),
                        strokeWidth = 1.2f
                    )
                    drawLine(
                        color = Color(0xFF858585),
                        start = Offset(topLeft.x + wPx, topLeft.y),
                        end = Offset(topLeft.x, topLeft.y + dPx),
                        strokeWidth = 1.2f
                    )
                }

                ArchitecturalElementType.OBSTACLE -> {
                    drawRoundRect(
                        color = style.accentColor.copy(alpha = 0.22f),
                        topLeft = topLeft,
                        size = rectSize,
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                    drawRoundRect(
                        color = style.accentColor,
                        topLeft = topLeft,
                        size = rectSize,
                        cornerRadius = CornerRadius(4f, 4f),
                        style = Stroke(width = 1.8f)
                    )
                }
            }

            if (isSelected || isError || isWarning) {
                val highlightColor = when {
                    isError -> style.errorColor
                    isWarning -> style.warningColor
                    else -> style.selectionColor
                }
                drawRect(
                    color = highlightColor,
                    topLeft = Offset(topLeft.x - 4f, topLeft.y - 4f),
                    size = Size(wPx + 8f, dPx + 8f),
                    style = Stroke(width = 2.5f)
                )
            }
        }

        if (isSelected && wPx > 28f && element.type != ArchitecturalElementType.DOOR && element.type != ArchitecturalElementType.WINDOW) {
            drawLabelPill(
                text = element.name,
                center = center,
                textMeasurer = textMeasurer,
                bgColor = style.dimensionBgColor,
                textColor = style.dimensionTextColor
            )
        }
    }

    private fun DrawScope.drawFurnitureItem(
        item: Furniture,
        viewport: ViewportState,
        textMeasurer: TextMeasurer,
        isSelected: Boolean,
        isError: Boolean,
        isWarning: Boolean,
        style: EditorRenderStyle
    ) {
        val center = viewport.worldToScreen(Point2D(item.x, item.y), size)
        val wPx = viewport.metersToPixels(item.width).coerceAtLeast(10f)
        val dPx = viewport.metersToPixels(item.depth).coerceAtLeast(10f)
        val baseColor = Color(item.colorHex)

        rotate(degrees = item.rotation.toFloat(), pivot = center) {
            val topLeft = Offset(center.x - wPx / 2f, center.y - dPx / 2f)
            val rectSize = Size(wPx, dPx)

            if (item.type.isRound) {
                val radius = minOf(wPx, dPx) / 2f
                drawCircle(
                    color = baseColor.copy(alpha = 0.28f),
                    radius = radius,
                    center = center
                )
                drawCircle(
                    color = Color(0xFF3E6B48),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 1.6f)
                )
            } else {
                drawRoundRect(
                    color = baseColor.copy(alpha = if (item.type == FurnitureType.RUG) 0.16f else 0.24f),
                    topLeft = topLeft,
                    size = rectSize,
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawRoundRect(
                    color = style.wallColor.copy(alpha = if (item.type == FurnitureType.RUG) 0.4f else 0.85f),
                    topLeft = topLeft,
                    size = rectSize,
                    cornerRadius = CornerRadius(4f, 4f),
                    style = Stroke(width = if (item.type == FurnitureType.RUG) 1.2f else 1.6f)
                )

                // Схематичные детали вида сверху
                drawFurnitureTopDownDetails(item.type, topLeft, rectSize, style)
            }

            if (isError || isWarning || isSelected) {
                val strokeColor = when {
                    isError -> style.errorColor
                    isWarning -> style.warningColor
                    else -> style.selectionColor
                }
                drawRoundRect(
                    color = strokeColor,
                    topLeft = Offset(topLeft.x - 4f, topLeft.y - 4f),
                    size = Size(wPx + 8f, dPx + 8f),
                    cornerRadius = CornerRadius(5f, 5f),
                    style = Stroke(width = if (isSelected) 2.5f else 2.2f)
                )
            }

            if (isSelected) {
                // Ручка поворота сверху от объекта
                val handlePos = Offset(center.x, topLeft.y - ROTATION_HANDLE_OFFSET_PX)
                drawLine(
                    color = style.selectionColor,
                    start = Offset(center.x, topLeft.y - 4f),
                    end = handlePos,
                    strokeWidth = 1.8f
                )
                drawCircle(
                    color = Color.White,
                    radius = 10f,
                    center = handlePos
                )
                drawCircle(
                    color = style.selectionColor,
                    radius = 10f,
                    center = handlePos,
                    style = Stroke(width = 2.4f)
                )
            }
        }

        // Подпись предмета при достаточном размере на экране
        if (wPx >= 42f && dPx >= 24f) {
            val textStyle = TextStyle(
                color = style.wallColor,
                fontSize = 12.sp
            )
            val measured = textMeasurer.measure(item.name, style = textStyle)
            if (measured.size.width <= wPx - 6f) {
                drawText(
                    textLayoutResult = measured,
                    topLeft = Offset(
                        center.x - measured.size.width / 2f,
                        center.y - measured.size.height / 2f
                    )
                )
            }
        }
    }

    private fun DrawScope.drawFurnitureTopDownDetails(
        type: FurnitureType,
        topLeft: Offset,
        rectSize: Size,
        style: EditorRenderStyle
    ) {
        val w = rectSize.width
        val d = rectSize.height
        val detailColor = style.wallColor.copy(alpha = 0.22f)
        when (type) {
            FurnitureType.STOVE -> {
                // Четыре конфорки
                val r = minOf(w, d) * 0.17f
                for (cx in listOf(0.3f, 0.7f)) for (cy in listOf(0.3f, 0.7f)) {
                    drawCircle(
                        color = detailColor,
                        radius = r,
                        center = Offset(topLeft.x + w * cx, topLeft.y + d * cy),
                        style = Stroke(width = 1.6f)
                    )
                }
            }

            FurnitureType.SINK -> {
                // Чаша мойки и кран
                drawRoundRect(
                    color = detailColor,
                    topLeft = Offset(topLeft.x + w * 0.12f, topLeft.y + d * 0.18f),
                    size = Size(w * 0.62f, d * 0.64f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
                drawCircle(
                    color = detailColor,
                    radius = minOf(w, d) * 0.06f,
                    center = Offset(topLeft.x + w * 0.86f, topLeft.y + d * 0.5f)
                )
            }

            FurnitureType.BATHTUB -> {
                drawRoundRect(
                    color = detailColor,
                    topLeft = Offset(topLeft.x + w * 0.05f, topLeft.y + d * 0.12f),
                    size = Size(w * 0.9f, d * 0.76f),
                    cornerRadius = CornerRadius(minOf(w, d) * 0.3f, minOf(w, d) * 0.3f)
                )
            }

            FurnitureType.SHOWER -> {
                // Диагональ двери и слив
                drawLine(
                    color = detailColor,
                    start = topLeft,
                    end = Offset(topLeft.x + w, topLeft.y + d),
                    strokeWidth = 1.6f
                )
                drawCircle(
                    color = detailColor,
                    radius = minOf(w, d) * 0.07f,
                    center = Offset(topLeft.x + w * 0.5f, topLeft.y + d * 0.5f)
                )
            }

            FurnitureType.TOILET -> {
                // Бачок у стены и чаша
                drawRect(
                    color = detailColor,
                    topLeft = topLeft,
                    size = Size(w, d * 0.28f)
                )
                drawOval(
                    color = detailColor,
                    topLeft = Offset(topLeft.x + w * 0.1f, topLeft.y + d * 0.32f),
                    size = Size(w * 0.8f, d * 0.62f)
                )
            }

            FurnitureType.WASHBASIN -> {
                drawOval(
                    color = detailColor,
                    topLeft = Offset(topLeft.x + w * 0.15f, topLeft.y + d * 0.2f),
                    size = Size(w * 0.7f, d * 0.6f)
                )
            }

            FurnitureType.WASHING_MACHINE, FurnitureType.DISHWASHER -> {
                drawCircle(
                    color = detailColor,
                    radius = minOf(w, d) * 0.3f,
                    center = Offset(topLeft.x + w * 0.5f, topLeft.y + d * 0.55f),
                    style = Stroke(width = 1.6f)
                )
            }

            FurnitureType.SOFA, FurnitureType.ARMCHAIR, FurnitureType.CORNER_SOFA, FurnitureType.RECLINER, FurnitureType.DAYBED -> {
                // Спинка и подлокотники
                drawRect(
                    color = detailColor,
                    topLeft = topLeft,
                    size = Size(w, d * 0.22f)
                )
                drawRect(
                    color = detailColor,
                    topLeft = topLeft,
                    size = Size(w * 0.14f, d)
                )
                drawRect(
                    color = detailColor,
                    topLeft = Offset(topLeft.x + w * 0.86f, topLeft.y),
                    size = Size(w * 0.14f, d)
                )
            }

            FurnitureType.SINGLE_BED, FurnitureType.DOUBLE_BED, FurnitureType.KIDS_BED, FurnitureType.BUNK_BED, FurnitureType.CRIB -> {
                // Подушки у изголовья
                val pillowH = d * 0.2f
                if (type == FurnitureType.DOUBLE_BED) {
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.8f),
                        topLeft = Offset(topLeft.x + w * 0.08f, topLeft.y + d * 0.06f),
                        size = Size(w * 0.38f, pillowH),
                        cornerRadius = CornerRadius(3f, 3f)
                    )
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.8f),
                        topLeft = Offset(topLeft.x + w * 0.54f, topLeft.y + d * 0.06f),
                        size = Size(w * 0.38f, pillowH),
                        cornerRadius = CornerRadius(3f, 3f)
                    )
                } else {
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.8f),
                        topLeft = Offset(topLeft.x + w * 0.12f, topLeft.y + d * 0.06f),
                        size = Size(w * 0.76f, pillowH),
                        cornerRadius = CornerRadius(3f, 3f)
                    )
                }
            }

            FurnitureType.WARDROBE, FurnitureType.DRESSER, FurnitureType.BOOKCASE,
            FurnitureType.SLIDING_WARDROBE, FurnitureType.HALL_WARDROBE, FurnitureType.DISPLAY_CABINET -> {
                drawLine(
                    color = detailColor,
                    start = Offset(topLeft.x, topLeft.y + d * 0.86f),
                    end = Offset(topLeft.x + w, topLeft.y + d * 0.86f),
                    strokeWidth = 1.6f
                )
            }

            else -> Unit
        }
    }

    /**
     * Отрисовка чернового контура при ручном рисовании или предпросмотре (Способ A / B).
     */
    fun DrawScope.drawDraftPolygon(
        points: List<Point2D>,
        isClosed: Boolean,
        selectedVertexIndex: Int?,
        viewport: ViewportState,
        textMeasurer: TextMeasurer,
        hasError: Boolean = false,
        style: EditorRenderStyle = EditorRenderStyle()
    ) {
        if (points.isEmpty()) return

        val screenPts = points.map { viewport.worldToScreen(it, size) }

        if (isClosed && screenPts.size >= 3) {
            val path = Path().apply {
                moveTo(screenPts.first().x, screenPts.first().y)
                for (i in 1 until screenPts.size) {
                    lineTo(screenPts[i].x, screenPts[i].y)
                }
                close()
            }
            drawPath(
                path = path,
                color = if (hasError) style.errorColor.copy(alpha = 0.12f) else style.selectionColor.copy(alpha = 0.12f),
                style = Fill
            )
        }

        val edgeCount = if (isClosed && screenPts.size >= 3) screenPts.size else screenPts.size - 1
        val lineColor = if (hasError) style.errorColor else style.wallColor
        for (i in 0 until edgeCount) {
            val a = points[i]
            val b = points[(i + 1) % points.size]
            val sa = screenPts[i]
            val sb = screenPts[(i + 1) % screenPts.size]
            drawLine(
                color = lineColor,
                start = sa,
                end = sb,
                strokeWidth = 6f,
                cap = StrokeCap.Round
            )
            val len = GeometryMath.distance(a, b)
            if (len > 0.05) {
                val mid = Offset((sa.x + sb.x) / 2f, (sa.y + sb.y) / 2f)
                drawLabelPill(
                    text = String.format(Locale.US, "%.2f м", len),
                    center = mid,
                    textMeasurer = textMeasurer,
                    bgColor = style.dimensionBgColor,
                    textColor = style.dimensionTextColor
                )
            }
        }

        // Вершины
        screenPts.forEachIndexed { idx, pt ->
            val isFirst = idx == 0
            val isSelected = idx == selectedVertexIndex
            val radius = when {
                isSelected -> 15f
                isFirst && !isClosed && screenPts.size >= 3 -> 14f
                else -> 11f
            }
            val fill = when {
                isSelected -> style.selectionColor
                isFirst && !isClosed && screenPts.size >= 3 -> Color(0xFF16A34A)
                else -> Color.White
            }
            val stroke = when {
                isFirst && !isClosed && screenPts.size >= 3 -> Color(0xFF15803D)
                else -> style.selectionColor
            }
            drawCircle(color = fill, radius = radius, center = pt)
            drawCircle(color = stroke, radius = radius, center = pt, style = Stroke(width = 3f))
        }
    }

    private fun DrawScope.drawLabelPill(
        text: String,
        center: Offset,
        textMeasurer: TextMeasurer,
        bgColor: Color,
        textColor: Color
    ) {
        val measured = textMeasurer.measure(
            text = text,
            style = TextStyle(
                color = textColor,
                fontSize = 12.sp,
                fontFeatureSettings = "tnum"
            )
        )
        val padH = 5f
        val padV = 2.5f
        val pillW = measured.size.width + padH * 2f
        val pillH = measured.size.height + padV * 2f
        val topLeft = Offset(center.x - pillW / 2f, center.y - pillH / 2f)
        drawRoundRect(
            color = bgColor,
            topLeft = topLeft,
            size = Size(pillW, pillH),
            cornerRadius = CornerRadius(4f, 4f)
        )
        drawRoundRect(
            color = Color(0xFFDADCE0),
            topLeft = topLeft,
            size = Size(pillW, pillH),
            cornerRadius = CornerRadius(4f, 4f),
            style = Stroke(width = 1f)
        )
        drawText(
            textLayoutResult = measured,
            topLeft = Offset(topLeft.x + padH, topLeft.y + padV)
        )
    }
}
