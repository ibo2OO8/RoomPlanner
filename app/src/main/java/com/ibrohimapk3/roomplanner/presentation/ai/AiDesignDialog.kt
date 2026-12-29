package com.ibrohimapk3.roomplanner.presentation.ai

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ibrohimapk3.roomplanner.domain.model.Furniture
import com.ibrohimapk3.roomplanner.domain.model.FurnitureCategory
import com.ibrohimapk3.roomplanner.domain.model.FurnitureType
import com.ibrohimapk3.roomplanner.domain.model.Room
import com.ibrohimapk3.roomplanner.domain.ai.AiLayoutPrompt
import com.ibrohimapk3.roomplanner.domain.ai.AiSpeed
import com.ibrohimapk3.roomplanner.domain.ai.AppliedVariant
import com.ibrohimapk3.roomplanner.presentation.room_editor.AiDesignUiState
import kotlin.math.max
import kotlin.math.min

private val selectableRoomTypes = listOf(
    FurnitureCategory.LIVING_ROOM to "Гостиная",
    FurnitureCategory.BEDROOM to "Спальня",
    FurnitureCategory.KITCHEN to "Кухня",
    FurnitureCategory.DINING_ROOM to "Столовая",
    FurnitureCategory.KIDS_ROOM to "Детская",
    FurnitureCategory.OFFICE to "Кабинет",
    FurnitureCategory.BATHROOM to "Ванная",
    FurnitureCategory.HALLWAY to "Прихожая",
    FurnitureCategory.DRESSING_ROOM to "Гардеробная",
    FurnitureCategory.BALCONY to "Балкон"
)

@Composable
fun AiDesignDialog(
    state: AiDesignUiState,
    room: Room,
    onRoomTypeSelected: (FurnitureCategory) -> Unit,
    onSpeedSelected: (AiSpeed) -> Unit,
    onWishesChanged: (String) -> Unit,
    onGenerate: () -> Unit,
    onApply: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ИИ-дизайн") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (room.furniture.isEmpty()) {
                    Text(
                        text = "ИИ сам подберёт мебель и расставит её. Выберите, что это за комната.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                "Дизайн создаётся на основе вашей мебели",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                AiLayoutPrompt.furnitureSummary(room),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                "ИИ обязательно использует эти предметы и может добавить недостающее, но не повторяет то, что у вас уже есть. " +
                                    "Результат можно отменить кнопкой «Отменить».",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    selectableRoomTypes.forEach { (category, label) ->
                        FilterChip(
                            selected = state.roomType == category,
                            onClick = { onRoomTypeSelected(category) },
                            enabled = !state.isLoading,
                            label = { Text(label) }
                        )
                    }
                }

                // Скорость: быстрее или лучше
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "Как создавать",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AiSpeed.entries.forEach { speed ->
                            FilterChip(
                                selected = state.speed == speed,
                                onClick = { onSpeedSelected(speed) },
                                enabled = !state.isLoading,
                                label = { Text(speed.label) }
                            )
                        }
                    }
                    Text(
                        state.speed.hint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OutlinedTextField(
                    value = state.wishes,
                    onValueChange = onWishesChanged,
                    enabled = !state.isLoading,
                    label = { Text("Пожелания (необязательно)") },
                    placeholder = { Text("Например: уютно, больше места у окна") },
                    modifier = Modifier.fillMaxWidth()
                )

                if (state.isLoading) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 3.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(if (state.speed == AiSpeed.FAST) "ИИ придумывает варианты…" else "ИИ продумывает варианты, это может занять до минуты…")
                    }
                } else {
                    state.notice?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                    }
                    if (state.hasRequested && state.variants.isEmpty() && state.notice == null) {
                        Text("Подходящих вариантов не нашлось. Попробуйте ещё раз.")
                    }
                    state.variants.forEachIndexed { index, variant ->
                        VariantCard(room = room, variant = variant, onApply = { onApply(index) })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onGenerate, enabled = !state.isLoading) {
                Text(if (state.hasRequested) "Ещё варианты" else "Создать дизайн")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Закрыть") }
        }
    )
}

@Composable
private fun VariantCard(room: Room, variant: AppliedVariant, onApply: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(variant.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            LayoutPreview(
                room = room,
                furniture = variant.room.furniture,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
            )
            if (variant.description.isNotBlank()) {
                Text(variant.description, style = MaterialTheme.typography.bodySmall)
            }
            val unplacedText = if (variant.unplaced.isEmpty()) "" else {
                " · не поместилось: " + variant.unplaced.joinToString(", ") { typeName(it) }
            }
            Text(
                text = "Предметов: ${variant.furnitureCount}" +
                    (if (variant.addedCount > 0) " (добавлено: ${variant.addedCount})" else "") +
                    unplacedText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(onClick = onApply, modifier = Modifier.fillMaxWidth()) {
                Text("Применить")
            }
        }
    }
}

private fun typeName(type: FurnitureType): String = type.displayName

/** Маленький вид сверху: контур комнаты и мебель. Тёмная полоса у предмета — его «спинка». */
@Composable
private fun LayoutPreview(room: Room, furniture: List<Furniture>, modifier: Modifier = Modifier) {
    val outlineColor = MaterialTheme.colorScheme.outline
    val floorColor = MaterialTheme.colorScheme.surfaceVariant

    Canvas(modifier = modifier) {
        val points = room.vertices
        if (points.size < 3) return@Canvas

        val minX = points.minOf { it.x }
        val maxX = points.maxOf { it.x }
        val minY = points.minOf { it.y }
        val maxY = points.maxOf { it.y }
        val roomWidth = max(maxX - minX, 0.1).toFloat()
        val roomDepth = max(maxY - minY, 0.1).toFloat()

        val pad = 8.dp.toPx()
        val scale = min((size.width - 2 * pad) / roomWidth, (size.height - 2 * pad) / roomDepth)
        val offsetX = (size.width - roomWidth * scale) / 2f
        val offsetY = (size.height - roomDepth * scale) / 2f

        fun px(x: Double): Float = offsetX + (x - minX).toFloat() * scale
        fun py(y: Double): Float = offsetY + (y - minY).toFloat() * scale

        val outline = Path().apply {
            moveTo(px(points[0].x), py(points[0].y))
            for (i in 1 until points.size) lineTo(px(points[i].x), py(points[i].y))
            close()
        }
        drawPath(outline, color = floorColor)
        drawPath(outline, color = outlineColor, style = Stroke(width = 2.dp.toPx()))

        furniture.forEach { item ->
            val cx = px(item.x)
            val cy = py(item.y)
            val w = item.width.toFloat() * scale
            val d = item.depth.toFloat() * scale
            val isRug = item.type == FurnitureType.RUG
            rotate(degrees = item.rotation.toFloat(), pivot = Offset(cx, cy)) {
                drawRect(
                    color = Color(item.colorHex).copy(alpha = if (isRug) 0.5f else 0.95f),
                    topLeft = Offset(cx - w / 2f, cy - d / 2f),
                    size = Size(w, d)
                )
                if (!isRug) {
                    drawRect(
                        color = Color.Black.copy(alpha = 0.35f),
                        topLeft = Offset(cx - w / 2f, cy - d / 2f),
                        size = Size(w, max(2f, d * 0.15f))
                    )
                }
            }
        }
    }
}
