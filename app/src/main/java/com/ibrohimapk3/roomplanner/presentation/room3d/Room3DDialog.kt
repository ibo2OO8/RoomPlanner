package com.ibrohimapk3.roomplanner.presentation.room3d

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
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
import com.google.android.filament.MaterialInstance
import com.google.android.filament.gltfio.FilamentAsset
import com.google.android.filament.gltfio.FilamentInstance
import com.ibrohimapk3.roomplanner.domain.model.ArchitecturalElementType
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
import io.github.sceneview.rememberModelLoader
import kotlinx.coroutines.CancellationException
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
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
    val boundsCenterX = (minX + maxX) / 2.0
    val boundsCenterY = (minY + maxY) / 2.0
    val signedAreaTwice = room.vertices.indices.sumOf { index ->
        val current = room.vertices[index]
        val next = room.vertices[(index + 1) % room.vertices.size]
        current.x * next.y - next.x * current.y
    }
    val centerX = if (kotlin.math.abs(signedAreaTwice) > 1e-9) {
        room.vertices.indices.sumOf { index ->
            val current = room.vertices[index]
            val next = room.vertices[(index + 1) % room.vertices.size]
            (current.x + next.x) * (current.x * next.y - next.x * current.y)
        } / (3.0 * signedAreaTwice)
    } else boundsCenterX
    val centerY = if (kotlin.math.abs(signedAreaTwice) > 1e-9) {
        room.vertices.indices.sumOf { index ->
            val current = room.vertices[index]
            val next = room.vertices[(index + 1) % room.vertices.size]
            (current.y + next.y) * (current.x * next.y - next.x * current.y)
        } / (3.0 * signedAreaTwice)
    } else boundsCenterY
    val span = max(maxX - minX, maxY - minY).coerceAtLeast(1.0)
    val initialCamera = OrbitCamera(
        yawDeg = -60.0,
        pitchDeg = 45.0,
        distance = span * 1.9 + 2.0,
        target = V3(centerX, -centerY, 0.8)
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
                FilamentRoomScene(
                    room = room,
                    style = style,
                    orbitRadius = (span * 1.8 + 2.5).toFloat(),
                    roomCenterX = centerX.toFloat(),
                    roomCenterY = centerY.toFloat()
                )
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
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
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
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
            )
        }
    }
}

@Composable
private fun FilamentRoomScene(
    room: Room,
    style: RoomStyle,
    orbitRadius: Float,
    roomCenterX: Float,
    roomCenterY: Float
) {
    val engine = rememberEngine()
    val modelLoader = rememberModelLoader(engine)
    val materialLoader = rememberMaterialLoader(engine)
    val environmentLoader = rememberEnvironmentLoader(engine)
    val environment = rememberEnvironment(environmentLoader, isOpaque = false)
    val cameraManipulator = rememberCameraManipulator(
        orbitRadius = orbitRadius,
        targetPosition = Position(0f, 0.55f, 0f)
    )

    // Кэшируем материалы по цвету и освобождаем их при закрытии 3D-окна
    val materialCache = remember(materialLoader) { mutableMapOf<Color, MaterialInstance>() }
    fun materialFor(color: Color): MaterialInstance =
        materialCache.getOrPut(color) { materialLoader.createColorInstance(color) }

    val floorMaterial = remember(materialLoader, style.floorColor) { materialFor(Color(style.floorColor)) }
    val wallMaterial = remember(materialLoader, style.wallColor) { materialFor(Color(style.wallColor)) }
    val cutawayWallHeight = minOf(room.height.toFloat(), 0.85f)

    // Группируем мебель по уникальному GLB-файлу, чтобы загружать и хранить текстуры на GPU один раз на тип
    val assetGroups = remember(room.furniture) {
        room.furniture.mapNotNull { furniture ->
            val spec = FurnitureModelCatalog.forType(furniture.type) ?: return@mapNotNull null
            spec.asset to furniture
        }.groupBy(keySelector = { it.first }, valueTransform = { it.second })
    }
    val assetKey = remember(assetGroups) {
        assetGroups.entries.sortedBy { it.key }.joinToString("|") { (asset, items) ->
            "$asset:${items.map { it.id }.sorted().joinToString(",")}"
        }
    }

    val loadedInstances = remember(modelLoader, assetKey) { mutableStateMapOf<String, FilamentInstance>() }
    val loadedAssets = remember(modelLoader, assetKey) { mutableListOf<FilamentAsset>() }
    var totalGroups by remember(assetKey) { mutableIntStateOf(assetGroups.size) }
    var finishedGroups by remember(assetKey) { mutableIntStateOf(0) }
    var isLoadingModels by remember(assetKey) { mutableStateOf(assetGroups.isNotEmpty()) }
    var failedGroups by remember(assetKey) { mutableIntStateOf(0) }

    DisposableEffect(modelLoader, assetKey) {
        onDispose {
            loadedInstances.clear()
            loadedAssets.forEach { asset ->
                runCatching { modelLoader.destroyModel(asset) }
            }
            loadedAssets.clear()
        }
    }

    DisposableEffect(materialLoader) {
        onDispose {
            materialCache.clear()
        }
    }

    LaunchedEffect(modelLoader, assetKey) {
        val entries = assetGroups.entries.toList()
        totalGroups = entries.size
        finishedGroups = 0
        failedGroups = 0
        isLoadingModels = entries.isNotEmpty()

        for ((assetPath, items) in entries) {
            try {
                // Загружаем модель асинхронно и переиспользуем один GLB для одинаковых предметов
                val instances = modelLoader.loadInstancedModel(fileLocation = assetPath, count = items.size)
                if (instances.isNullOrEmpty()) {
                    failedGroups++
                } else {
                    instances.firstOrNull()?.asset?.let { loadedAssets.add(it) }
                    items.zip(instances).forEach { (item, instance) ->
                        loadedInstances[item.id] = instance
                    }
                    if (instances.size < items.size) {
                        failedGroups++
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                failedGroups++
            } finally {
                finishedGroups++
            }
        }
        isLoadingModels = false
    }

    Box(modifier = Modifier.fillMaxSize()) {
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
                polygonPath = room.vertices.map {
                    Position2((it.x - roomCenterX).toFloat(), (it.y - roomCenterY).toFloat())
                },
                rotation = Rotation(x = -90f),
                materialInstance = floorMaterial
            )

            val vertices = room.vertices
            for (index in vertices.indices) {
                val start = vertices[index]
                val end = vertices[(index + 1) % vertices.size]
                val dx = end.x - start.x
                val dy = end.y - start.y
                val length = hypot(dx, dy).toFloat()
                if (length <= 0.001f) continue
                CubeNode(
                    size = Size(length, cutawayWallHeight, room.wallThickness.toFloat().coerceAtLeast(0.06f)),
                    position = Position(
                        x = ((start.x + end.x) / 2 - roomCenterX).toFloat(),
                        y = cutawayWallHeight / 2,
                        z = (-((start.y + end.y) / 2) + roomCenterY).toFloat()
                    ),
                    rotation = Rotation(y = Math.toDegrees(atan2(dy, dx)).toFloat()),
                    materialInstance = wallMaterial
                )
            }

            for (element in room.architecturalElements) {
                key(element.id) {
                    val materialColor = when (element.type) {
                        ArchitecturalElementType.DOOR -> Color(0xFF8D6E63)
                        ArchitecturalElementType.WINDOW -> Color(0xFF9CD3F2)
                        else -> Color(0xFF9E9E9E)
                    }
                    val elementMaterial = remember(materialLoader, materialColor) {
                        materialFor(materialColor)
                    }
                    // Согласуем высоту дверей и окон со срезом стен, чтобы они не «висели» в воздухе
                    val (bottom, height) = when (element.type) {
                        ArchitecturalElementType.DOOR -> 0f to cutawayWallHeight
                        ArchitecturalElementType.WINDOW -> {
                            val winBottom = cutawayWallHeight * 0.42f
                            winBottom to (cutawayWallHeight * 0.48f).coerceAtLeast(0.18f)
                        }
                        else -> 0f to minOf(room.height.toFloat(), 0.9f)
                    }
                    CubeNode(
                        size = Size(element.width.toFloat(), height, element.depth.toFloat().coerceAtLeast(0.08f)),
                        position = Position(
                            element.x.toFloat() - roomCenterX,
                            bottom + height / 2,
                            -element.y.toFloat() + roomCenterY
                        ),
                        // Совпадает со знаком поворота стен: +θ вращает +X в сторону -Z (+planY)
                        rotation = Rotation(y = element.rotation.toFloat()),
                        materialInstance = elementMaterial
                    )
                }
            }

            room.furniture.forEach { furniture ->
                key(furniture.id) {
                    val spec = FurnitureModelCatalog.forType(furniture.type)
                    val modelInstance = loadedInstances[furniture.id]
                    if (spec != null && modelInstance != null) {
                        val scale = spec.scaleFor(furniture)
                        val furnitureStyle = FurnitureStyle(furniture.colorHex.toInt())
                        Node(
                            position = Position(
                                furniture.x.toFloat() - roomCenterX,
                                furniture.elevation.toFloat(),
                                -furniture.y.toFloat() + roomCenterY
                            ),
                            rotation = Rotation(y = spec.yawFor(furniture).toFloat()),
                            scale = Scale(scale.x.toFloat(), scale.y.toFloat(), scale.z.toFloat())
                        ) {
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
                    } else {
                        val fallbackMaterial = remember(materialLoader, furniture.colorHex) {
                            materialFor(Color(furniture.colorHex.toInt()))
                        }
                        CubeNode(
                            size = Size(
                                furniture.width.toFloat(),
                                furniture.itemHeight.toFloat(),
                                furniture.depth.toFloat()
                            ),
                            position = Position(
                                furniture.x.toFloat() - roomCenterX,
                                (furniture.elevation + furniture.itemHeight / 2).toFloat(),
                                -furniture.y.toFloat() + roomCenterY
                            ),
                            rotation = Rotation(y = furniture.rotation.toFloat()),
                            materialInstance = fallbackMaterial
                        )
                    }
                }
            }
        }

        // Индикатор асинхронной загрузки детальных 3D-моделей
        AnimatedVisibility(
            visible = isLoadingModels,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(24.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xF2FFFFFF),
                tonalElevation = 4.dp,
                shadowElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.5.dp,
                            color = Color(0xFF252525)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = if (totalGroups > 0) {
                                "Загрузка 3D-моделей: $finishedGroups / $totalGroups"
                            } else {
                                "Подготовка 3D-сцены…"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF252525)
                        )
                    }
                    if (totalGroups > 0) {
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { (finishedGroups.toFloat() / totalGroups.toFloat()).coerceIn(0f, 1f) },
                            modifier = Modifier.width(200.dp),
                            color = Color(0xFF4A90E2),
                            trackColor = Color(0xFFE5E5E5)
                        )
                    }
                }
            }
        }

        if (!isLoadingModels && failedGroups > 0) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xE6FFFFFF),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 44.dp)
            ) {
                Text(
                    text = "Не удалось загрузить моделей: $failedGroups (показаны упрощённые блоки)",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF666666),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}
