package com.ibrohimapk3.roomplanner.presentation.room3d

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ibrohimapk3.roomplanner.domain.model.Room
import com.ibrohimapk3.roomplanner.domain.render3d.OrbitCamera
import com.ibrohimapk3.roomplanner.domain.render3d.RoomStyle
import com.ibrohimapk3.roomplanner.domain.render3d.SceneBuilder
import com.ibrohimapk3.roomplanner.domain.render3d.SceneRenderer
import com.ibrohimapk3.roomplanner.domain.render3d.V3
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * Полноэкранный 3D-просмотр комнаты (только просмотр): вращение одним пальцем, приближение щипком.
 * Рисуется обычным Compose Canvas, без внешних 3D-библиотек.
 */
@Composable
fun Room3DDialog(
    room: Room,
    onDismiss: () -> Unit,
    style: RoomStyle = RoomStyle()
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Room3DContent(room = room, style = style, onClose = onDismiss)
    }
}

@Composable
private fun Room3DContent(room: Room, style: RoomStyle, onClose: () -> Unit) {
    val minX = room.vertices.minOfOrNull { it.x } ?: 0.0
    val maxX = room.vertices.maxOfOrNull { it.x } ?: 1.0
    val minY = room.vertices.minOfOrNull { it.y } ?: 0.0
    val maxY = room.vertices.maxOfOrNull { it.y } ?: 1.0
    val span = max(maxX - minX, maxY - minY).coerceAtLeast(1.0)
    val initialCamera = OrbitCamera(
        yawDeg = -60.0,
        pitchDeg = 45.0,
        distance = span * 1.9 + 2.0,
        target = V3((minX + maxX) / 2, -(minY + maxY) / 2, 0.8)
    )
    var camera by remember(room.id) { mutableStateOf(initialCamera) }
    val minDistance = span * 0.6
    val maxDistance = span * 5.0 + 6.0

    val background = MaterialTheme.colorScheme.surfaceVariant
    val outline = Color(0x33000000)

    Surface(modifier = Modifier.fillMaxSize(), color = background) {
        Box(modifier = Modifier.fillMaxSize()) {
            val path = remember { Path() }
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            camera = camera
                                .orbited(-pan.x * 0.4, pan.y * 0.3)
                                .zoomed(zoom.toDouble(), minDistance, maxDistance)
                        }
                    }
            ) {
                val yaw = Math.toRadians(camera.yawDeg)
                val faces = SceneBuilder.build(room, style, cos(yaw), sin(yaw))
                val polys = SceneRenderer.render(faces, camera, size.width, size.height)
                for (poly in polys) {
                    if (poly.xs.size < 3) continue
                    path.reset()
                    path.moveTo(poly.xs[0], poly.ys[0])
                    for (i in 1 until poly.xs.size) path.lineTo(poly.xs[i], poly.ys[i])
                    path.close()
                    drawPath(path, Color(poly.color))
                    drawPath(path, outline, style = Stroke(width = 1f))
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Outlined.Close, contentDescription = "Закрыть")
                }
                Row {
                    TextButton(onClick = { camera = camera.copy(pitchDeg = OrbitCamera.MAX_PITCH) }) {
                        Text("Сверху")
                    }
                    TextButton(onClick = { camera = initialCamera }) {
                        Text("Сброс")
                    }
                }
            }

            Text(
                text = "Тяните — вращать, щипок — приближать",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
            )
        }
    }
}
