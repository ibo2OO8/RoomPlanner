package com.ibrohimapk3.roomplanner.presentation.room_editor

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ibrohimapk3.roomplanner.core.coordinate_system.ViewportState
import com.ibrohimapk3.roomplanner.core.drawing.RoomCanvasRenderer
import com.ibrohimapk3.roomplanner.core.geometry.GeometryMath
import com.ibrohimapk3.roomplanner.core.geometry.Point2D
import com.ibrohimapk3.roomplanner.data.local.LastOpenedProjectStore
import com.ibrohimapk3.roomplanner.domain.geometry.ConstraintChecker
import com.ibrohimapk3.roomplanner.domain.geometry.GeometryEngine
import com.ibrohimapk3.roomplanner.domain.model.ArchitecturalElement
import com.ibrohimapk3.roomplanner.domain.model.ArchitecturalElementType
import com.ibrohimapk3.roomplanner.domain.model.ConstraintSeverity
import com.ibrohimapk3.roomplanner.domain.model.ConstraintWarning
import com.ibrohimapk3.roomplanner.domain.model.DoorSwingDirection
import com.ibrohimapk3.roomplanner.domain.model.Furniture
import com.ibrohimapk3.roomplanner.domain.model.FurnitureCatalog
import com.ibrohimapk3.roomplanner.domain.model.FurnitureCategory
import com.ibrohimapk3.roomplanner.domain.model.FurnitureType
import com.ibrohimapk3.roomplanner.domain.model.Room
import com.ibrohimapk3.roomplanner.domain.ai.AiLayoutPlanner
import com.ibrohimapk3.roomplanner.domain.ai.AiSpeed
import com.ibrohimapk3.roomplanner.domain.ai.AiLayoutPrompt
import com.ibrohimapk3.roomplanner.domain.ai.AppliedVariant
import com.ibrohimapk3.roomplanner.domain.placement.AutoPlacer
import com.ibrohimapk3.roomplanner.domain.repository.RoomRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot

enum class EditorBottomTab(val title: String) {
    FURNITURE("Мебель"),
    ARCHITECTURE("Элементы")
}

sealed interface PendingPlacement {
    val displayName: String

    data class FurnitureItem(val type: FurnitureType) : PendingPlacement {
        override val displayName: String get() = FurnitureCatalog.find(type).defaultName
    }

    data class ArchitecturalItem(val type: ArchitecturalElementType) : PendingPlacement {
        override val displayName: String get() = type.displayName
    }
}

private enum class DragTargetKind {
    NONE,
    FURNITURE_MOVE,
    FURNITURE_ROTATE,
    ARCH_ELEMENT_MOVE,
    PAN_CANVAS
}

data class RoomEditorUiState(
    val room: Room? = null,
    val isLoading: Boolean = true,
    val notFound: Boolean = false,
    val viewport: ViewportState = ViewportState(),
    val selectedIds: Set<String> = emptySet(),
    val isPropertiesExpanded: Boolean = false,
    val pendingPlacement: PendingPlacement? = null,
    val isMultiSelectEnabled: Boolean = false,
    val isPanMode: Boolean = false,
    val snapToGrid: Boolean = true,
    val snapStepMeters: Double = 0.05,
    val showDimensions: Boolean = true,
    val activeBottomTab: EditorBottomTab = EditorBottomTab.FURNITURE,
    val selectedFurnitureCategory: FurnitureCategory = FurnitureCategory.LIVING_ROOM,
    val warnings: List<ConstraintWarning> = emptyList(),
    val showWarningsDialog: Boolean = false,
    val showRenameDialog: Boolean = false,
    val autoArrangeMessage: String? = null,
    val aiDesign: AiDesignUiState? = null,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val isSaving: Boolean = false,
    val hasUnsavedChanges: Boolean = false,
    val lastSavedAt: Long? = null
) {
    val primarySelectedFurniture: Furniture?
        get() {
            val id = selectedIds.lastOrNull() ?: return null
            return room?.furniture?.firstOrNull { it.id == id }
        }

    val primarySelectedElement: ArchitecturalElement?
        get() {
            val id = selectedIds.lastOrNull() ?: return null
            return room?.architecturalElements?.firstOrNull { it.id == id }
        }

    val errorAffectedIds: Set<String>
        get() = warnings.filter { it.severity == ConstraintSeverity.ERROR }
            .flatMap { it.affectedIds }
            .toSet()

    val warningOnlyAffectedIds: Set<String>
        get() = warnings.filter { it.severity == ConstraintSeverity.WARNING }
            .flatMap { it.affectedIds }
            .toSet() - errorAffectedIds
}

/** Состояние окна «ИИ-дизайн». Если null в [RoomEditorUiState.aiDesign] — окно закрыто. */
data class AiDesignUiState(
    val roomType: FurnitureCategory = FurnitureCategory.LIVING_ROOM,
    val wishes: String = "",
    val isLoading: Boolean = false,
    val hasRequested: Boolean = false,
    val speed: AiSpeed = AiSpeed.BETTER,
    val variants: List<AppliedVariant> = emptyList(),
    val notice: String? = null
)

class RoomEditorViewModel(
    private val roomId: String,
    private val repository: RoomRepository,
    private val lastOpenedStore: LastOpenedProjectStore,
    private val layoutPlanner: AiLayoutPlanner
) : ViewModel() {

    private val _uiState = MutableStateFlow(RoomEditorUiState())
    val uiState: StateFlow<RoomEditorUiState> = _uiState.asStateFlow()

    private val undoStack = ArrayDeque<Room>()
    private val redoStack = ArrayDeque<Room>()
    private var autoSaveJob: Job? = null
    private var aiJob: Job? = null
    private var hasInitializedViewport = false

    // Активное перетаскивание
    private var dragTargetKind = DragTargetKind.NONE
    private var dragItemId: String? = null
    private var dragStartWorldPoint: Point2D? = null
    private var dragSnapshotPushed = false
    private var dragInitialPositions: Map<String, Point2D> = emptyMap()

    init {
        lastOpenedStore.setLastActiveRoomId(roomId)
        loadRoom()
    }

    private fun loadRoom() {
        viewModelScope.launch {
            val loaded = repository.getRoom(roomId)
            if (loaded == null) {
                lastOpenedStore.setLastActiveRoomId(null)
                _uiState.update { it.copy(isLoading = false, notFound = true) }
                return@launch
            }
            val synced = GeometryEngine.syncWallAttachedElements(loaded)
            val warnings = ConstraintChecker.validateRoom(synced)
            _uiState.update {
                it.copy(
                    room = synced,
                    isLoading = false,
                    notFound = false,
                    warnings = warnings,
                    lastSavedAt = synced.updatedAt
                )
            }
        }
    }

    fun onCanvasSizeReady(canvasSize: Size) {
        if (hasInitializedViewport || canvasSize.width <= 0f || canvasSize.height <= 0f) return
        val room = _uiState.value.room ?: return
        hasInitializedViewport = true
        val bounds = GeometryEngine.calculateBounds(room)
        _uiState.update { state ->
            state.copy(viewport = state.viewport.fitToBounds(bounds, canvasSize))
        }
    }

    fun fitToScreen(canvasSize: Size) {
        val room = _uiState.value.room ?: return
        if (canvasSize.width <= 0f || canvasSize.height <= 0f) return
        val bounds = GeometryEngine.calculateBounds(room)
        _uiState.update { state ->
            state.copy(viewport = state.viewport.fitToBounds(bounds, canvasSize))
        }
    }

    fun zoomBy(factor: Float, focalPoint: Offset? = null, canvasSize: Size = Size.Zero) {
        _uiState.update { state ->
            val next = if (focalPoint != null && canvasSize.width > 0f) {
                state.viewport.zoomAroundScreenPoint(factor, focalPoint, canvasSize)
            } else {
                state.viewport.zoomByFactorCentered(factor)
            }
            state.copy(viewport = next)
        }
    }

    fun panBy(delta: Offset) {
        _uiState.update { it.copy(viewport = it.viewport.panByScreenDelta(delta)) }
    }

    fun togglePanMode() {
        _uiState.update { it.copy(isPanMode = !it.isPanMode) }
    }

    fun toggleSnapToGrid() {
        _uiState.update { it.copy(snapToGrid = !it.snapToGrid) }
    }

    fun toggleDimensions() {
        _uiState.update { it.copy(showDimensions = !it.showDimensions) }
    }

    fun toggleMultiSelect() {
        _uiState.update { state ->
            val nextEnabled = !state.isMultiSelectEnabled
            val nextSelected = if (!nextEnabled && state.selectedIds.size > 1) {
                setOf(state.selectedIds.last())
            } else {
                state.selectedIds
            }
            state.copy(isMultiSelectEnabled = nextEnabled, selectedIds = nextSelected)
        }
    }

    fun setBottomTab(tab: EditorBottomTab) {
        _uiState.update { it.copy(activeBottomTab = tab) }
    }

    fun setFurnitureCategory(category: FurnitureCategory) {
        _uiState.update { it.copy(selectedFurnitureCategory = category) }
    }

    fun setWarningsDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showWarningsDialog = visible) }
    }

    fun setRenameDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showRenameDialog = visible) }
    }

    /**
     * Автоматически расставляет набор мебели для выбранной категории.
     * Это одно действие в истории: его можно отменить кнопкой «Отменить».
     * Если что-то не поместилось или расставлять нечего — показываем пояснение.
     */
    fun autoArrange(category: FurnitureCategory) {
        val room = _uiState.value.room ?: return
        viewModelScope.launch {
            // Расчёт — перебор вариантов, поэтому считаем не на главном потоке
            val result = withContext(Dispatchers.Default) { AutoPlacer.arrange(room, category) }
            // Пока считали, комнату могли изменить (или нажали кнопку второй раз) — результат устарел
            if (_uiState.value.room != room) return@launch

            if (result.placed.isNotEmpty()) {
                commitRoomChange(pushUndo = true) { result.room }
                _uiState.update {
                    it.copy(selectedIds = emptySet(), isPropertiesExpanded = false, pendingPlacement = null)
                }
            }

            val unplacedNames = result.unplaced
                .groupingBy { it }
                .eachCount()
                .entries
                .joinToString(", ") { (type, count) ->
                    val name = FurnitureCatalog.find(type).defaultName
                    if (count > 1) "$name ×$count" else name
                }
            val message = when {
                result.placed.isEmpty() && result.unplaced.isEmpty() ->
                    "Для этой категории в комнате уже всё расставлено."

                result.placed.isEmpty() ->
                    "Не нашлось подходящего места для: $unplacedNames."

                result.unplaced.isNotEmpty() ->
                    "Расставлено предметов: ${result.placed.size}. Не поместилось: $unplacedNames."

                else -> null
            }
            _uiState.update { it.copy(autoArrangeMessage = message) }
        }
    }

    fun dismissAutoArrangeMessage() {
        _uiState.update { it.copy(autoArrangeMessage = null) }
    }

    // ---------------------------------------------------------------------------------------------
    // ИИ-дизайн: ИИ предлагает 3 варианта, приложение проверяет их и даёт выбрать
    // ---------------------------------------------------------------------------------------------

    fun openAiDesign() {
        // Если пользователь уже добавил мебель, тип комнаты берём из неё.
        val category = _uiState.value.room?.let { AiLayoutPrompt.dominantCategory(it) }
            ?: _uiState.value.selectedFurnitureCategory
                .takeIf { it != FurnitureCategory.OTHER } ?: FurnitureCategory.LIVING_ROOM
        _uiState.update { it.copy(aiDesign = AiDesignUiState(roomType = category, speed = lastAiSpeed)) }
    }

    fun closeAiDesign() {
        aiJob?.cancel()
        aiJob = null
        _uiState.update { it.copy(aiDesign = null) }
    }

    /** Выбранная скорость запоминается на время работы редактора, чтобы не выбирать её каждый раз. */
    private var lastAiSpeed: AiSpeed = AiSpeed.BETTER

    fun setAiSpeed(speed: AiSpeed) {
        lastAiSpeed = speed
        updateAiDesign { it.copy(speed = speed) }
    }

    fun setAiRoomType(category: FurnitureCategory) {
        updateAiDesign { it.copy(roomType = category) }
    }

    fun setAiWishes(text: String) {
        updateAiDesign { it.copy(wishes = text.take(300)) }
    }

    fun requestAiDesign() {
        val room = _uiState.value.room ?: return
        val dialog = _uiState.value.aiDesign ?: return
        if (dialog.isLoading) return

        updateAiDesign { it.copy(isLoading = true, notice = null, variants = emptyList()) }
        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            val plan = try {
                withContext(Dispatchers.Default) {
                    layoutPlanner.plan(room, dialog.roomType, dialog.wishes, dialog.speed)
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
            updateAiDesign {
                it.copy(
                    isLoading = false,
                    hasRequested = true,
                    variants = plan?.variants.orEmpty(),
                    notice = plan?.notice ?: if (plan == null) "Не удалось получить варианты, попробуйте ещё раз." else null
                )
            }
        }
    }

    /** Применяет выбранный вариант как одно действие в истории: его можно отменить. */
    fun applyAiVariant(index: Int) {
        val variant = _uiState.value.aiDesign?.variants?.getOrNull(index) ?: return
        commitRoomChange(pushUndo = true) { current -> current.copy(furniture = variant.room.furniture) }
        aiJob?.cancel()
        aiJob = null
        _uiState.update {
            it.copy(
                aiDesign = null,
                selectedIds = emptySet(),
                isPropertiesExpanded = false,
                pendingPlacement = null
            )
        }
    }

    private fun updateAiDesign(transform: (AiDesignUiState) -> AiDesignUiState) {
        _uiState.update { state -> state.aiDesign?.let { state.copy(aiDesign = transform(it)) } ?: state }
    }

    fun renameRoom(newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        commitRoomChange(pushUndo = true) { room ->
            room.copy(name = trimmed)
        }
        _uiState.update { it.copy(showRenameDialog = false) }
    }

    fun clearSelection() {
        _uiState.update { it.copy(selectedIds = emptySet(), isPropertiesExpanded = false) }
    }

    fun togglePropertiesExpanded() {
        _uiState.update { it.copy(isPropertiesExpanded = !it.isPropertiesExpanded) }
    }

    fun selectFurnitureForPlacement(type: FurnitureType) {
        togglePendingPlacement(PendingPlacement.FurnitureItem(type))
    }

    fun selectArchitecturalElementForPlacement(type: ArchitecturalElementType) {
        togglePendingPlacement(PendingPlacement.ArchitecturalItem(type))
    }

    private fun togglePendingPlacement(target: PendingPlacement) {
        _uiState.update { state ->
            val nextPending = if (state.pendingPlacement == target) null else target
            state.copy(
                pendingPlacement = nextPending,
                selectedIds = if (nextPending != null) emptySet() else state.selectedIds,
                isPropertiesExpanded = if (nextPending != null) false else state.isPropertiesExpanded,
                isPanMode = if (nextPending != null) false else state.isPanMode
            )
        }
    }

    fun cancelPendingPlacement() {
        _uiState.update { it.copy(pendingPlacement = null) }
    }

    // --- Выбор и жесты на Canvas ---

    fun onCanvasTap(screenOffset: Offset, canvasSize: Size) {
        val state = _uiState.value
        val room = state.room ?: return
        val worldPt = state.viewport.screenToWorld(screenOffset, canvasSize)

        val pending = state.pendingPlacement
        if (pending != null) {
            handlePlacementTap(room, pending, worldPt, state)
            return
        }

        val hitId = findHitObjectId(room, worldPt, state.viewport, canvasSize)
        _uiState.update { current ->
            val nextSelection = when {
                hitId == null -> emptySet()
                current.isMultiSelectEnabled -> {
                    if (hitId in current.selectedIds) current.selectedIds - hitId
                    else current.selectedIds + hitId
                }
                else -> setOf(hitId)
            }
            current.copy(
                selectedIds = nextSelection,
                isPropertiesExpanded = if (nextSelection.isEmpty()) false else current.isPropertiesExpanded
            )
        }
    }

    private fun handlePlacementTap(
        room: Room,
        pending: PendingPlacement,
        worldPt: Point2D,
        state: RoomEditorUiState
    ) {
        val step = if (state.snapToGrid) state.snapStepMeters else 0.0
        when (pending) {
            is PendingPlacement.FurnitureItem -> {
                val hitId = if (pending.type == FurnitureType.RUG) {
                    findHitObjectId(room, worldPt, state.viewport, Size.Zero)
                } else {
                    findSolidHitObjectId(room, worldPt, state.viewport)
                }
                // При нажатии на уже существующий объект сбрасываем подсказку и выделяем его
                if (hitId != null) {
                    _uiState.update {
                        it.copy(
                            pendingPlacement = null,
                            selectedIds = setOf(hitId),
                            isPropertiesExpanded = false
                        )
                    }
                    return
                }

                val newFurniture = buildFurnitureAt(pending.type, worldPt, step)
                commitRoomChange(pushUndo = true) { r ->
                    r.copy(furniture = r.furniture + newFurniture)
                }
                _uiState.update {
                    it.copy(
                        selectedIds = setOf(newFurniture.id),
                        pendingPlacement = null,
                        isPanMode = false
                    )
                }
            }

            is PendingPlacement.ArchitecturalItem -> {
                val solidHitId = findSolidHitObjectId(room, worldPt, state.viewport)
                if (solidHitId != null) {
                    _uiState.update {
                        it.copy(
                            pendingPlacement = null,
                            selectedIds = setOf(solidHitId),
                            isPropertiesExpanded = false
                        )
                    }
                    return
                }

                val newElement = buildArchitecturalElementAt(room, pending.type, worldPt, step) ?: return
                commitRoomChange(pushUndo = true) { r ->
                    r.copy(architecturalElements = r.architecturalElements + newElement)
                }
                _uiState.update {
                    it.copy(
                        selectedIds = setOf(newElement.id),
                        pendingPlacement = null,
                        isPanMode = false
                    )
                }
            }
        }
    }

    private fun buildFurnitureAt(type: FurnitureType, worldPt: Point2D, snapStep: Double): Furniture {
        val catalogItem = FurnitureCatalog.find(type)
        return Furniture(
            id = UUID.randomUUID().toString(),
            type = catalogItem.type,
            name = catalogItem.defaultName,
            x = ViewportState.snapToGrid(worldPt.x, snapStep),
            y = ViewportState.snapToGrid(worldPt.y, snapStep),
            width = catalogItem.defaultWidth,
            depth = catalogItem.defaultDepth,
            rotation = 0.0,
            colorHex = catalogItem.defaultColorHex,
            elevation = catalogItem.defaultElevation,
            itemHeight = catalogItem.defaultHeight
        )
    }

    private fun buildArchitecturalElementAt(
        room: Room,
        type: ArchitecturalElementType,
        worldPt: Point2D,
        snapStep: Double
    ): ArchitecturalElement? {
        return if (type.requiresWallAttachment) {
            val defaultWidth = if (type == ArchitecturalElementType.DOOR) 0.9 else 1.4
            val snap = GeometryEngine.findNearestWallPoint(room, worldPt, defaultWidth) ?: return null
            ArchitecturalElement(
                id = UUID.randomUUID().toString(),
                type = type,
                name = type.displayName,
                x = snap.x,
                y = snap.y,
                width = defaultWidth,
                depth = room.wallThickness,
                rotation = snap.rotationDegrees,
                wallId = snap.wall.id,
                wallOffsetRatio = snap.ratio,
                swingDirection = DoorSwingDirection.LEFT_INWARD
            )
        } else {
            val (w, d) = when (type) {
                ArchitecturalElementType.PARTITION -> 1.8 to 0.12
                ArchitecturalElementType.INNER_WALL -> 2.4 to 0.15
                ArchitecturalElementType.COLUMN -> 0.45 to 0.45
                ArchitecturalElementType.OBSTACLE -> 0.8 to 0.6
                else -> 1.0 to 0.2
            }
            ArchitecturalElement(
                id = UUID.randomUUID().toString(),
                type = type,
                name = type.displayName,
                x = ViewportState.snapToGrid(worldPt.x, snapStep),
                y = ViewportState.snapToGrid(worldPt.y, snapStep),
                width = w,
                depth = d,
                rotation = 0.0
            )
        }
    }

    fun onCanvasDragStart(screenOffset: Offset, canvasSize: Size) {
        val state = _uiState.value
        val room = state.room ?: return
        dragSnapshotPushed = false

        if (state.isPanMode) {
            dragTargetKind = DragTargetKind.PAN_CANVAS
            return
        }

        // 1. Проверяем ручку поворота выбранной мебели
        val selectedFurniture = state.primarySelectedFurniture
        if (selectedFurniture != null) {
            val handlePos = RoomCanvasRenderer.rotationHandleScreenPosition(
                furniture = selectedFurniture,
                viewport = state.viewport,
                canvasSize = canvasSize
            )
            if (hypot(screenOffset.x - handlePos.x, screenOffset.y - handlePos.y) <= 36f) {
                dragTargetKind = DragTargetKind.FURNITURE_ROTATE
                dragItemId = selectedFurniture.id
                return
            }
        }

        val worldPt = state.viewport.screenToWorld(screenOffset, canvasSize)
        val hitId = findHitObjectId(room, worldPt, state.viewport, canvasSize)

        if (hitId == null) {
            dragTargetKind = DragTargetKind.PAN_CANVAS
            return
        }

        // Выделяем объект и сбрасываем режим размещения при начале перетаскивания объекта
        if (hitId !in state.selectedIds || state.pendingPlacement != null) {
            _uiState.update {
                val nextSel = if (it.isMultiSelectEnabled) it.selectedIds + hitId else setOf(hitId)
                it.copy(
                    selectedIds = nextSel,
                    pendingPlacement = null
                )
            }
        }

        val isFurniture = room.furniture.any { it.id == hitId }
        if (isFurniture) {
            dragTargetKind = DragTargetKind.FURNITURE_MOVE
            dragItemId = hitId
            dragStartWorldPoint = worldPt
            val activeIds = _uiState.value.selectedIds
            dragInitialPositions = room.furniture
                .filter { it.id in activeIds }
                .associate { it.id to Point2D(it.x, it.y) }
        } else {
            dragTargetKind = DragTargetKind.ARCH_ELEMENT_MOVE
            dragItemId = hitId
            dragStartWorldPoint = worldPt
            val el = room.architecturalElements.firstOrNull { it.id == hitId }
            dragInitialPositions = if (el != null) mapOf(el.id to Point2D(el.x, el.y)) else emptyMap()
        }
    }

    fun onCanvasDrag(screenPosition: Offset, dragDelta: Offset, canvasSize: Size) {
        val state = _uiState.value
        val room = state.room ?: return

        when (dragTargetKind) {
            DragTargetKind.NONE -> Unit

            DragTargetKind.PAN_CANVAS -> {
                panBy(dragDelta)
            }

            DragTargetKind.FURNITURE_ROTATE -> {
                val targetId = dragItemId ?: return
                val item = room.furniture.firstOrNull { it.id == targetId } ?: return
                val worldPt = state.viewport.screenToWorld(screenPosition, canvasSize)
                val angleRad = atan2(worldPt.y - item.y, worldPt.x - item.x)
                // Ручка расположена сверху от объекта (-Y), поэтому +90°
                var deg = GeometryMath.normalizeAngleDegrees(Math.toDegrees(angleRad) + 90.0)
                if (state.snapToGrid) {
                    // Лёгкая привязка каждые 5 градусов
                    deg = kotlin.math.round(deg / 5.0) * 5.0
                }
                applyLiveRoomDrag { current ->
                    current.copy(
                        furniture = current.furniture.map {
                            if (it.id == targetId) it.copy(rotation = deg) else it
                        }
                    )
                }
            }

            DragTargetKind.FURNITURE_MOVE -> {
                val startWorld = dragStartWorldPoint ?: return
                val currentWorld = state.viewport.screenToWorld(screenPosition, canvasSize)
                val dx = currentWorld.x - startWorld.x
                val dy = currentWorld.y - startWorld.y
                val step = if (state.snapToGrid) state.snapStepMeters else 0.0

                applyLiveRoomDrag { current ->
                    current.copy(
                        furniture = current.furniture.map { f ->
                            val initial = dragInitialPositions[f.id]
                            if (initial != null) {
                                val nx = ViewportState.snapToGrid(initial.x + dx, step)
                                val ny = ViewportState.snapToGrid(initial.y + dy, step)
                                f.copy(x = nx, y = ny)
                            } else f
                        }
                    )
                }
            }

            DragTargetKind.ARCH_ELEMENT_MOVE -> {
                val targetId = dragItemId ?: return
                val currentWorld = state.viewport.screenToWorld(screenPosition, canvasSize)
                val element = room.architecturalElements.firstOrNull { it.id == targetId } ?: return

                if (element.type.requiresWallAttachment) {
                    val snap = GeometryEngine.findNearestWallPoint(room, currentWorld, element.width)
                        ?: return
                    applyLiveRoomDrag { current ->
                        current.copy(
                            architecturalElements = current.architecturalElements.map { el ->
                                if (el.id == targetId) {
                                    el.copy(
                                        wallId = snap.wall.id,
                                        wallOffsetRatio = snap.ratio,
                                        x = snap.x,
                                        y = snap.y,
                                        rotation = snap.rotationDegrees
                                    )
                                } else el
                            }
                        )
                    }
                } else {
                    val startWorld = dragStartWorldPoint ?: return
                    val initial = dragInitialPositions[targetId] ?: return
                    val dx = currentWorld.x - startWorld.x
                    val dy = currentWorld.y - startWorld.y
                    val step = if (state.snapToGrid) state.snapStepMeters else 0.0
                    val nx = ViewportState.snapToGrid(initial.x + dx, step)
                    val ny = ViewportState.snapToGrid(initial.y + dy, step)
                    applyLiveRoomDrag { current ->
                        current.copy(
                            architecturalElements = current.architecturalElements.map { el ->
                                if (el.id == targetId) el.copy(x = nx, y = ny) else el
                            }
                        )
                    }
                }
            }
        }
    }

    fun onCanvasDragEnd() {
        dragTargetKind = DragTargetKind.NONE
        dragItemId = null
        dragStartWorldPoint = null
        dragInitialPositions = emptyMap()
        if (dragSnapshotPushed) {
            scheduleAutoSave()
        }
        dragSnapshotPushed = false
    }

    private fun applyLiveRoomDrag(transform: (Room) -> Room) {
        val currentRoom = _uiState.value.room ?: return
        if (!dragSnapshotPushed) {
            pushUndoSnapshot(currentRoom)
            dragSnapshotPushed = true
        }
        val updated = transform(currentRoom).copy(updatedAt = System.currentTimeMillis())
        val warnings = ConstraintChecker.validateRoom(updated)
        _uiState.update {
            it.copy(
                room = updated,
                warnings = warnings,
                hasUnsavedChanges = true,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    private fun findSolidHitObjectId(
        room: Room,
        worldPt: Point2D,
        viewport: ViewportState
    ): String? {
        val minHitMeters = viewport.pixelsToMeters(22f)

        val nonRugs = room.furniture.filter { it.type != FurnitureType.RUG }.asReversed()
        for (item in nonRugs) {
            val hitW = maxOf(item.width, minHitMeters)
            val hitD = maxOf(item.depth, minHitMeters)
            if (GeometryMath.pointInObb(worldPt, item.x, item.y, hitW, hitD, item.rotation)) {
                return item.id
            }
        }

        for (el in room.architecturalElements.asReversed()) {
            val hitW = maxOf(el.width, minHitMeters)
            val hitD = maxOf(el.depth, minHitMeters)
            if (GeometryMath.pointInObb(worldPt, el.x, el.y, hitW, hitD, el.rotation)) {
                return el.id
            }
        }

        return null
    }

    private fun findHitObjectId(
        room: Room,
        worldPt: Point2D,
        viewport: ViewportState,
        canvasSize: Size
    ): String? {
        findSolidHitObjectId(room, worldPt, viewport)?.let { return it }

        // Ковры (под мебелью)
        val rugs = room.furniture.filter { it.type == FurnitureType.RUG }.asReversed()
        for (rug in rugs) {
            if (GeometryMath.pointInObb(worldPt, rug.x, rug.y, rug.width, rug.depth, rug.rotation)) {
                return rug.id
            }
        }

        return null
    }

    // --- Редактирование мебели ---

    fun updateSelectedFurniture(
        name: String? = null,
        x: Double? = null,
        y: Double? = null,
        width: Double? = null,
        depth: Double? = null,
        rotation: Double? = null,
        colorHex: Long? = null
    ) {
        val targetId = _uiState.value.primarySelectedFurniture?.id ?: return
        commitRoomChange(pushUndo = true) { room ->
            room.copy(
                furniture = room.furniture.map { f ->
                    if (f.id == targetId) {
                        f.copy(
                            name = name ?: f.name,
                            x = x ?: f.x,
                            y = y ?: f.y,
                            width = width?.coerceIn(0.15, 15.0) ?: f.width,
                            depth = depth?.coerceIn(0.1, 15.0) ?: f.depth,
                            rotation = rotation?.let { GeometryMath.normalizeAngleDegrees(it) } ?: f.rotation,
                            colorHex = colorHex ?: f.colorHex
                        )
                    } else f
                }
            )
        }
    }

    fun rotateSelectedFurnitureBy(deltaDegrees: Double) {
        val selected = _uiState.value.primarySelectedFurniture ?: return
        updateSelectedFurniture(rotation = selected.rotation + deltaDegrees)
    }

    fun duplicateSelected() {
        val state = _uiState.value
        val room = state.room ?: return
        if (state.selectedIds.isEmpty()) return

        val duplicatedFurniture = room.furniture
            .filter { it.id in state.selectedIds }
            .map {
                it.copy(
                    id = UUID.randomUUID().toString(),
                    x = it.x + 0.3,
                    y = it.y + 0.3
                )
            }

        val duplicatedElements = room.architecturalElements
            .filter { it.id in state.selectedIds && !it.type.requiresWallAttachment }
            .map {
                it.copy(
                    id = UUID.randomUUID().toString(),
                    x = it.x + 0.3,
                    y = it.y + 0.3
                )
            }

        if (duplicatedFurniture.isEmpty() && duplicatedElements.isEmpty()) return

        val newIds = (duplicatedFurniture.map { it.id } + duplicatedElements.map { it.id }).toSet()
        commitRoomChange(pushUndo = true) { r ->
            r.copy(
                furniture = r.furniture + duplicatedFurniture,
                architecturalElements = r.architecturalElements + duplicatedElements
            )
        }
        _uiState.update { it.copy(selectedIds = newIds) }
    }

    fun deleteSelected() {
        val ids = _uiState.value.selectedIds
        if (ids.isEmpty()) return
        commitRoomChange(pushUndo = true) { room ->
            room.copy(
                furniture = room.furniture.filterNot { it.id in ids },
                architecturalElements = room.architecturalElements.filterNot { it.id in ids }
            )
        }
        _uiState.update { it.copy(selectedIds = emptySet(), isPropertiesExpanded = false) }
    }

    // --- Архитектурные элементы ---

    fun updateSelectedElement(
        name: String? = null,
        x: Double? = null,
        y: Double? = null,
        width: Double? = null,
        depth: Double? = null,
        rotation: Double? = null,
        wallId: String? = null,
        wallOffsetRatio: Double? = null,
        swingDirection: DoorSwingDirection? = null
    ) {
        val targetId = _uiState.value.primarySelectedElement?.id ?: return
        commitRoomChange(pushUndo = true) { room ->
            val updated = room.architecturalElements.map { el ->
                if (el.id != targetId) {
                    el
                } else {
                    val nextWallId = wallId ?: el.wallId
                    val nextRatio = (wallOffsetRatio ?: el.wallOffsetRatio)?.coerceIn(0.05, 0.95)
                    val nextEl = el.copy(
                        name = name ?: el.name,
                        x = x ?: el.x,
                        y = y ?: el.y,
                        width = width?.coerceIn(0.2, 15.0) ?: el.width,
                        depth = depth?.coerceIn(0.05, 5.0) ?: el.depth,
                        rotation = rotation?.let { GeometryMath.normalizeAngleDegrees(it) } ?: el.rotation,
                        wallId = nextWallId,
                        wallOffsetRatio = nextRatio,
                        swingDirection = swingDirection ?: el.swingDirection
                    )
                    if (nextEl.type.requiresWallAttachment && nextWallId != null && nextRatio != null) {
                        val resolved = GeometryEngine.resolveWallAttachedTransform(room, nextWallId, nextRatio)
                        if (resolved != null) {
                            nextEl.copy(x = resolved.first, y = resolved.second, rotation = resolved.third)
                        } else nextEl
                    } else {
                        nextEl
                    }
                }
            }
            room.copy(architecturalElements = updated)
        }
    }

    // --- Undo / Redo ---

    fun undo() {
        val current = _uiState.value.room ?: return
        if (undoStack.isEmpty()) return
        redoStack.addLast(current)
        val previous = undoStack.removeLast()
        val warnings = ConstraintChecker.validateRoom(previous)
        _uiState.update {
            it.copy(
                room = previous,
                warnings = warnings,
                selectedIds = it.selectedIds.filter { id ->
                    previous.furniture.any { f -> f.id == id } ||
                        previous.architecturalElements.any { e -> e.id == id }
                }.toSet(),
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                hasUnsavedChanges = true
            )
        }
        scheduleAutoSave()
    }

    fun redo() {
        val current = _uiState.value.room ?: return
        if (redoStack.isEmpty()) return
        undoStack.addLast(current)
        val next = redoStack.removeLast()
        val warnings = ConstraintChecker.validateRoom(next)
        _uiState.update {
            it.copy(
                room = next,
                warnings = warnings,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                hasUnsavedChanges = true
            )
        }
        scheduleAutoSave()
    }

    private fun pushUndoSnapshot(snapshot: Room) {
        if (undoStack.size >= MAX_UNDO_HISTORY) {
            undoStack.removeFirst()
        }
        undoStack.addLast(snapshot)
        redoStack.clear()
    }

    private fun commitRoomChange(pushUndo: Boolean, transform: (Room) -> Room) {
        val current = _uiState.value.room ?: return
        if (pushUndo) {
            pushUndoSnapshot(current)
        }
        val updated = transform(current).copy(updatedAt = System.currentTimeMillis())
        val warnings = ConstraintChecker.validateRoom(updated)
        _uiState.update {
            it.copy(
                room = updated,
                warnings = warnings,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                hasUnsavedChanges = true
            )
        }
        scheduleAutoSave()
    }

    // --- Сохранение ---

    private fun scheduleAutoSave() {
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch {
            delay(450)
            saveNow()
        }
    }

    fun saveNow() {
        val room = _uiState.value.room ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            repository.saveRoom(room)
            _uiState.update {
                it.copy(
                    isSaving = false,
                    hasUnsavedChanges = false,
                    lastSavedAt = room.updatedAt
                )
            }
        }
    }

    fun onExplicitExitToHome() {
        autoSaveJob?.cancel()
        val room = _uiState.value.room
        lastOpenedStore.setLastActiveRoomId(null)
        if (room != null) {
            viewModelScope.launch {
                repository.saveRoom(room)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        // Гарантированное сохранение при закрытии
        val room = _uiState.value.room
        if (room != null && _uiState.value.hasUnsavedChanges) {
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                repository.saveRoom(room)
            }
        }
    }

    companion object {
        private const val MAX_UNDO_HISTORY = 40

        fun factory(
            roomId: String,
            repository: RoomRepository,
            lastOpenedStore: LastOpenedProjectStore,
            layoutPlanner: AiLayoutPlanner
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return RoomEditorViewModel(roomId, repository, lastOpenedStore, layoutPlanner) as T
                }
            }
    }
}
