package com.ibrohimapk3.roomplanner.presentation.create_room

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PanTool
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.ibrohimapk3.roomplanner.core.ui.ArchDivider
import com.ibrohimapk3.roomplanner.core.ui.ArchFilterChip
import com.ibrohimapk3.roomplanner.core.ui.ArchPrimaryButton
import com.ibrohimapk3.roomplanner.core.ui.ArchSecondaryButton
import com.ibrohimapk3.roomplanner.core.ui.ArchSectionHeader
import com.ibrohimapk3.roomplanner.core.ui.ArchSurfacePanel
import com.ibrohimapk3.roomplanner.core.ui.ArchTokens
import com.ibrohimapk3.roomplanner.core.ui.ArchToolIconButton
import com.ibrohimapk3.roomplanner.core.ui.ArchTopBar
import com.ibrohimapk3.roomplanner.core.ui.DecimalInputField
import com.ibrohimapk3.roomplanner.core.ui.archTextFieldColors
import com.ibrohimapk3.roomplanner.core.ui.detectEditorCanvasGestures
import com.ibrohimapk3.roomplanner.core.ui.formatMeters
import com.ibrohimapk3.roomplanner.ui.theme.ArchBackground
import com.ibrohimapk3.roomplanner.ui.theme.ArchDivider
import com.ibrohimapk3.roomplanner.ui.theme.ArchError
import com.ibrohimapk3.roomplanner.ui.theme.ArchSelection
import com.ibrohimapk3.roomplanner.ui.theme.ArchSurface
import com.ibrohimapk3.roomplanner.ui.theme.ArchSurfaceSubtle
import com.ibrohimapk3.roomplanner.ui.theme.ArchTextPrimary
import com.ibrohimapk3.roomplanner.ui.theme.ArchTextSecondary

@Composable
fun CreateRoomScreen(
    viewModel: CreateRoomViewModel,
    onNavigateBack: () -> Unit,
    onRoomCreated: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()



    Scaffold(
        containerColor = ArchBackground,
        topBar = {
            ArchTopBar(
                title = "Новое помещение",
                subtitle = state.mode.title,
                onNavigateBack = onNavigateBack,
                actions = {
                    Button(
                        onClick = { viewModel.createAndSaveRoom(onRoomCreated) },
                        enabled = state.validationResult.isValid && !state.isSaving,
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .height(36.dp),
                        shape = RoundedCornerShape(ArchTokens.CornerRadius),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ArchTextPrimary,
                            contentColor = ArchSurface,
                            disabledContainerColor = ArchSurfaceSubtle,
                            disabledContentColor = ArchTextSecondary
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Создать", style = MaterialTheme.typography.labelLarge)
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
                .navigationBarsPadding()
        ) {
            // Переключатель режима: Ввод размеров / Ручное рисование
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ArchSurface)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RoomCreationMode.entries.forEach { mode ->
                    val isSelected = state.mode == mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(ArchTokens.CornerRadius))
                            .background(if (isSelected) ArchTextPrimary else ArchBackground)
                            .border(
                                width = ArchTokens.BorderWidth,
                                color = if (isSelected) ArchTextPrimary else ArchDivider,
                                shape = RoundedCornerShape(ArchTokens.CornerRadius)
                            )
                            .clickable { viewModel.setMode(mode) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode.title,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isSelected) ArchSurface else ArchTextPrimary
                        )
                    }
                }
            }
            ArchDivider()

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
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ArchSurfacePanel(contentPadding = PaddingValues(12.dp)) {
            ArchSectionHeader(title = "Параметры проекта")
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = state.roomName,
                    onValueChange = viewModel::setRoomName,
                    label = {
                        Text(
                            "Название комнаты",
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(ArchTokens.CornerRadius),
                    colors = archTextFieldColors(),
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
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            DimensionsSubMode.entries.forEach { sub ->
                ArchFilterChip(
                    label = sub.title,
                    selected = state.dimensionsSubMode == sub,
                    onClick = { viewModel.setDimensionsSubMode(sub) }
                )
            }
        }

        when (state.dimensionsSubMode) {
            DimensionsSubMode.RECTANGLE -> {
                ArchSurfacePanel {
                    ArchSectionHeader(title = "Габариты прямоугольника")
                    Spacer(modifier = Modifier.height(10.dp))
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

        Spacer(modifier = Modifier.height(20.dp))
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

    ArchSurfacePanel(contentPadding = PaddingValues(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isClosed) "Площадь: ${formatMeters(area)} м²" else "Незамкнутый контур",
                style = MaterialTheme.typography.titleSmall,
                color = ArchTextPrimary
            )
            Text(
                text = "Углов: ${points.size}",
                style = MaterialTheme.typography.labelMedium,
                color = ArchTextSecondary,
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(196.dp)
                .clip(RoundedCornerShape(ArchTokens.CornerRadius))
                .background(ArchBackground)
                .border(
                    ArchTokens.BorderWidth,
                    ArchDivider,
                    RoundedCornerShape(ArchTokens.CornerRadius)
                )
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
                color = ArchError
            )
        } else if (sideLengths.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Стороны: " + sideLengths.mapIndexed { idx, len ->
                    "${idx + 1}: ${formatMeters(len)} м"
                }.joinToString(" • "),
                style = MaterialTheme.typography.bodySmall,
                color = ArchTextSecondary
            )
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
    ArchSurfacePanel {
        ArchSectionHeader(title = "Шаблоны и координаты углов", trailing = "${rows.size} угл.")
        Spacer(modifier = Modifier.height(10.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ArchSecondaryButton(text = "Треугольник", onClick = { onApplyPreset("TRIANGLE") })
            ArchSecondaryButton(text = "Трапеция", onClick = { onApplyPreset("TRAPEZOID") })
            ArchSecondaryButton(text = "Г-образная", onClick = { onApplyPreset("L_SHAPE") })
            ArchSecondaryButton(text = "5 углов", onClick = { onApplyPreset("PENTAGON") })
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Углов: ${rows.size}",
                style = MaterialTheme.typography.bodyMedium,
                color = ArchTextPrimary
            )
            Spacer(modifier = Modifier.weight(1f))
            ArchSecondaryButton(
                text = "-1 угол",
                onClick = { onSetCornerCount(rows.size - 1) },
                enabled = rows.size > 3
            )
            ArchSecondaryButton(
                text = "+1 угол",
                onClick = { onSetCornerCount(rows.size + 1) },
                enabled = rows.size < 16
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rows.forEachIndexed { index, row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "P${index + 1}",
                        style = MaterialTheme.typography.labelLarge,
                        color = ArchTextSecondary,
                        modifier = Modifier.width(26.dp)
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
                        enabled = rows.size > 3,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = "Удалить вершину",
                            tint = if (rows.size > 3) ArchTextSecondary else ArchTextSecondary.copy(
                                alpha = 0.35f
                            ),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        ArchSecondaryButton(
            text = "Добавить вершину",
            icon = Icons.Outlined.Add,
            onClick = onAddVertex,
            modifier = Modifier.fillMaxWidth()
        )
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
    ArchSurfacePanel {
        ArchSectionHeader(title = "Последовательность стен и углов")
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Угол поворота задаёт направление следующей стены относительно предыдущей (90° — по часовой, -90° — против). Последняя стена замыкает контур.",
            style = MaterialTheme.typography.bodySmall,
            color = ArchTextSecondary
        )
        Spacer(modifier = Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rows.forEachIndexed { index, row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "С${index + 1}",
                        style = MaterialTheme.typography.labelLarge,
                        color = ArchTextSecondary,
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
                                color = ArchTextSecondary,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = { onRemoveRow(index) },
                        enabled = rows.size > 2,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = "Удалить стену",
                            tint = if (rows.size > 2) ArchTextSecondary else ArchTextSecondary.copy(
                                alpha = 0.35f
                            ),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        if (closingSideLength != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Замыкающая стена рассчитывается автоматически: ${
                    formatMeters(
                        closingSideLength
                    )
                } м",
                style = MaterialTheme.typography.bodySmall,
                color = ArchSelection
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        ArchSecondaryButton(
            text = "Добавить стену",
            icon = Icons.Outlined.Add,
            onClick = onAddRow,
            modifier = Modifier.fillMaxWidth()
        )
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
        // Компактная панель параметров и сетки
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(ArchSurface)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = state.roomName,
                    onValueChange = viewModel::setRoomName,
                    label = { Text("Название", style = MaterialTheme.typography.labelMedium) },
                    singleLine = true,
                    shape = RoundedCornerShape(ArchTokens.CornerRadius),
                    colors = archTextFieldColors(),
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Шаг:",
                    style = MaterialTheme.typography.labelMedium,
                    color = ArchTextSecondary
                )
                listOf(0.1, 0.25, 0.5).forEach { step ->
                    ArchFilterChip(
                        label = "${step}м",
                        selected = state.gridSnapStep == step,
                        useAccentSelection = true,
                        onClick = { viewModel.setGridSnapStep(step) }
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                ArchToolIconButton(
                    icon = Icons.AutoMirrored.Outlined.Undo,
                    contentDescription = "Шаг назад",
                    onClick = viewModel::undoLastDrawnPoint
                )
                ArchToolIconButton(
                    icon = Icons.Outlined.Close,
                    contentDescription = "Очистить",
                    onClick = viewModel::clearDrawnPoints
                )
            }
        }
        ArchDivider()

        // Интерактивный Canvas
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(ArchBackground)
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
                shape = RoundedCornerShape(ArchTokens.CornerRadius),
                color = ArchSurface,
                border = BorderStroke(ArchTokens.BorderWidth, ArchDivider)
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
                    color = ArchTextPrimary,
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
                ArchToolIconButton(
                    selected = state.isPanModeInDraw,
                    onClick = viewModel::toggleDrawPanMode,
                    icon = Icons.Outlined.PanTool,
                    contentDescription = "Режим сдвига"
                )
                ArchToolIconButton(
                    onClick = { viewModel.zoomDrawViewport(1.25f) },
                    icon = Icons.Outlined.ZoomIn,
                    contentDescription = "Увеличить"
                )
                ArchToolIconButton(
                    onClick = { viewModel.zoomDrawViewport(0.8f) },
                    icon = Icons.Outlined.ZoomOut,
                    contentDescription = "Уменьшить"
                )
            }
        }

        // Нижняя панель с замыканием или точной корректировкой сторон
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = ArchSurface
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                ArchDivider()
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
                            color = ArchTextPrimary
                        )

                        if (!state.isDrawClosed && state.drawnPoints.size >= 3) {
                            ArchPrimaryButton(
                                text = "Замкнуть контур",
                                onClick = viewModel::closeDrawnContour
                            )
                        }
                    }

                    if (state.isDrawClosed) {
                        val err = state.validationResult.errorMessage
                        if (err != null) {
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = ArchError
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
}
