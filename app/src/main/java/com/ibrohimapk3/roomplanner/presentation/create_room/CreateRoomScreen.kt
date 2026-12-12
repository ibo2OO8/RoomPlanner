package com.ibrohimapk3.roomplanner.presentation.create_room

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import com.ibrohimapk3.roomplanner.core.ui.detectEditorCanvasGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PanTool
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ibrohimapk3.roomplanner.core.coordinate_system.ViewportState
import com.ibrohimapk3.roomplanner.core.drawing.RoomCanvasRenderer.drawAdaptiveGrid
import com.ibrohimapk3.roomplanner.core.drawing.RoomCanvasRenderer.drawDraftPolygon
import com.ibrohimapk3.roomplanner.core.geometry.GeometryMath
import com.ibrohimapk3.roomplanner.core.geometry.Point2D
import com.ibrohimapk3.roomplanner.core.ui.DecimalInputField
import com.ibrohimapk3.roomplanner.core.ui.formatMeters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateRoomScreen(
    viewModel: CreateRoomViewModel,
    onNavigateBack: () -> Unit,
    onRoomCreated: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Новое помещение") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    Button(
                        onClick = { viewModel.createAndSaveRoom(onRoomCreated) },
                        enabled = state.validationResult.isValid && !state.isSaving,
                        modifier = Modifier.padding(end = 8.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Создать")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                RoomCreationMode.entries.forEachIndexed { index, mode ->
                    SegmentedButton(
                        selected = state.mode == mode,
                        onClick = { viewModel.setMode(mode) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = RoomCreationMode.entries.size
                        )
                    ) {
                        Text(mode.title)
                    }
                }
            }

            when (state.mode) {
                RoomCreationMode.DIMENSIONS -> {
                    DimensionsCreationBody(
                        state = state,
                        viewModel = viewModel,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                RoomCreationMode.MANUAL_DRAW -> {
                    ManualDrawCreationBody(
                        state = state,
                        viewModel = viewModel,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DimensionsCreationBody(
    state: CreateRoomUiState,
    viewModel: CreateRoomViewModel,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = state.roomName,
                onValueChange = viewModel::setRoomName,
                label = { Text("Название комнаты") },
                singleLine = true,
                modifier = Modifier.weight(1.4f)
            )
            DecimalInputField(
                value = state.ceilingHeight,
                onValueChange = viewModel::setCeilingHeight,
                label = "Потолок",
                minValue = 1.8,
                maxValue = 10.0,
                modifier = Modifier.weight(1f)
            )
        }

        // Предпросмотр геометрии
        PolygonPreviewCard(
            points = state.activePreviewPoints,
            isClosed = state.isPreviewClosed,
            area = state.previewArea,
            validationMessage = state.validationResult.errorMessage,
            sideLengths = state.previewSideLengths
        )

        // Выбор подрежима ввода размеров
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            DimensionsSubMode.entries.forEach { sub ->
                FilterChip(
                    selected = state.dimensionsSubMode == sub,
                    onClick = { viewModel.setDimensionsSubMode(sub) },
                    label = { Text(sub.title) }
                )
            }
        }

        when (state.dimensionsSubMode) {
            DimensionsSubMode.RECTANGLE -> {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Габариты прямоугольной комнаты",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DecimalInputField(
                                value = state.rectWidth,
                                onValueChange = { viewModel.setRectDimensions(width = it) },
                                label = "Ширина",
                                minValue = 0.5,
                                maxValue = 50.0,
                                modifier = Modifier.weight(1f)
                            )
                            DecimalInputField(
                                value = state.rectDepth,
                                onValueChange = { viewModel.setRectDimensions(depth = it) },
                                label = "Длина",
                                minValue = 0.5,
                                maxValue = 50.0,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            DimensionsSubMode.VERTICES -> {
                VerticesEditorSection(
                    rows = state.vertexRows,
                    onApplyPreset = viewModel::applyPolygonPreset,
                    onSetCornerCount = viewModel::setCornerCount,
                    onUpdateVertex = viewModel::updateVertexRow,
                    onAddVertex = viewModel::addVertexRow,
                    onRemoveVertex = viewModel::removeVertexRow
                )
            }

            DimensionsSubMode.SIDES_AND_ANGLES -> {
                SidesAndAnglesEditorSection(
                    rows = state.sideAngleRows,
                    closingSideLength = state.previewSideLengths.lastOrNull(),
                    onUpdateRow = viewModel::updateSideAngleRow,
                    onAddRow = viewModel::addSideAngleRow,
                    onRemoveRow = viewModel::removeSideAngleRow
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun PolygonPreviewCard(
    points: List<Point2D>,
    isClosed: Boolean,
    area: Double,
    validationMessage: String?,
    sideLengths: List<Double>
) {
    val textMeasurer = rememberTextMeasurer()

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isClosed) "Площадь: ${formatMeters(area)} м²" else "Незамкнутый контур",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Углов: ${points.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                val bounds = GeometryMath.boundingBox(points)
                val viewport = ViewportState().fitToBounds(
                    bounds = bounds,
                    canvasSize = size,
                    paddingPx = 42f
                )
                drawAdaptiveGrid(viewport)
                drawDraftPolygon(
                    points = points,
                    isClosed = isClosed,
                    selectedVertexIndex = null,
                    viewport = viewport,
                    textMeasurer = textMeasurer,
                    hasError = validationMessage != null
                )
            }

            if (validationMessage != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = validationMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            } else if (sideLengths.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Стороны: " + sideLengths.mapIndexed { idx, len ->
                        "${idx + 1}: ${formatMeters(len)} м"
                    }.joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VerticesEditorSection(
    rows: List<VertexInputRow>,
    onApplyPreset: (String) -> Unit,
    onSetCornerCount: (Int) -> Unit,
    onUpdateVertex: (Int, Double?, Double?) -> Unit,
    onAddVertex: () -> Unit,
    onRemoveVertex: (Int) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Шаблоны и число углов",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onApplyPreset("TRIANGLE") }) { Text("Треугольник") }
                OutlinedButton(onClick = { onApplyPreset("TRAPEZOID") }) { Text("Трапеция") }
                OutlinedButton(onClick = { onApplyPreset("L_SHAPE") }) { Text("Г-образная") }
                OutlinedButton(onClick = { onApplyPreset("PENTAGON") }) { Text("5 углов") }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Углов: ${rows.size}", style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.weight(1f))
                OutlinedButton(
                    onClick = { onSetCornerCount(rows.size - 1) },
                    enabled = rows.size > 3
                ) { Text("-1 угол") }
                OutlinedButton(
                    onClick = { onSetCornerCount(rows.size + 1) },
                    enabled = rows.size < 16
                ) { Text("+1 угол") }
            }

            rows.forEachIndexed { index, row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "P${index + 1}",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.width(28.dp)
                    )
                    DecimalInputField(
                        value = row.x,
                        onValueChange = { onUpdateVertex(index, it, null) },
                        label = "X",
                        modifier = Modifier.weight(1f)
                    )
                    DecimalInputField(
                        value = row.y,
                        onValueChange = { onUpdateVertex(index, null, it) },
                        label = "Y",
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { onRemoveVertex(index) },
                        enabled = rows.size > 3
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Удалить вершину")
                    }
                }
            }

            FilledTonalButton(
                onClick = onAddVertex,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Добавить вершину")
            }
        }
    }
}

@Composable
private fun SidesAndAnglesEditorSection(
    rows: List<SideAngleInputRow>,
    closingSideLength: Double?,
    onUpdateRow: (Int, Double?, Double?) -> Unit,
    onAddRow: () -> Unit,
    onRemoveRow: (Int) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Последовательность стен и углов поворота",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Угол поворота задаёт направление следующей стены относительно предыдущей (90° — поворот по часовой, -90° — против). Последняя стена замыкает контур.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            rows.forEachIndexed { index, row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "С${index + 1}",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.width(26.dp)
                    )
                    DecimalInputField(
                        value = row.lengthMeters,
                        onValueChange = { onUpdateRow(index, it, null) },
                        label = "Длина",
                        minValue = 0.2,
                        maxValue = 50.0,
                        modifier = Modifier.weight(1f)
                    )
                    if (index > 0) {
                        DecimalInputField(
                            value = row.turnAngleDegrees,
                            onValueChange = { onUpdateRow(index, null, it) },
                            label = "Поворот",
                            suffix = "°",
                            decimals = 0,
                            minValue = -179.0,
                            maxValue = 179.0,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Box(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Базовая (0°)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = { onRemoveRow(index) },
                        enabled = rows.size > 2
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Удалить стену")
                    }
                }
            }

            if (closingSideLength != null) {
                Text(
                    text = "Замыкающая стена рассчитывается автоматически: ${formatMeters(closingSideLength)} м",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            FilledTonalButton(
                onClick = onAddRow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Добавить стену")
            }
        }
    }
}

@Composable
private fun ManualDrawCreationBody(
    state: CreateRoomUiState,
    viewModel: CreateRoomViewModel,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    var canvasSize by remember { mutableStateOf(Size.Zero) }
    var draggingVertexIndex by remember { mutableStateOf<Int?>(null) }

    Column(modifier = modifier) {
        // Название, высота и шаг сетки
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = state.roomName,
                onValueChange = viewModel::setRoomName,
                label = { Text("Название") },
                singleLine = true,
                modifier = Modifier.weight(1.4f)
            )
            DecimalInputField(
                value = state.ceilingHeight,
                onValueChange = viewModel::setCeilingHeight,
                label = "Высота",
                minValue = 1.8,
                maxValue = 10.0,
                modifier = Modifier.weight(1f)
            )
        }

        // Панель управления сеткой и режимом рисования
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(0.1, 0.25, 0.5).forEach { step ->
                FilterChip(
                    selected = state.gridSnapStep == step,
                    onClick = { viewModel.setGridSnapStep(step) },
                    label = { Text("${step}м") }
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            FilledTonalIconButton(onClick = viewModel::undoLastDrawnPoint) {
                Icon(Icons.AutoMirrored.Outlined.Undo, contentDescription = "Шаг назад")
            }
            FilledTonalIconButton(onClick = viewModel::clearDrawnPoints) {
                Icon(Icons.Outlined.Close, contentDescription = "Очистить")
            }
        }

        // Интерактивный Canvas
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { canvasSize = it.toSize() }
                    .pointerInput(state.isPanModeInDraw) {
                        detectEditorCanvasGestures(
                            onTap = { offset ->
                                if (!state.isPanModeInDraw) {
                                    viewModel.onDrawCanvasTap(offset, canvasSize)
                                }
                            },
                            onDragStart = { startOffset ->
                                draggingVertexIndex = if (state.isPanModeInDraw) {
                                    null
                                } else {
                                    viewModel.startDragVertex(startOffset, canvasSize)
                                }
                            },
                            onDrag = { position, delta ->
                                val idx = draggingVertexIndex
                                if (idx != null && !state.isPanModeInDraw) {
                                    viewModel.dragVertexTo(idx, position, canvasSize)
                                } else {
                                    viewModel.panDrawViewport(delta)
                                }
                            },
                            onDragEnd = {
                                draggingVertexIndex = null
                            },
                            onTransform = { centroid, pan, zoom ->
                                viewModel.panDrawViewport(pan)
                                if (zoom != 1f) {
                                    viewModel.zoomDrawViewport(zoom, centroid, canvasSize)
                                }
                            }
                        )
                    }
            ) {
                drawAdaptiveGrid(state.drawViewport)
                drawDraftPolygon(
                    points = state.drawnPoints,
                    isClosed = state.isDrawClosed,
                    selectedVertexIndex = state.selectedVertexIndex,
                    viewport = state.drawViewport,
                    textMeasurer = textMeasurer,
                    hasError = state.isDrawClosed && !state.validationResult.isValid
                )
            }

            // Подсказка сверху
            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                tonalElevation = 2.dp
            ) {
                val hint = when {
                    state.isPanModeInDraw -> "Режим перемещения и масштаба поля"
                    state.drawnPoints.isEmpty() -> "Коснитесь сетки, чтобы поставить первую точку"
                    !state.isDrawClosed && state.drawnPoints.size < 3 -> "Добавьте ещё точки (минимум 3)"
                    !state.isDrawClosed -> "Нажмите на зелёную первую точку или «Замкнуть»"
                    else -> "Перетаскивайте вершины или скорректируйте длины ниже"
                }
                Text(
                    text = hint,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            // Кнопки масштаба и Pan в правом нижнем углу
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilledTonalIconButton(onClick = viewModel::toggleDrawPanMode) {
                    Icon(
                        Icons.Outlined.PanTool,
                        contentDescription = "Режим сдвига",
                        tint = if (state.isPanModeInDraw) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                FilledTonalIconButton(onClick = { viewModel.zoomDrawViewport(1.25f) }) {
                    Icon(Icons.Outlined.ZoomIn, contentDescription = "Увеличить")
                }
                FilledTonalIconButton(onClick = { viewModel.zoomDrawViewport(0.8f) }) {
                    Icon(Icons.Outlined.ZoomOut, contentDescription = "Уменьшить")
                }
            }
        }

        // Нижняя панель с замыканием или точной корректировкой сторон
        Surface(
            modifier = Modifier.fillMaxWidth(),
            tonalElevation = 2.dp
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (state.isDrawClosed) {
                            "Площадь: ${formatMeters(state.previewArea)} м²"
                        } else {
                            "Точек: ${state.drawnPoints.size}"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )

                    if (!state.isDrawClosed && state.drawnPoints.size >= 3) {
                        Button(onClick = viewModel::closeDrawnContour) {
                            Text("Замкнуть контур")
                        }
                    }
                }

                if (state.isDrawClosed) {
                    val err = state.validationResult.errorMessage
                    if (err != null) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    // Отдельные поля корректировки длин сторон
                    val lengths = state.previewSideLengths
                    if (lengths.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(112.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            lengths.chunked(2).forEachIndexed { rowIdx, chunk ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    chunk.forEachIndexed { colIdx, len ->
                                        val wallIdx = rowIdx * 2 + colIdx
                                        DecimalInputField(
                                            value = len,
                                            onValueChange = { newLen ->
                                                viewModel.resizeDrawnSide(wallIdx, newLen)
                                            },
                                            label = "Стена ${wallIdx + 1}",
                                            minValue = 0.2,
                                            maxValue = 50.0,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (chunk.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
