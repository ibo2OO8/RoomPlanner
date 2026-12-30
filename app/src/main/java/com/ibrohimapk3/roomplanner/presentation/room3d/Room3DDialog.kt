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
import androidx.compose.runtime.key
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
import com.ibrohimapk3.roomplanner.domain.model.ArchitecturalElementType
import com.ibrohimapk3.roomplanner.domain.model.Furniture
import com.ibrohimapk3.roomplanner.domain.model.Room
import com.ibrohimapk3.roomplanner.domain.render3d.FurnitureMaterialRoles
import com.ibrohimapk3.roomplanner.domain.render3d.FurnitureModelCatalog
import com.ibrohimapk3.roomplanner.domain.render3d.FurnitureStyle
import com.ibrohimapk3.roomplanner.domain.render3d.OrbitCamera
import com.ibrohimapk3.roomplanner.domain.render3d.RoomStyle
import com.ibrohimapk3.roomplanner.domain.render3d.SceneBuilder
import com.ibrohimapk3.roomplanner.domain.render3d.SceneRenderer
import com.ibrohimapk3.roomplanner.domain.render3d.V3
import io.github.sceneview.SceneView
import io.github.sceneview.SurfaceType
import io.github.sceneview.math.Position
import io.github.sceneview.math.Position2
import io.github.sceneview.math.Rotation
import io.github.sceneview.math.Scale
import io.github.sceneview.math.Size
import io.github.sceneview.rememberCameraManipulator
import io.github.sceneview.rememberEnvironment
import io.github.sceneview.rememberEnvironmentLoader
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberMaterialLoader
import io.github.sceneview.rememberModelInstance
import io.github.sceneview.rememberModelLoader
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/** Full-screen room viewer. Detailed GLB mode can be switched to the original lightweight Canvas renderer. */
@Composable
fun Room3DDialog(
    room: Room,
    onDismiss: () -> Unit,
    style: RoomStyle = RoomStyle()
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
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
    var detailed by remember(room.id) { mutableStateOf(true) }
    val minDistance = span * 0.6
    val maxDistance = span * 5.0 + 6.0
    val background = Color.White
    val outline = Color(0x33000000)

    Surface(modifier = Modifier.fillMaxSize(), color = background) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (detailed && room.vertices.size >= 3) {
                FilamentRoomScene(room, style, orbitRadius = (span * 1.8 + 2.5).toFloat())
            } else {
                val path = remember { Path() }
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                camera = camera.orbited(-pan.x * 0.4, pan.y * 0.3)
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
            }

            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Outlined.Close, contentDescription = "Закрыть", tint = Color(0xFF252525))
                }
                Row {
                    TextButton(onClick = { detailed = !detailed }) {
                        Text(
                            text = if (detailed) "Лёгкий" else "Красивый 3D",
                            color = Color(0xFF252525)
                        )
                    }
                    if (!detailed) {
                        TextButton(onClick = { camera = camera.copy(pitchDeg = OrbitCamera.MAX_PITCH) }) {
                            Text("Сверху", color = Color(0xFF252525))
                        }
                        TextButton(onClick = { camera = initialCamera }) {
                            Text("Сброс", color = Color(0xFF252525))
                        }
                    }
                }
            }

            Text(
                text = if (detailed) "Детальные модели · тяните и щипайте для обзора" else "Canvas · тяните и щипайте для обзора",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF444444),
                modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
            )
        }
    }
}

@Composable
private fun FilamentRoomScene(room: Room, style: RoomStyle, orbitRadius: Float) {
    val engine = rememberEngine()
    val modelLoader = rememberModelLoader(engine)
    val materialLoader = rememberMaterialLoader(engine)
    val environmentLoader = rememberEnvironmentLoader(engine)
    val environment = rememberEnvironment(environmentLoader, isOpaque = false)
    val cameraManipulator = rememberCameraManipulator(orbitRadius = orbitRadius)
    val floorMaterial = remember(materialLoader, style.floorColor) {
        materialLoader.createColorInstance(Color(style.floorColor))
    }
    val wallMaterial = remember(materialLoader, style.wallColor) {
        materialLoader.createColorInstance(Color(style.wallColor))
    }
    val cutawayWallHeight = minOf(room.height.toFloat(), 0.85f)

    SceneView(
        modifier = Modifier.fillMaxSize(),
        engine = engine,
        modelLoader = modelLoader,
        materialLoader = materialLoader,
        environmentLoader = environmentLoader,
        environment = environment,
        cameraManipulator = cameraManipulator,
        surfaceType = SurfaceType.TextureSurface,
        isOpaque = false
    ) {
        ShapeNode(
            polygonPath = room.vertices.map { Position2(it.x.toFloat(), it.y.toFloat()) },
            rotation = Rotation(x = -90f),
            materialInstance = floorMaterial
        )

        val vertices = room.vertices
        for (index in vertices.indices) {
            val start = vertices[index]
            val end = vertices[(index + 1) % vertices.size]
            val dx = end.x - start.x
            val dy = end.y - start.y
            val length = kotlin.math.hypot(dx, dy).toFloat()
            if (length <= 0.001f) continue
            CubeNode(
                size = Size(length, cutawayWallHeight, room.wallThickness.toFloat().coerceAtLeast(0.06f)),
                position = Position(
                    x = ((start.x + end.x) / 2).toFloat(),
                    y = cutawayWallHeight / 2,
                    z = -((start.y + end.y) / 2).toFloat()
                ),
                rotation = Rotation(y = Math.toDegrees(atan2(dy, dx)).toFloat()),
                materialInstance = wallMaterial
            )
        }

        for (element in room.architecturalElements) {
            val materialColor = when (element.type) {
                ArchitecturalElementType.DOOR -> Color(0xFF8D6E63)
                ArchitecturalElementType.WINDOW -> Color(0xFF9CD3F2)
                else -> Color(0xFF9E9E9E)
            }
            val elementMaterial = remember(materialLoader, element.id, element.type) {
                materialLoader.createColorInstance(materialColor)
            }
            val height = when (element.type) {
                ArchitecturalElementType.DOOR -> 2.05f
                ArchitecturalElementType.WINDOW -> 1.2f
                else -> 0.9f
            }
            val bottom = if (element.type == ArchitecturalElementType.WINDOW) 0.9f else 0f
            CubeNode(
                size = Size(element.width.toFloat(), height, element.depth.toFloat().coerceAtLeast(0.08f)),
                position = Position(element.x.toFloat(), bottom + height / 2, -element.y.toFloat()),
                rotation = Rotation(y = -element.rotation.toFloat()),
                materialInstance = elementMaterial
            )
        }

        room.furniture.forEach { furniture ->
            val spec = FurnitureModelCatalog.forType(furniture.type)
            val modelInstance = spec?.let { rememberModelInstance(modelLoader, it.asset) }
            if (spec != null && modelInstance != null) {
                val scale = spec.scaleFor(furniture)
                val furnitureStyle = FurnitureStyle(furniture.colorHex.toInt())
                Node(
                    position = Position(furniture.x.toFloat(), furniture.elevation.toFloat(), -furniture.y.toFloat()),
                    rotation = Rotation(y = spec.yawFor(furniture).toFloat()),
                    scale = Scale(scale.x.toFloat(), scale.y.toFloat(), scale.z.toFloat())
                ) {
                    key(furniture.id, furniture.colorHex) {
                        ModelNode(
                            modelInstance = modelInstance,
                            autoAnimate = false,
                            scaleToUnits = 1f,
                            centerOrigin = Position(0f, -1f, 0f),
                            apply = {
                                parts.forEach { part ->
                                    val role = FurnitureMaterialRoles.fromMaterialName(part.materialName.orEmpty())
                                    part.setColor(Color(furnitureStyle.colorFor(role)), keepTexture = true)
                                }
                            }
                        )
                    }
                }
            } else {
                val fallbackMaterial = remember(materialLoader, furniture.colorHex) {
                    materialLoader.createColorInstance(Color(furniture.colorHex.toInt()))
                }
                CubeNode(
                    size = Size(furniture.width.toFloat(), furniture.itemHeight.toFloat(), furniture.depth.toFloat()),
                    position = Position(
                        furniture.x.toFloat(),
                        (furniture.elevation + furniture.itemHeight / 2).toFloat(),
                        -furniture.y.toFloat()
                    ),
                    rotation = Rotation(y = -furniture.rotation.toFloat()),
                    materialInstance = fallbackMaterial
                )
            }
        }
    }
}
