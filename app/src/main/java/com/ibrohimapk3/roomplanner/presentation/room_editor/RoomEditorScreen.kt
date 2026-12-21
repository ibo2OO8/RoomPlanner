package com.ibrohimapk3.roomplanner.presentation.room_editor

import androidx.activity.compose.BackHandler
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import com.ibrohimapk3.roomplanner.core.ui.detectEditorCanvasGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.PanTool
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ibrohimapk3.roomplanner.core.drawing.RoomCanvasRenderer.drawAdaptiveGrid
import com.ibrohimapk3.roomplanner.core.drawing.RoomCanvasRenderer.drawRoomScene
import com.ibrohimapk3.roomplanner.core.ui.formatMeters
import com.ibrohimapk3.roomplanner.domain.geometry.GeometryEngine
import com.ibrohimapk3.roomplanner.domain.model.ConstraintSeverity
import com.ibrohimapk3.roomplanner.presentation.ai.AiDesignDialog
import com.ibrohimapk3.roomplanner.presentation.room3d.Room3DDialog
import com.ibrohimapk3.roomplanner.presentation.components.SelectedObjectPropertiesPanel
import com.ibrohimapk3.roomplanner.presentation.furniture.EditorBottomLibraryPanel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoomEditorScreen(
    viewModel: RoomEditorViewModel,
    onNavigateBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val textMeasurer = rememberTextMeasurer()
    var canvasSize by remember { mutableStateOf(Size.Zero) }
    var show3d by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                viewModel.saveNow()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val handleExit = {
        viewModel.onExplicitExitToHome()
        onNavigateBack()
    }
    BackHandler(onBack = handleExit)

    if (state.isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val room = state.room
    if (state.notFound || room == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Проект не найден", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(12.dp))
                Button(onClick = handleExit) { Text("На главный экран") }
            }
        }
        return
    }

    val roomArea = remember(room.vertices) { GeometryEngine.calculateArea(room) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = room.name,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            IconButton(
                                onClick = { viewModel.setRenameDialogVisible(true) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.Edit,
                                    contentDescription = "Переименовать",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Text(
                            text = "${formatMeters(roomArea)} м² • Потолок ${formatMeters(room.height)} м",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = handleExit) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    IconButton(onClick = { show3d = true }) {
                        Icon(Icons.Outlined.ViewInAr, contentDescription = "Показать в 3D")
                    }
                    IconButton(onClick = viewModel::undo, enabled = state.canUndo) {
                        Icon(Icons.AutoMirrored.Outlined.Undo, contentDescription = "Отменить")
                    }
                    IconButton(onClick = viewModel::redo, enabled = state.canRedo) {
                        Icon(Icons.AutoMirrored.Outlined.Redo, contentDescription = "Повторить")
                    }
                    if (state.warnings.isNotEmpty()) {
                        IconButton(onClick = { viewModel.setWarningsDialogVisible(true) }) {
                            BadgedBox(
                                badge = {
                                    Badge { Text("${state.warnings.size}") }
                                }
                            ) {
                                Icon(
                                    Icons.Outlined.WarningAmber,
                                    contentDescription = "Предупреждения",
                                    tint = if (state.warnings.any { it.severity == ConstraintSeverity.ERROR }) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        Color(0xFFD97706)
                                    }
                                )
                            }
                        }
                    }
                    IconButton(onClick = viewModel::saveNow) {
                        Icon(
                            Icons.Outlined.Save,
                            contentDescription = "Сохранить",
                            tint = if (state.hasUnsavedChanges) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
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
            // Основная рабочая область Canvas
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(Color(0xFFF6F7F9))
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { intSize ->
                            val sz = intSize.toSize()
                            canvasSize = sz
                            viewModel.onCanvasSizeReady(sz)
                        }
                        .pointerInput(Unit) {
                            detectEditorCanvasGestures(
                                onTap = { offset ->
                                    viewModel.onCanvasTap(offset, canvasSize)
                                },
                                onDragStart = { startOffset ->
                                    viewModel.onCanvasDragStart(startOffset, canvasSize)
                                },
                                onDrag = { position, delta ->
                                    viewModel.onCanvasDrag(position, delta, canvasSize)
                                },
                                onDragEnd = {
                                    viewModel.onCanvasDragEnd()
                                },
                                onTransform = { centroid, pan, zoom ->
                                    if (zoom != 1f) {
                                        viewModel.zoomBy(zoom, centroid, canvasSize)
                                    }
                                    viewModel.panBy(pan)
                                }
                            )
                        }
                ) {
                    drawAdaptiveGrid(state.viewport)
                    drawRoomScene(
                        room = room,
                        viewport = state.viewport,
                        textMeasurer = textMeasurer,
                        selectedIds = state.selectedIds,
                        errorIds = state.errorAffectedIds,
                        warningIds = state.warningOnlyAffectedIds,
                        showDimensions = state.showDimensions
                    )
                }

                // Верхний левый угол: предупреждения
                if (state.warnings.isNotEmpty()) {
                    val hasError = state.warnings.any { it.severity == ConstraintSeverity.ERROR }
                    Surface(
                        onClick = { viewModel.setWarningsDialogVisible(true) },
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = if (hasError) MaterialTheme.colorScheme.errorContainer
                        else Color(0xFFFEF3C7),
                        tonalElevation = 2.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = if (hasError) MaterialTheme.colorScheme.error else Color(0xFFB45309)
                            )
                            Text(
                                text = "${state.warnings.size} предупр.",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (hasError) MaterialTheme.colorScheme.onErrorContainer else Color(0xFF92400E)
                            )
                        }
                    }
                }

                // Правый верхний угол: переключатели режимов и кнопки масштаба
                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        EditorToggleIconButton(
                            selected = state.isPanMode,
                            onClick = viewModel::togglePanMode,
                            icon = Icons.Outlined.PanTool,
                            contentDescription = "Перемещение поля"
                        )
                        EditorToggleIconButton(
                            selected = state.snapToGrid,
                            onClick = viewModel::toggleSnapToGrid,
                            icon = Icons.Outlined.GridOn,
                            contentDescription = "Привязка к сетке"
                        )
                        EditorToggleIconButton(
                            selected = state.showDimensions,
                            onClick = viewModel::toggleDimensions,
                            icon = Icons.Outlined.Straighten,
                            contentDescription = "Размеры стен"
                        )
                        EditorToggleIconButton(
                            selected = state.isMultiSelectEnabled,
                            onClick = viewModel::toggleMultiSelect,
                            icon = Icons.Outlined.SelectAll,
                            contentDescription = "Мультивыбор"
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilledTonalIconButton(
                            onClick = { viewModel.zoomBy(1.25f) },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(Icons.Outlined.ZoomIn, contentDescription = "Приблизить", modifier = Modifier.size(19.dp))
                        }
                        FilledTonalIconButton(
                            onClick = { viewModel.zoomBy(0.8f) },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(Icons.Outlined.ZoomOut, contentDescription = "Отдалить", modifier = Modifier.size(19.dp))
                        }
                        FilledTonalIconButton(
                            onClick = { viewModel.fitToScreen(canvasSize) },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(Icons.Outlined.CenterFocusStrong, contentDescription = "Вписать комнату", modifier = Modifier.size(19.dp))
                        }
                    }
                }

                // Подсказка размещения снизу над панелью «Мебель / Элементы» (исчезает при выборе объекта)
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.pendingPlacement != null && state.selectedIds.isEmpty(),
                    enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    state.pendingPlacement?.let { pending ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            tonalElevation = 4.dp,
                            shadowElevation = 4.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Нажмите на пустой холст: ${pending.displayName}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                IconButton(
                                    onClick = viewModel::cancelPendingPlacement,
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.Close,
                                        contentDescription = "Отменить размещение",
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }
                }

                // Сворачиваемая панель свойств выбранного объекта поверх нижней части холста
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.selectedIds.isNotEmpty(),
                    enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    SelectedObjectPropertiesPanel(
                        selectedCount = state.selectedIds.size,
                        selectedFurniture = state.primarySelectedFurniture,
                        selectedElement = state.primarySelectedElement,
                        roomWalls = room.walls,
                        isExpanded = state.isPropertiesExpanded,
                        onToggleExpanded = viewModel::togglePropertiesExpanded,
                        onUpdateFurniture = viewModel::updateSelectedFurniture,
                        onRotateFurnitureBy = viewModel::rotateSelectedFurnitureBy,
                        onUpdateElement = viewModel::updateSelectedElement,
                        onDuplicate = viewModel::duplicateSelected,
                        onDelete = viewModel::deleteSelected,
                        onClose = viewModel::clearSelection
                    )
                }
            }

            // Нижняя панель категорий мебели и архитектурных элементов
            EditorBottomLibraryPanel(
                activeTab = state.activeBottomTab,
                selectedCategory = state.selectedFurnitureCategory,
                pendingPlacement = state.pendingPlacement,
                onTabSelected = viewModel::setBottomTab,
                onCategorySelected = viewModel::setFurnitureCategory,
                onAddFurniture = viewModel::selectFurnitureForPlacement,
                onAddArchitecturalElement = viewModel::selectArchitecturalElementForPlacement,
                onAutoArrange = viewModel::autoArrange,
                onAiDesign = viewModel::openAiDesign
            )
        }
    }

    if (state.showWarningsDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.setWarningsDialogVisible(false) },
            title = { Text("Геометрические предупреждения") },
            text = {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.warnings, key = { it.id }) { warning ->
                        val isError = warning.severity == ConstraintSeverity.ERROR
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isError) MaterialTheme.colorScheme.errorContainer
                            else Color(0xFFFEF3C7)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Outlined.WarningAmber,
                                    contentDescription = null,
                                    tint = if (isError) MaterialTheme.colorScheme.error else Color(0xFFB45309),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = warning.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.setWarningsDialogVisible(false) }) {
                    Text("Закрыть")
                }
            }
        )
    }

    if (show3d) {
        Room3DDialog(room = room, onDismiss = { show3d = false })
    }

    state.aiDesign?.let { ai ->
        AiDesignDialog(
            state = ai,
            room = room,
            onRoomTypeSelected = viewModel::setAiRoomType,
            onWishesChanged = viewModel::setAiWishes,
            onGenerate = viewModel::requestAiDesign,
            onApply = viewModel::applyAiVariant,
            onDismiss = viewModel::closeAiDesign
        )
    }

    state.autoArrangeMessage?.let { message ->
        AlertDialog(
            onDismissRequest = viewModel::dismissAutoArrangeMessage,
            title = { Text("Авторасстановка") },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = viewModel::dismissAutoArrangeMessage) {
                    Text("Понятно")
                }
            }
        )
    }

    if (state.showRenameDialog) {
        var draftName by remember(room.name) { mutableStateOf(room.name) }
        AlertDialog(
            onDismissRequest = { viewModel.setRenameDialogVisible(false) },
            title = { Text("Переименовать проект") },
            text = {
                OutlinedTextField(
                    value = draftName,
                    onValueChange = { draftName = it },
                    label = { Text("Название комнаты") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.renameRoom(draftName) }) {
                    Text("Сохранить")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.setRenameDialogVisible(false) }) {
                    Text("Отмена")
                }
            }
        )
    }
}

@Composable
private fun EditorToggleIconButton(
    selected: Boolean,
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String
) {
    FilledTonalIconButton(
        onClick = onClick,
        modifier = Modifier.size(38.dp),
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
            contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSurface
        )
    ) {
        Icon(icon, contentDescription = contentDescription, modifier = Modifier.size(19.dp))
    }
}
