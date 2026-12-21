package com.ibrohimapk3.roomplanner.presentation.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.RotateLeft
import androidx.compose.material.icons.automirrored.outlined.RotateRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ibrohimapk3.roomplanner.core.ui.ArchDivider
import com.ibrohimapk3.roomplanner.core.ui.ArchFilterChip
import com.ibrohimapk3.roomplanner.core.ui.ArchTokens
import com.ibrohimapk3.roomplanner.core.ui.ArchToolIconButton
import com.ibrohimapk3.roomplanner.core.ui.DecimalInputField
import com.ibrohimapk3.roomplanner.core.ui.archTextFieldColors
import com.ibrohimapk3.roomplanner.core.ui.formatMeters
import com.ibrohimapk3.roomplanner.domain.model.ArchitecturalElement
import com.ibrohimapk3.roomplanner.domain.model.ArchitecturalElementType
import com.ibrohimapk3.roomplanner.domain.model.DoorSwingDirection
import com.ibrohimapk3.roomplanner.domain.model.Furniture
import com.ibrohimapk3.roomplanner.domain.model.Wall
import com.ibrohimapk3.roomplanner.ui.theme.ArchDivider
import com.ibrohimapk3.roomplanner.ui.theme.ArchError
import com.ibrohimapk3.roomplanner.ui.theme.ArchSelection
import com.ibrohimapk3.roomplanner.ui.theme.ArchSurface
import com.ibrohimapk3.roomplanner.ui.theme.ArchSurfaceSubtle
import com.ibrohimapk3.roomplanner.ui.theme.ArchTextPrimary
import com.ibrohimapk3.roomplanner.ui.theme.ArchTextSecondary
import kotlin.math.roundToInt

private val FurnitureColorSwatches = listOf(
    0xFF5C6BC0L,
    0xFF26A69AL,
    0xFF8D6E63L,
    0xFF78909CL,
    0xFF66BB6AL,
    0xFFFFB74DL,
    0xFF37474FL,
    0xFFD7CCC8L
)

@Composable
fun SelectedObjectPropertiesPanel(
    selectedCount: Int,
    selectedFurniture: Furniture?,
    selectedElement: ArchitecturalElement?,
    roomWalls: List<Wall>,
    isExpanded: Boolean,
    onToggleExpanded: () -> Unit,
    onUpdateFurniture: (
        name: String?,
        x: Double?,
        y: Double?,
        width: Double?,
        depth: Double?,
        rotation: Double?,
        colorHex: Long?
    ) -> Unit,
    onRotateFurnitureBy: (Double) -> Unit,
    onUpdateElement: (
        name: String?,
        x: Double?,
        y: Double?,
        width: Double?,
        depth: Double?,
        rotation: Double?,
        wallId: String?,
        wallOffsetRatio: Double?,
        swingDirection: DoorSwingDirection?
    ) -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
            ),
        shape = RoundedCornerShape(ArchTokens.CornerRadiusLarge),
        color = ArchSurface,
        border = BorderStroke(ArchTokens.BorderWidth, ArchDivider),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (isExpanded) {
                        Modifier
                            .heightIn(max = 264.dp)
                            .verticalScroll(rememberScrollState())
                    } else {
                        Modifier
                    }
                )
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onToggleExpanded),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (isExpanded) Icons.Outlined.ExpandMore else Icons.Outlined.ExpandLess,
                    contentDescription = if (isExpanded) "Свернуть характеристики" else "Развернуть характеристики",
                    modifier = Modifier.size(20.dp),
                    tint = ArchSelection
                )
                Spacer(modifier = Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            selectedCount > 1 -> "Выбрано объектов: $selectedCount"
                            selectedFurniture != null -> selectedFurniture.name
                            selectedElement != null -> selectedElement.name
                            else -> "Свойства"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = ArchTextPrimary,
                        maxLines = 1
                    )
                    if (!isExpanded) {
                        val subtitle = when {
                            selectedCount > 1 -> "Нажмите, чтобы развернуть"
                            selectedFurniture != null ->
                                "${formatMeters(selectedFurniture.width)} × ${formatMeters(selectedFurniture.depth)} м • ${selectedFurniture.rotation.roundToInt()}°"
                            selectedElement != null ->
                                "${formatMeters(selectedElement.width)} × ${formatMeters(selectedElement.depth)} м"
                            else -> null
                        }
                        if (subtitle != null) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = ArchTextSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
                if (selectedCount == 1 && selectedFurniture != null && !isExpanded) {
                    IconButton(
                        onClick = { onRotateFurnitureBy(90.0) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Outlined.RotateRight,
                            contentDescription = "Повернуть на 90°",
                            tint = ArchTextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                IconButton(onClick = onDuplicate, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Outlined.ContentCopy,
                        contentDescription = "Дублировать",
                        tint = ArchTextPrimary,
                        modifier = Modifier.size(17.dp)
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = "Удалить",
                        tint = ArchError,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Outlined.Close,
                        contentDescription = "Скрыть",
                        tint = ArchTextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (isExpanded) {
                ArchDivider()
                if (selectedCount > 1) {
                    Text(
                        text = "Перетаскивайте выделенную группу на плане или используйте кнопки дублирования и удаления.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ArchTextSecondary
                    )
                } else if (selectedFurniture != null) {
                    FurniturePropertiesContent(
                        furniture = selectedFurniture,
                        onUpdate = onUpdateFurniture,
                        onRotateBy = onRotateFurnitureBy
                    )
                } else if (selectedElement != null) {
                    ArchitecturalElementPropertiesContent(
                        element = selectedElement,
                        walls = roomWalls,
                        onUpdate = onUpdateElement
                    )
                }
            }
        }
    }
}

@Composable
private fun FurniturePropertiesContent(
    furniture: Furniture,
    onUpdate: (
        name: String?,
        x: Double?,
        y: Double?,
        width: Double?,
        depth: Double?,
        rotation: Double?,
        colorHex: Long?
    ) -> Unit,
    onRotateBy: (Double) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedTextField(
            value = furniture.name,
            onValueChange = { onUpdate(it, null, null, null, null, null, null) },
            label = { Text("Название", style = MaterialTheme.typography.labelMedium) },
            singleLine = true,
            shape = RoundedCornerShape(ArchTokens.CornerRadius),
            colors = archTextFieldColors(),
            modifier = Modifier.weight(1f)
        )
        ArchToolIconButton(
            icon = Icons.AutoMirrored.Outlined.RotateLeft,
            contentDescription = "-45°",
            onClick = { onRotateBy(-45.0) }
        )
        ArchToolIconButton(
            icon = Icons.AutoMirrored.Outlined.RotateRight,
            contentDescription = "+45°",
            onClick = { onRotateBy(45.0) }
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(ArchTokens.CornerRadius))
                .background(ArchSurfaceSubtle)
                .border(ArchTokens.BorderWidth, ArchDivider, RoundedCornerShape(ArchTokens.CornerRadius))
                .clickable { onRotateBy(90.0) }
                .padding(horizontal = 10.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "+90°",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = ArchTextPrimary
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        DecimalInputField(
            value = furniture.width,
            onValueChange = { onUpdate(null, null, null, it, null, null, null) },
            label = "Ширина",
            minValue = 0.15,
            maxValue = 15.0,
            modifier = Modifier.weight(1f)
        )
        DecimalInputField(
            value = furniture.depth,
            onValueChange = { onUpdate(null, null, null, null, it, null, null) },
            label = "Глубина",
            minValue = 0.1,
            maxValue = 15.0,
            modifier = Modifier.weight(1f)
        )
        DecimalInputField(
            value = furniture.rotation,
            onValueChange = { onUpdate(null, null, null, null, null, it, null) },
            label = "Угол",
            suffix = "°",
            decimals = 0,
            minValue = 0.0,
            maxValue = 360.0,
            modifier = Modifier.weight(0.9f)
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DecimalInputField(
            value = furniture.x,
            onValueChange = { onUpdate(null, it, null, null, null, null, null) },
            label = "X",
            modifier = Modifier.weight(1f)
        )
        DecimalInputField(
            value = furniture.y,
            onValueChange = { onUpdate(null, null, it, null, null, null, null) },
            label = "Y",
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(2.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FurnitureColorSwatches.take(5).forEach { hex ->
                val isSelected = furniture.colorHex == hex
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color(hex))
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) ArchSelection else ArchDivider,
                            shape = CircleShape
                        )
                        .clickable { onUpdate(null, null, null, null, null, null, hex) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ArchitecturalElementPropertiesContent(
    element: ArchitecturalElement,
    walls: List<Wall>,
    onUpdate: (
        name: String?,
        x: Double?,
        y: Double?,
        width: Double?,
        depth: Double?,
        rotation: Double?,
        wallId: String?,
        wallOffsetRatio: Double?,
        swingDirection: DoorSwingDirection?
    ) -> Unit
) {
    if (element.type.requiresWallAttachment) {
        Text(
            text = "Привязка к стене",
            style = MaterialTheme.typography.labelMedium,
            color = ArchTextSecondary
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            walls.forEachIndexed { idx, wall ->
                ArchFilterChip(
                    label = "Стена ${idx + 1}",
                    selected = element.wallId == wall.id,
                    useAccentSelection = true,
                    onClick = { onUpdate(null, null, null, null, null, null, wall.id, null, null) }
                )
            }
        }

        val ratio = (element.wallOffsetRatio ?: 0.5).toFloat()
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Позиция: ${(ratio * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelMedium,
                color = ArchTextPrimary,
                modifier = Modifier.width(92.dp)
            )
            Slider(
                value = ratio,
                onValueChange = { newRatio ->
                    onUpdate(null, null, null, null, null, null, null, newRatio.toDouble(), null)
                },
                valueRange = 0.08f..0.92f,
                colors = SliderDefaults.colors(
                    thumbColor = ArchSelection,
                    activeTrackColor = ArchSelection,
                    inactiveTrackColor = ArchDivider
                ),
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DecimalInputField(
                value = element.width,
                onValueChange = { onUpdate(null, null, null, it, null, null, null, null, null) },
                label = "Ширина проёма",
                minValue = 0.4,
                maxValue = 5.0,
                modifier = Modifier.weight(1f)
            )
            DecimalInputField(
                value = element.depth,
                onValueChange = { onUpdate(null, null, null, null, it, null, null, null, null) },
                label = "Толщина",
                minValue = 0.05,
                maxValue = 1.0,
                modifier = Modifier.weight(1f)
            )
        }

        if (element.type == ArchitecturalElementType.DOOR) {
            Text(
                text = "Открывание двери",
                style = MaterialTheme.typography.labelMedium,
                color = ArchTextSecondary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DoorSwingDirection.entries.forEach { dir ->
                    ArchFilterChip(
                        label = dir.displayName,
                        selected = element.swingDirection == dir,
                        useAccentSelection = true,
                        onClick = { onUpdate(null, null, null, null, null, null, null, null, dir) }
                    )
                }
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DecimalInputField(
                value = element.width,
                onValueChange = { onUpdate(null, null, null, it, null, null, null, null, null) },
                label = "Ширина / Длина",
                minValue = 0.15,
                maxValue = 15.0,
                modifier = Modifier.weight(1f)
            )
            DecimalInputField(
                value = element.depth,
                onValueChange = { onUpdate(null, null, null, null, it, null, null, null, null) },
                label = "Толщина / Глубина",
                minValue = 0.05,
                maxValue = 15.0,
                modifier = Modifier.weight(1f)
            )
            DecimalInputField(
                value = element.rotation,
                onValueChange = { onUpdate(null, null, null, null, null, it, null, null, null) },
                label = "Угол",
                suffix = "°",
                decimals = 0,
                minValue = 0.0,
                maxValue = 360.0,
                modifier = Modifier.weight(0.9f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DecimalInputField(
                value = element.x,
                onValueChange = { onUpdate(null, it, null, null, null, null, null, null, null) },
                label = "X",
                modifier = Modifier.weight(1f)
            )
            DecimalInputField(
                value = element.y,
                onValueChange = { onUpdate(null, null, it, null, null, null, null, null, null) },
                label = "Y",
                modifier = Modifier.weight(1f)
            )
        }
    }
}
