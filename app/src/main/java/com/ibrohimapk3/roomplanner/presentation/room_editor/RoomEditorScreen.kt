package com.ibrohimapk3.roomplanner.presentation.room_editor

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.PanTool
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ibrohimapk3.roomplanner.core.drawing.RoomCanvasRenderer.drawAdaptiveGrid
import com.ibrohimapk3.roomplanner.core.drawing.RoomCanvasRenderer.drawRoomScene
import com.ibrohimapk3.roomplanner.core.export.RoomPlanExporter
import com.ibrohimapk3.roomplanner.core.export.RoomPlanFormat
import com.ibrohimapk3.roomplanner.core.ui.ArchDivider
import com.ibrohimapk3.roomplanner.core.ui.ArchPrimaryButton
import com.ibrohimapk3.roomplanner.core.ui.ArchTokens
import com.ibrohimapk3.roomplanner.core.ui.ArchToolIconButton
import com.ibrohimapk3.roomplanner.core.ui.ArchTopBar
import com.ibrohimapk3.roomplanner.core.ui.archTextFieldColors
import com.ibrohimapk3.roomplanner.core.ui.detectEditorCanvasGestures
import com.ibrohimapk3.roomplanner.core.ui.formatMeters
import com.ibrohimapk3.roomplanner.domain.geometry.GeometryEngine
import com.ibrohimapk3.roomplanner.domain.model.ConstraintSeverity
import com.ibrohimapk3.roomplanner.presentation.ai.AiDesignDialog
import com.ibrohimapk3.roomplanner.presentation.room3d.Room3DDialog
import com.ibrohimapk3.roomplanner.presentation.components.SelectedObjectPropertiesPanel
import com.ibrohimapk3.roomplanner.presentation.furniture.EditorBottomLibraryPanel
import com.ibrohimapk3.roomplanner.ui.theme.ArchBackground
import com.ibrohimapk3.roomplanner.ui.theme.ArchDivider
import com.ibrohimapk3.roomplanner.ui.theme.ArchError
import com.ibrohimapk3.roomplanner.ui.theme.ArchErrorContainer
import com.ibrohimapk3.roomplanner.ui.theme.ArchSelection
import com.ibrohimapk3.roomplanner.ui.theme.ArchSelectionTint
import com.ibrohimapk3.roomplanner.ui.theme.ArchSurface
import com.ibrohimapk3.roomplanner.ui.theme.ArchTextPrimary
import com.ibrohimapk3.roomplanner.ui.theme.ArchTextSecondary
import com.ibrohimapk3.roomplanner.ui.theme.ArchWarning
import com.ibrohimapk3.roomplanner.ui.theme.ArchWarningContainer
import kotlinx.coroutines.launch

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
    var showExportMenu by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ArchBackground),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = ArchTextPrimary)
        }
        return
    }

    val room = state.room
    if (state.notFound || room == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ArchBackground),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Проект не найден",
                    style = MaterialTheme.typography.titleMedium,
                    color = ArchTextPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))
                ArchPrimaryButton(text = "На главный экран", onClick = handleExit)
            }
        }
        return
    }

    val roomArea = remember(room.vertices) { GeometryEngine.calculateArea(room) }

    Scaffold(
        containerColor = ArchBackground,
        topBar = {
            ArchTopBar(
                title = room.name,
                subtitle = "${formatMeters(roomArea)} м²  •  h ${formatMeters(room.height)} м",
                onNavigateBack = handleExit,
                onTitleClick = { viewModel.setRenameDialogVisible(true) },
                titleTrailing = {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Переименовать",
                        modifier = Modifier.size(14.dp),
                        tint = ArchTextSecondary
                    )
                },
                actions = {
                    Box {
                        IconButton(
                            onClick = { showExportMenu = true },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Share,
                                contentDescription = "Экспорт плана",
                                tint = ArchTextPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = showExportMenu,
                            onDismissRequest = { showExportMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("PNG с размерами") },
                                onClick = {
                                    showExportMenu = false
                                    coroutineScope.launch {
                                        runCatching {
                                            val file = RoomPlanExporter.export(context, room, RoomPlanFormat.PNG)
                                            RoomPlanExporter.share(context, file, RoomPlanFormat.PNG)
                                        }.onFailure {
                                            Toast.makeText(context, "Не удалось создать PNG", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("PDF с размерами") },
                                onClick = {
                                    showExportMenu = false
                                    coroutineScope.launch {
                                        runCatching {
                                            val file = RoomPlanExporter.export(context, room, RoomPlanFormat.PDF)
                                            RoomPlanExporter.share(context, file, RoomPlanFormat.PDF)
                                        }.onFailure {
                                            Toast.makeText(context, "Не удалось создать PDF", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            )
                        }
                    }
                    IconButton(
                        onClick = { show3d = true },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.Outlined.ViewInAr,
                            contentDescription = "Показать в 3D",
                            tint = ArchTextPrimary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = viewModel::undo,
                        enabled = state.canUndo,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Outlined.Undo,
                            contentDescription = "Отменить",
                            tint = if (state.canUndo) ArchTextPrimary else ArchTextSecondary.copy(alpha = 0.4f),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = viewModel::redo,
                        enabled = state.canRedo,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Outlined.Redo,
                            contentDescription = "Повторить",
                            tint = if (state.canRedo) ArchTextPrimary else ArchTextSecondary.copy(alpha = 0.4f),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = viewModel::saveNow,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Save,
                            contentDescription = "Сохранить",
                            tint = if (state.hasUnsavedChanges) ArchSelection else ArchTextSecondary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
        ) {
            // Основная рабочая область 2D-редактора
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(ArchBackground)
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

                // Верхний левый угол: компактная плашка предупреждений
                if (state.warnings.isNotEmpty()) {
                    val hasError = state.warnings.any { it.severity == ConstraintSeverity.ERROR }
                    Surface(
                        onClick = { viewModel.setWarningsDialogVisible(true) },
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp),
                        shape = RoundedCornerShape(ArchTokens.CornerRadius),
                        color = if (hasError) ArchErrorContainer else ArchWarningContainer,
                        border = BorderStroke(
                            ArchTokens.BorderWidth,
                            if (hasError) ArchError.copy(alpha = 0.35f) else ArchWarning.copy(alpha = 0.35f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                                tint = if (hasError) ArchError else ArchWarning
                            )
                            Text(
                                text = "${state.warnings.size} предупр.",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (hasError) ArchError else ArchWarning
                            )
                        }
                    }
                }

                // Правый верхний угол: минималистичные инструменты холста и масштаб
                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ArchToolIconButton(
                            selected = state.isPanMode,
                            onClick = viewModel::togglePanMode,
                            icon = Icons.Outlined.PanTool,
                            contentDescription = "Перемещение поля"
                        )
                        ArchToolIconButton(
                            selected = state.snapToGrid,
                            onClick = viewModel::toggleSnapToGrid,
                            icon = Icons.Outlined.GridOn,
                            contentDescription = "Привязка к сетке"
                        )
                        ArchToolIconButton(
                            selected = state.showDimensions,
                            onClick = viewModel::toggleDimensions,
                            icon = Icons.Outlined.Straighten,
                            contentDescription = "Размеры стен"
                        )
                        ArchToolIconButton(
                            selected = state.isMultiSelectEnabled,
                            onClick = viewModel::toggleMultiSelect,
                            icon = Icons.Outlined.SelectAll,
                            contentDescription = "Мультивыбор"
                        )
                    }

                    // Сгруппированная вертикальная панель масштабирования
                    Surface(
                        shape = RoundedCornerShape(ArchTokens.CornerRadius),
                        color = ArchSurface,
                        border = BorderStroke(ArchTokens.BorderWidth, ArchDivider)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            ZoomStripButton(
                                icon = Icons.Outlined.ZoomIn,
                                contentDescription = "Приблизить",
                                onClick = { viewModel.zoomBy(1.25f) }
                            )
                            ArchDivider(modifier = Modifier.width(36.dp))
                            ZoomStripButton(
                                icon = Icons.Outlined.ZoomOut,
                                contentDescription = "Отдалить",
                                onClick = { viewModel.zoomBy(0.8f) }
                            )
                            ArchDivider(modifier = Modifier.width(36.dp))
                            ZoomStripButton(
                                icon = Icons.Outlined.CenterFocusStrong,
                                contentDescription = "Вписать комнату",
                                onClick = { viewModel.fitToScreen(canvasSize) }
                            )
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
                            shape = RoundedCornerShape(ArchTokens.CornerRadius),
                            color = ArchSelectionTint,
                            border = BorderStroke(ArchTokens.BorderWidth, ArchSelection),
                            shadowElevation = 2.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 5.dp, bottom = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Нажмите на пустой холст: ${pending.displayName}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ArchTextPrimary
                                )
                                IconButton(
                                    onClick = viewModel::cancelPendingPlacement,
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.Close,
                                        contentDescription = "Отменить размещение",
                                        modifier = Modifier.size(16.dp),
                                        tint = ArchSelection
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
            containerColor = ArchSurface,
            shape = RoundedCornerShape(ArchTokens.CornerRadiusLarge),
            title = {
                Text(
                    text = "Геометрические предупреждения",
                    style = MaterialTheme.typography.titleMedium,
                    color = ArchTextPrimary
                )
            },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.warnings, key = { it.id }) { warning ->
                        val isError = warning.severity == ConstraintSeverity.ERROR
                        Surface(
                            shape = RoundedCornerShape(ArchTokens.CornerRadius),
                            color = if (isError) ArchErrorContainer else ArchWarningContainer,
                            border = BorderStroke(
                                ArchTokens.BorderWidth,
                                if (isError) ArchError.copy(alpha = 0.25f) else ArchWarning.copy(alpha = 0.25f)
                            )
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
                                    tint = if (isError) ArchError else ArchWarning,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = warning.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = ArchTextPrimary
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.setWarningsDialogVisible(false) }) {
                    Text("Закрыть", color = ArchTextPrimary)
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
            containerColor = ArchSurface,
            shape = RoundedCornerShape(ArchTokens.CornerRadiusLarge),
            title = {
                Text(
                    text = "Переименовать проект",
                    style = MaterialTheme.typography.titleMedium,
                    color = ArchTextPrimary
                )
            },
            text = {
                OutlinedTextField(
                    value = draftName,
                    onValueChange = { draftName = it },
                    label = { Text("Название комнаты", style = MaterialTheme.typography.labelMedium) },
                    singleLine = true,
                    shape = RoundedCornerShape(ArchTokens.CornerRadius),
                    colors = archTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.renameRoom(draftName) }) {
                    Text("Сохранить", color = ArchTextPrimary, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.setRenameDialogVisible(false) }) {
                    Text("Отмена", color = ArchTextSecondary)
                }
            }
        )
    }
}

@Composable
private fun ZoomStripButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(4.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = ArchTextPrimary,
            modifier = Modifier.size(18.dp)
        )
    }
}
