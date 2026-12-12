package com.ibrohimapk3.roomplanner.core.coordinate_system

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.ibrohimapk3.roomplanner.core.geometry.BoundingBox
import com.ibrohimapk3.roomplanner.core.geometry.Point2D
import kotlin.math.roundToLong

/**
 * Состояние камеры рабочей области редактора.
 * Все координаты мира хранятся в метрах; [cameraCenterWorld] указывает мировую точку,
 * находящуюся в центре видимого Canvas.
 */
data class ViewportState(
    val cameraCenterWorld: Point2D = Point2D(2.0, 2.0),
    val basePixelsPerMeter: Float = 90f,
    val zoom: Float = 1f,
    val minZoom: Float = 0.25f,
    val maxZoom: Float = 6.0f
) {
    val pixelsPerMeter: Float
        get() = basePixelsPerMeter * zoom

    fun worldToScreen(world: Point2D, canvasSize: Size): Offset {
        val scale = pixelsPerMeter
        val sx = canvasSize.width / 2f + ((world.x - cameraCenterWorld.x) * scale).toFloat()
        val sy = canvasSize.height / 2f + ((world.y - cameraCenterWorld.y) * scale).toFloat()
        return Offset(sx, sy)
    }

    fun screenToWorld(screen: Offset, canvasSize: Size): Point2D {
        val scale = pixelsPerMeter.toDouble()
        val wx = cameraCenterWorld.x + (screen.x - canvasSize.width / 2f) / scale
        val wy = cameraCenterWorld.y + (screen.y - canvasSize.height / 2f) / scale
        return Point2D(wx, wy)
    }

    fun metersToPixels(meters: Double): Float = (meters * pixelsPerMeter).toFloat()

    fun pixelsToMeters(pixels: Float): Double = pixels.toDouble() / pixelsPerMeter.toDouble()

    fun panByScreenDelta(delta: Offset): ViewportState {
        val scale = pixelsPerMeter.toDouble()
        return copy(
            cameraCenterWorld = Point2D(
                x = cameraCenterWorld.x - delta.x / scale,
                y = cameraCenterWorld.y - delta.y / scale
            )
        )
    }

    fun zoomAroundScreenPoint(
        zoomFactor: Float,
        focalScreenPoint: Offset,
        canvasSize: Size
    ): ViewportState {
        val newZoom = (zoom * zoomFactor).coerceIn(minZoom, maxZoom)
        if (newZoom == zoom) return this
        val worldAtFocus = screenToWorld(focalScreenPoint, canvasSize)
        val newScale = (basePixelsPerMeter * newZoom).toDouble()
        val newCenter = Point2D(
            x = worldAtFocus.x - (focalScreenPoint.x - canvasSize.width / 2f) / newScale,
            y = worldAtFocus.y - (focalScreenPoint.y - canvasSize.height / 2f) / newScale
        )
        return copy(
            cameraCenterWorld = newCenter,
            zoom = newZoom
        )
    }

    fun zoomByFactorCentered(factor: Float): ViewportState {
        val newZoom = (zoom * factor).coerceIn(minZoom, maxZoom)
        return copy(zoom = newZoom)
    }

    fun fitToBounds(
        bounds: BoundingBox,
        canvasSize: Size,
        paddingPx: Float = 110f
    ): ViewportState {
        if (canvasSize.width <= 0f || canvasSize.height <= 0f) return this
        val availWidth = (canvasSize.width - paddingPx * 2f).coerceAtLeast(100f)
        val availHeight = (canvasSize.height - paddingPx * 2f).coerceAtLeast(100f)
        val targetW = bounds.width.coerceAtLeast(1.0)
        val targetH = bounds.depth.coerceAtLeast(1.0)
        val scaleX = availWidth / (targetW * basePixelsPerMeter)
        val scaleY = availHeight / (targetH * basePixelsPerMeter)
        val fittedZoom = minOf(scaleX, scaleY).toFloat().coerceIn(minZoom, maxZoom)
        return copy(
            cameraCenterWorld = Point2D(bounds.centerX, bounds.centerY),
            zoom = fittedZoom
        )
    }

    companion object {
        fun snapToGrid(valueMeters: Double, stepMeters: Double): Double {
            if (stepMeters <= 0.0) return valueMeters
            return (valueMeters / stepMeters).roundToLong() * stepMeters
        }

        fun snapPoint(point: Point2D, stepMeters: Double): Point2D =
            Point2D(snapToGrid(point.x, stepMeters), snapToGrid(point.y, stepMeters))
    }
}
