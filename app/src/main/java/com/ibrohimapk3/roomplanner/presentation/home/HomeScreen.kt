package com.ibrohimapk3.roomplanner.presentation.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Architecture
import androidx.compose.material.icons.outlined.Chair
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ibrohimapk3.roomplanner.core.ui.ArchEmptyState
import com.ibrohimapk3.roomplanner.core.ui.ArchPrimaryButton
import com.ibrohimapk3.roomplanner.core.ui.ArchSectionHeader
import com.ibrohimapk3.roomplanner.core.ui.ArchSurfacePanel
import com.ibrohimapk3.roomplanner.core.ui.ArchTokens
import com.ibrohimapk3.roomplanner.core.ui.ArchTopBar
import com.ibrohimapk3.roomplanner.domain.model.RoomSummary
import com.ibrohimapk3.roomplanner.ui.theme.ArchAccent
import com.ibrohimapk3.roomplanner.ui.theme.ArchBackground
import com.ibrohimapk3.roomplanner.ui.theme.ArchDivider
import com.ibrohimapk3.roomplanner.ui.theme.ArchError
import com.ibrohimapk3.roomplanner.ui.theme.ArchGrid
import com.ibrohimapk3.roomplanner.ui.theme.ArchSurface
import com.ibrohimapk3.roomplanner.ui.theme.ArchTextPrimary
import com.ibrohimapk3.roomplanner.ui.theme.ArchTextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onCreateRoomClick: () -> Unit,
    onOpenRoomClick: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = ArchBackground,
        topBar = {
            ArchTopBar(
                title = "Room Planner",
                subtitle = "2D архитектурный планировщик",
                leadingContent = {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(ArchTokens.CornerRadius))
                            .background(ArchTextPrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Architecture,
                            contentDescription = null,
                            tint = ArchSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
        ) {
            when {
                state.isLoading -> {
                    CircularProgressIndicator(
                        color = ArchTextPrimary,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                state.projects.isEmpty() -> {
                    ArchEmptyState(
                        icon = Icons.Outlined.Architecture,
                        title = "Пока нет сохранённых комнат",
                        description = "Задайте точные размеры или нарисуйте контур помещения на сетке, добавьте двери, окна и расставьте мебель в реальном масштабе.",
                        actionText = "Создать первую комнату",
                        actionIcon = Icons.Outlined.Add,
                        onActionClick = onCreateRoomClick,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp)
                    )
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item(key = "dashboard_header") {
                            ArchSurfacePanel(
                                contentPadding = PaddingValues(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Рабочие планы",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = ArchTextPrimary
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "Выберите комнату для редактирования или создайте новый чертёж",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ArchTextSecondary
                                        )
                                    }
                                    ArchPrimaryButton(
                                        text = "Создать",
                                        icon = Icons.Outlined.Add,
                                        onClick = onCreateRoomClick
                                    )
                                }
                            }
                        }

                        item(key = "projects_section_header") {
                            ArchSectionHeader(
                                title = "Сохранённые проекты",
                                trailing = "${state.projects.size}",
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }

                        items(
                            items = state.projects,
                            key = { it.id }
                        ) { project ->
                            RoomProjectCard(
                                project = project,
                                onOpen = { onOpenRoomClick(project.id) },
                                onDelete = { viewModel.requestDelete(project) }
                            )
                        }
                    }
                }
            }
        }
    }

    state.pendingDeleteProject?.let { target ->
        AlertDialog(
            onDismissRequest = viewModel::cancelDelete,
            containerColor = ArchSurface,
            shape = RoundedCornerShape(ArchTokens.CornerRadiusLarge),
            title = {
                Text(
                    text = "Удалить проект?",
                    style = MaterialTheme.typography.titleMedium,
                    color = ArchTextPrimary
                )
            },
            text = {
                Text(
                    text = "Комната «${target.name}» будет удалена без возможности восстановления.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ArchTextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmDelete) {
                    Text(
                        text = "Удалить",
                        color = ArchError,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelDelete) {
                    Text("Отмена", color = ArchTextSecondary)
                }
            }
        )
    }
}

@Composable
private fun RoomProjectCard(
    project: RoomSummary,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    val dateFormatter = remember {
        SimpleDateFormat("dd.MM.yyyy, HH:mm", Locale.getDefault())
    }
    val formattedDate = remember(project.updatedAt) {
        dateFormatter.format(Date(project.updatedAt))
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(ArchTokens.CornerRadius))
            .clickable(onClick = onOpen),
        shape = RoundedCornerShape(ArchTokens.CornerRadius),
        color = ArchSurface,
        border = BorderStroke(ArchTokens.BorderWidth, ArchDivider)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProjectBlueprintThumbnail(
                widthMeters = project.boundingWidth,
                depthMeters = project.boundingDepth,
                modifier = Modifier.size(54.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = project.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = ArchTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = String.format(
                        Locale.US,
                        "%.2f × %.2f м  •  %.2f м²  •  h %.2f м",
                        project.boundingWidth,
                        project.boundingDepth,
                        project.areaSqMeters,
                        project.ceilingHeight
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = ArchTextSecondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Chair,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = ArchAccent
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${project.furnitureCount}",
                            style = MaterialTheme.typography.labelMedium,
                            color = ArchTextPrimary
                        )
                    }
                    Text(
                        text = formattedDate,
                        style = MaterialTheme.typography.labelSmall,
                        color = ArchTextSecondary
                    )
                }
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Удалить проект",
                    tint = ArchTextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun ProjectBlueprintThumbnail(
    widthMeters: Double,
    depthMeters: Double,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(ArchBackground)
            .border(ArchTokens.BorderWidth, ArchDivider, RoundedCornerShape(6.dp))
    ) {
        // Тонкая чертёжная сетка 4x4
        val stepX = size.width / 4f
        val stepY = size.height / 4f
        for (i in 1..3) {
            drawLine(ArchGrid, Offset(stepX * i, 0f), Offset(stepX * i, size.height), strokeWidth = 1f)
            drawLine(ArchGrid, Offset(0f, stepY * i), Offset(size.width, stepY * i), strokeWidth = 1f)
        }

        val w = widthMeters.coerceAtLeast(0.5).toFloat()
        val d = depthMeters.coerceAtLeast(0.5).toFloat()
        val pad = size.minDimension * 0.18f
        val availW = size.width - pad * 2f
        val availH = size.height - pad * 2f
        val scale = minOf(availW / w, availH / d)
        val rectW = w * scale
        val rectH = d * scale
        val topLeft = Offset((size.width - rectW) / 2f, (size.height - rectH) / 2f)

        drawRect(
            color = ArchSurface,
            topLeft = topLeft,
            size = Size(rectW, rectH)
        )
        drawRect(
            color = ArchTextPrimary,
            topLeft = topLeft,
            size = Size(rectW, rectH),
            style = Stroke(width = 2.2f)
        )
        // Акцентная отметка угла
        drawCircle(
            color = ArchAccent,
            radius = 2.2f,
            center = topLeft
        )
    }
}
