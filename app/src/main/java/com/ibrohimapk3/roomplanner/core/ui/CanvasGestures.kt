package com.ibrohimapk3.roomplanner.core.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.positionChange
import kotlin.math.hypot

/**
 * Единый обработчик жестов Canvas без конфликта между tap, 1-пальцевым drag и 2-пальцевым pinch-zoom/pan.
 */
suspend fun PointerInputScope.detectEditorCanvasGestures(
    onTap: (Offset) -> Unit,
    onDragStart: (Offset) -> Unit,
    onDrag: (position: Offset, delta: Offset) -> Unit,
    onDragEnd: () -> Unit,
    onTransform: (centroid: Offset, pan: Offset, zoom: Float) -> Unit
) {
    val touchSlop = viewConfiguration.touchSlop
    awaitEachGesture {
        val firstDown = awaitFirstDown(requireUnconsumed = false)
        var isMultiTouch = false
        var dragStarted = false
        var totalMove = 0f
        var prevCentroid = Offset.Zero
        var prevSpan = 0f
        var hadTwoPointers = false

        while (true) {
            val event = awaitPointerEvent()
            val pressed = event.changes.filter { it.pressed }
            if (pressed.isEmpty()) {
                break
            }

            if (pressed.size >= 2) {
                if (dragStarted) {
                    onDragEnd()
                    dragStarted = false
                }
                isMultiTouch = true

                val cX = pressed.map { it.position.x }.average().toFloat()
                val cY = pressed.map { it.position.y }.average().toFloat()
                val centroid = Offset(cX, cY)

                var spanSum = 0f
                for (p in pressed) {
                    spanSum += hypot(p.position.x - centroid.x, p.position.y - centroid.y)
                }
                val span = spanSum / pressed.size

                if (hadTwoPointers && prevSpan > 1f) {
                    val pan = centroid - prevCentroid
                    val zoom = if (span > 1f) span / prevSpan else 1f
                    onTransform(centroid, pan, zoom)
                }
                prevCentroid = centroid
                prevSpan = span
                hadTwoPointers = true
                pressed.forEach { it.consume() }
            } else if (!isMultiTouch) {
                val change = pressed.first()
                val delta = change.positionChange()
                totalMove += delta.getDistance()
                if (!dragStarted && totalMove > touchSlop) {
                    dragStarted = true
                    onDragStart(firstDown.position)
                }
                if (dragStarted) {
                    onDrag(change.position, delta)
                    change.consume()
                }
            }
        }

        if (dragStarted) {
            onDragEnd()
        } else if (!isMultiTouch && totalMove <= touchSlop) {
            onTap(firstDown.position)
        }
    }
}
