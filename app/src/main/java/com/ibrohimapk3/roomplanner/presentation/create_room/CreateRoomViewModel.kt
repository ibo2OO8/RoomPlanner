package com.ibrohimapk3.roomplanner.presentation.create_room

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ibrohimapk3.roomplanner.core.coordinate_system.ViewportState
import com.ibrohimapk3.roomplanner.core.geometry.GeometryMath
import com.ibrohimapk3.roomplanner.core.geometry.Point2D
import com.ibrohimapk3.roomplanner.domain.geometry.GeometryEngine
import com.ibrohimapk3.roomplanner.domain.geometry.PolygonBuilder
import com.ibrohimapk3.roomplanner.domain.geometry.PolygonValidationResult
import com.ibrohimapk3.roomplanner.domain.geometry.SideAngleSegment
import com.ibrohimapk3.roomplanner.domain.repository.RoomRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class RoomCreationMode(val title: String) {
    DIMENSIONS("Ввод размеров"),
    MANUAL_DRAW("Ручное рисование")
}

enum class DimensionsSubMode(val title: String) {
    RECTANGLE("Прямоугольник"),
    VERTICES("Координаты углов"),
    SIDES_AND_ANGLES("Стороны и углы")
}

data class VertexInputRow(
    val x: Double,
    val y: Double
)

data class SideAngleInputRow(
    val lengthMeters: Double,
    val turnAngleDegrees: Double
)

data class CreateRoomUiState(
    val mode: RoomCreationMode = RoomCreationMode.DIMENSIONS,
    val dimensionsSubMode: DimensionsSubMode = DimensionsSubMode.RECTANGLE,
    val roomName: String = "Новая комната",
    val ceilingHeight: Double = 2.7,
    val wallThickness: Double = 0.15,

    // Способ A1: Прямоугольник
    val rectWidth: Double = 4.5,
    val rectDepth: Double = 3.5,

    // Способ A2: Координаты вершин (Г-образная комната по умолчанию для наглядности)
    val vertexRows: List<VertexInputRow> = listOf(
        VertexInputRow(0.0, 0.0),
        VertexInputRow(5.0, 0.0),
        VertexInputRow(5.0, 2.2),
        VertexInputRow(2.8, 2.2),
        VertexInputRow(2.8, 4.0),
        VertexInputRow(0.0, 4.0)
    ),

    // Способ A3: Стороны и углы поворота
    val sideAngleRows: List<SideAngleInputRow> = listOf(
        SideAngleInputRow(4.0, 0.0),
        SideAngleInputRow(3.0, 90.0),
        SideAngleInputRow(2.0, 90.0),
        SideAngleInputRow(1.5, -90.0),
        SideAngleInputRow(2.0, 90.0)
    ),

    // Способ B: Ручное рисование
    val drawnPoints: List<Point2D> = emptyList(),
    val isDrawClosed: Boolean = false,
    val selectedVertexIndex: Int? = null,
    val gridSnapStep: Double = 0.25,
    val isPanModeInDraw: Boolean = false,
    val drawViewport: ViewportState = ViewportState(
        cameraCenterWorld = Point2D(2.5, 2.5),
        basePixelsPerMeter = 85f,
        zoom = 1f
    ),

    val isSaving: Boolean = false
) {
    val activePreviewPoints: List<Point2D>
        get() = when (mode) {
            RoomCreationMode.DIMENSIONS -> when (dimensionsSubMode) {
                DimensionsSubMode.RECTANGLE -> {
                    val w = rectWidth.coerceAtLeast(0.2)
                    val d = rectDepth.coerceAtLeast(0.2)
                    listOf(
                        Point2D(0.0, 0.0),
                        Point2D(w, 0.0),
                        Point2D(w, d),
                        Point2D(0.0, d)
                    )
                }

                DimensionsSubMode.VERTICES -> vertexRows.map { Point2D(it.x, it.y) }

                DimensionsSubMode.SIDES_AND_ANGLES -> PolygonBuilder.buildVerticesFromSidesAndAngles(
                    sideAngleRows.map { SideAngleSegment(it.lengthMeters, it.turnAngleDegrees) }
                )
            }

            RoomCreationMode.MANUAL_DRAW -> drawnPoints
        }

    val isPreviewClosed: Boolean
        get() = when (mode) {
            RoomCreationMode.DIMENSIONS -> activePreviewPoints.size >= 3
            RoomCreationMode.MANUAL_DRAW -> isDrawClosed && drawnPoints.size >= 3
        }

    val validationResult: PolygonValidationResult
        get() = if (!isPreviewClosed) {
            PolygonValidationResult(false, "Нарисуйте минимум 3 точки и замкните контур")
        } else {
            GeometryEngine.validateClosedPolygon(activePreviewPoints)
        }

    val previewArea: Double
        get() = if (isPreviewClosed) GeometryMath.polygonArea(activePreviewPoints) else 0.0

    val previewSideLengths: List<Double>
        get() {
            val pts = activePreviewPoints
            if (pts.size < 2) return emptyList()
            val count = if (isPreviewClosed) pts.size else pts.size - 1
            return (0 until count).map { i ->
                GeometryMath.distance(pts[i], pts[(i + 1) % pts.size])
            }
        }
}

class CreateRoomViewModel(
    private val repository: RoomRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CreateRoomUiState())
    val uiState: StateFlow<CreateRoomUiState> = _uiState.asStateFlow()

    fun setMode(mode: RoomCreationMode) {
        _uiState.update { it.copy(mode = mode) }
    }

    fun setDimensionsSubMode(subMode: DimensionsSubMode) {
        _uiState.update { it.copy(dimensionsSubMode = subMode) }
    }

    fun setRoomName(name: String) {
        _uiState.update { it.copy(roomName = name) }
    }

    fun setCeilingHeight(height: Double) {
        _uiState.update { it.copy(ceilingHeight = height.coerceIn(1.8, 10.0)) }
    }

    fun setRectDimensions(width: Double? = null, depth: Double? = null) {
        _uiState.update { state ->
            state.copy(
                rectWidth = width?.coerceIn(0.5, 50.0) ?: state.rectWidth,
                rectDepth = depth?.coerceIn(0.5, 50.0) ?: state.rectDepth
            )
        }
    }

    fun setCornerCount(count: Int) {
        val target = count.coerceIn(3, 16)
        _uiState.update { state ->
            val radius = 2.5
            val rows = (0 until target).map { i ->
                val angle = 2.0 * Math.PI * i / target
                VertexInputRow(
                    x = kotlin.math.round((radius + radius * kotlin.math.cos(angle)) * 100.0) / 100.0,
                    y = kotlin.math.round((radius + radius * kotlin.math.sin(angle)) * 100.0) / 100.0
                )
            }
            state.copy(vertexRows = rows)
        }
    }

    fun applyPolygonPreset(presetName: String) {
        val rows = when (presetName) {
            "L_SHAPE" -> listOf(
                VertexInputRow(0.0, 0.0),
                VertexInputRow(5.0, 0.0),
                VertexInputRow(5.0, 2.2),
                VertexInputRow(2.8, 2.2),
                VertexInputRow(2.8, 4.2),
                VertexInputRow(0.0, 4.2)
            )

            "TRAPEZOID" -> listOf(
                VertexInputRow(0.0, 0.0),
                VertexInputRow(5.0, 0.0),
                VertexInputRow(4.0, 3.2),
                VertexInputRow(1.0, 3.2)
            )

            "PENTAGON" -> listOf(
                VertexInputRow(0.0, 0.0),
                VertexInputRow(4.5, 0.0),
                VertexInputRow(4.5, 2.5),
                VertexInputRow(2.25, 4.2),
                VertexInputRow(0.0, 2.5)
            )

            else -> listOf(
                VertexInputRow(0.0, 0.0),
                VertexInputRow(4.0, 0.0),
                VertexInputRow(2.0, 3.5)
            )
        }
        _uiState.update { it.copy(vertexRows = rows) }
    }

    fun updateVertexRow(index: Int, x: Double? = null, y: Double? = null) {
        _uiState.update { state ->
            val updated = state.vertexRows.mapIndexed { idx, row ->
                if (idx == index) row.copy(x = x ?: row.x, y = y ?: row.y) else row
            }
            state.copy(vertexRows = updated)
        }
    }

    fun addVertexRow() {
        _uiState.update { state ->
            val last = state.vertexRows.lastOrNull() ?: VertexInputRow(0.0, 0.0)
            state.copy(vertexRows = state.vertexRows + VertexInputRow(last.x + 1.0, last.y))
        }
    }

    fun removeVertexRow(index: Int) {
        _uiState.update { state ->
            if (state.vertexRows.size <= 3) return@update state
            state.copy(vertexRows = state.vertexRows.filterIndexed { idx, _ -> idx != index })
        }
    }

    fun updateSideAngleRow(index: Int, length: Double? = null, turnAngle: Double? = null) {
        _uiState.update { state ->
            val updated = state.sideAngleRows.mapIndexed { idx, row ->
                if (idx == index) {
                    row.copy(
                        lengthMeters = length?.coerceAtLeast(0.2) ?: row.lengthMeters,
                        turnAngleDegrees = turnAngle ?: row.turnAngleDegrees
                    )
                } else row
            }
            state.copy(sideAngleRows = updated)
        }
    }

    fun addSideAngleRow() {
        _uiState.update { state ->
            state.copy(sideAngleRows = state.sideAngleRows + SideAngleInputRow(2.0, 90.0))
        }
    }

    fun removeSideAngleRow(index: Int) {
        _uiState.update { state ->
            if (state.sideAngleRows.size <= 2) return@update state
            state.copy(sideAngleRows = state.sideAngleRows.filterIndexed { idx, _ -> idx != index })
        }
    }

    // --- Ручное рисование (Способ B) ---

    fun setGridSnapStep(step: Double) {
        _uiState.update { it.copy(gridSnapStep = step) }
    }

    fun toggleDrawPanMode() {
        _uiState.update { it.copy(isPanModeInDraw = !it.isPanModeInDraw) }
    }

    fun panDrawViewport(delta: Offset) {
        _uiState.update { it.copy(drawViewport = it.drawViewport.panByScreenDelta(delta)) }
    }

    fun zoomDrawViewport(factor: Float, focalPoint: Offset? = null, canvasSize: Size = Size.Zero) {
        _uiState.update { state ->
            val next = if (focalPoint != null && canvasSize.width > 0f) {
                state.drawViewport.zoomAroundScreenPoint(factor, focalPoint, canvasSize)
            } else {
                state.drawViewport.zoomByFactorCentered(factor)
            }
            state.copy(drawViewport = next)
        }
    }

    fun onDrawCanvasTap(screenOffset: Offset, canvasSize: Size) {
        val state = _uiState.value
        val worldPt = state.drawViewport.screenToWorld(screenOffset, canvasSize)

        if (state.isDrawClosed) {
            // Выбор вершины для подсветки/перетаскивания
            val hitIdx = findVertexAtScreenOffset(state.drawnPoints, screenOffset, state.drawViewport, canvasSize)
            _uiState.update { it.copy(selectedVertexIndex = hitIdx) }
            return
        }

        // Если нажали близко к первой точке и уже >= 3 точек — замыкаем контур
        if (state.drawnPoints.size >= 3) {
            val firstScreen = state.drawViewport.worldToScreen(state.drawnPoints.first(), canvasSize)
            val distPx = kotlin.math.hypot(screenOffset.x - firstScreen.x, screenOffset.y - firstScreen.y)
            if (distPx <= 42f) {
                _uiState.update { it.copy(isDrawClosed = true, selectedVertexIndex = null) }
                return
            }
        }

        val snapped = ViewportState.snapPoint(worldPt, state.gridSnapStep)
        // Не дублируем совпадающую с последней точку
        val last = state.drawnPoints.lastOrNull()
        if (last != null && GeometryMath.distance(last, snapped) < 0.1) return

        _uiState.update {
            it.copy(
                drawnPoints = it.drawnPoints + snapped,
                selectedVertexIndex = it.drawnPoints.size
            )
        }
    }

    fun startDragVertex(screenOffset: Offset, canvasSize: Size): Int? {
        val state = _uiState.value
        val idx = findVertexAtScreenOffset(state.drawnPoints, screenOffset, state.drawViewport, canvasSize)
        if (idx != null) {
            _uiState.update { it.copy(selectedVertexIndex = idx) }
        }
        return idx
    }

    fun dragVertexTo(vertexIndex: Int, screenOffset: Offset, canvasSize: Size) {
        val state = _uiState.value
        if (vertexIndex !in state.drawnPoints.indices) return
        val worldPt = state.drawViewport.screenToWorld(screenOffset, canvasSize)
        val snapped = ViewportState.snapPoint(worldPt, state.gridSnapStep)
        _uiState.update { s ->
            val updated = s.drawnPoints.mapIndexed { idx, p ->
                if (idx == vertexIndex) snapped else p
            }
            s.copy(drawnPoints = updated)
        }
    }

    fun closeDrawnContour() {
        _uiState.update { state ->
            if (state.drawnPoints.size >= 3) {
                state.copy(isDrawClosed = true)
            } else state
        }
    }

    fun undoLastDrawnPoint() {
        _uiState.update { state ->
            when {
                state.isDrawClosed -> state.copy(isDrawClosed = false)
                state.drawnPoints.isNotEmpty() -> state.copy(
                    drawnPoints = state.drawnPoints.dropLast(1),
                    selectedVertexIndex = null
                )
                else -> state
            }
        }
    }

    fun clearDrawnPoints() {
        _uiState.update {
            it.copy(
                drawnPoints = emptyList(),
                isDrawClosed = false,
                selectedVertexIndex = null
            )
        }
    }

    /**
     * Корректировка длины стороны [wallIndex] после ручного рисования.
     */
    fun resizeDrawnSide(wallIndex: Int, newLengthMeters: Double) {
        if (newLengthMeters < GeometryEngine.MIN_WALL_LENGTH_M) return
        _uiState.update { state ->
            val pts = state.drawnPoints
            if (!state.isDrawClosed || wallIndex !in pts.indices) return@update state
            val start = pts[wallIndex]
            val endIdx = (wallIndex + 1) % pts.size
            val end = pts[endIdx]
            val currentLen = GeometryMath.distance(start, end)
            if (currentLen < GeometryMath.EPSILON) return@update state
            val scale = newLengthMeters / currentLen
            val movedEnd = Point2D(
                x = start.x + (end.x - start.x) * scale,
                y = start.y + (end.y - start.y) * scale
            )
            val updated = pts.mapIndexed { idx, p -> if (idx == endIdx) movedEnd else p }
            state.copy(drawnPoints = updated)
        }
    }

    private fun findVertexAtScreenOffset(
        points: List<Point2D>,
        screenOffset: Offset,
        viewport: ViewportState,
        canvasSize: Size
    ): Int? {
        var bestIdx: Int? = null
        var bestDist = 44f
        points.forEachIndexed { idx, pt ->
            val sp = viewport.worldToScreen(pt, canvasSize)
            val dist = kotlin.math.hypot(screenOffset.x - sp.x, screenOffset.y - sp.y)
            if (dist < bestDist) {
                bestDist = dist
                bestIdx = idx
            }
        }
        return bestIdx
    }

    fun createAndSaveRoom(onCreated: (String) -> Unit) {
        val state = _uiState.value
        val validation = state.validationResult
        if (!validation.isValid || state.isSaving) return

        val points = state.activePreviewPoints
        val room = if (state.mode == RoomCreationMode.DIMENSIONS &&
            state.dimensionsSubMode == DimensionsSubMode.RECTANGLE
        ) {
            PolygonBuilder.createRectangle(
                name = state.roomName,
                widthMeters = state.rectWidth,
                depthMeters = state.rectDepth,
                ceilingHeight = state.ceilingHeight,
                wallThickness = state.wallThickness
            )
        } else {
            PolygonBuilder.createFromPoints(
                name = state.roomName,
                points = points,
                ceilingHeight = state.ceilingHeight,
                wallThickness = state.wallThickness
            )
        }

        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            repository.saveRoom(room)
            _uiState.update { it.copy(isSaving = false) }
            onCreated(room.id)
        }
    }

    companion object {
        fun factory(repository: RoomRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return CreateRoomViewModel(repository) as T
                }
            }
    }
}
