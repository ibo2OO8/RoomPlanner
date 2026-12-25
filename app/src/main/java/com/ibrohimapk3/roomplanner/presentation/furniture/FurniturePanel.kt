package com.ibrohimapk3.roomplanner.presentation.furniture

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bed
import androidx.compose.material.icons.outlined.BorderInner
import androidx.compose.material.icons.outlined.Chair
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.CropSquare
import androidx.compose.material.icons.outlined.Deck
import androidx.compose.material.icons.outlined.Desk
import androidx.compose.material.icons.outlined.DoorFront
import androidx.compose.material.icons.outlined.Kitchen
import androidx.compose.material.icons.outlined.LocalFlorist
import androidx.compose.material.icons.outlined.MeetingRoom
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.SingleBed
import androidx.compose.material.icons.outlined.TableBar
import androidx.compose.material.icons.outlined.TableRestaurant
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewColumn
import androidx.compose.material.icons.outlined.ViewStream
import androidx.compose.material.icons.outlined.Weekend
import androidx.compose.material.icons.outlined.Window
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ibrohimapk3.roomplanner.core.ui.ArchDivider
import com.ibrohimapk3.roomplanner.core.ui.ArchFilterChip
import com.ibrohimapk3.roomplanner.core.ui.ArchTokens
import com.ibrohimapk3.roomplanner.core.ui.formatMeters
import com.ibrohimapk3.roomplanner.domain.model.ArchitecturalElementType
import com.ibrohimapk3.roomplanner.domain.model.FurnitureCatalog
import com.ibrohimapk3.roomplanner.domain.model.FurnitureCatalogItem
import com.ibrohimapk3.roomplanner.domain.model.FurnitureCategory
import com.ibrohimapk3.roomplanner.domain.model.FurnitureType
import com.ibrohimapk3.roomplanner.presentation.room_editor.EditorBottomTab
import com.ibrohimapk3.roomplanner.presentation.room_editor.PendingPlacement
import com.ibrohimapk3.roomplanner.ui.theme.ArchBackground
import com.ibrohimapk3.roomplanner.ui.theme.ArchDivider
import com.ibrohimapk3.roomplanner.ui.theme.ArchSelection
import com.ibrohimapk3.roomplanner.ui.theme.ArchSelectionTint
import com.ibrohimapk3.roomplanner.ui.theme.ArchSurface
import com.ibrohimapk3.roomplanner.ui.theme.ArchTextPrimary
import com.ibrohimapk3.roomplanner.ui.theme.ArchTextSecondary

@Composable
fun EditorBottomLibraryPanel(
    activeTab: EditorBottomTab,
    selectedCategory: FurnitureCategory,
    pendingPlacement: PendingPlacement?,
    onTabSelected: (EditorBottomTab) -> Unit,
    onCategorySelected: (FurnitureCategory) -> Unit,
    onAddFurniture: (FurnitureType) -> Unit,
    onAddArchitecturalElement: (ArchitecturalElementType) -> Unit,
    onAutoArrange: (FurnitureCategory) -> Unit,
    onAiDesign: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = ArchSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            ArchDivider()

            Row(modifier = Modifier.fillMaxWidth()) {
                EditorBottomTab.entries.forEach { tab ->
                    val isSelected = activeTab == tab
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onTabSelected(tab) },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = tab.title,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isSelected) ArchTextPrimary else ArchTextSecondary,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                                .background(if (isSelected) ArchTextPrimary else Color.Transparent)
                        )
                    }
                }
            }
            ArchDivider()

            when (activeTab) {
                EditorBottomTab.FURNITURE -> {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(FurnitureCategory.entries) { category ->
                            ArchFilterChip(
                                label = category.displayName,
                                selected = category == selectedCategory,
                                onClick = { onCategorySelected(category) },
                                // тот же размер текста, что у кнопок «Авторасстановка» и «ИИ-дизайн»
                                textStyle = MaterialTheme.typography.labelLarge
                            )
                        }
                        // Набор мебели для выбранной комнаты расставляется одной кнопкой
                        if (selectedCategory != FurnitureCategory.OTHER) {
                            item(key = "auto_arrange") {
                                AssistChip(
                                    onClick = { onAutoArrange(selectedCategory) },
                                    modifier = Modifier.height(32.dp),
                                    label = { Text("Авторасстановка", style = MaterialTheme.typography.labelLarge) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Outlined.Tune,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                )
                            }
                        }
                        // ИИ придумывает дизайн всей комнаты (3 варианта на выбор)
                        item(key = "ai_design") {
                            AssistChip(
                                onClick = onAiDesign,
                                modifier = Modifier.height(32.dp),
                                label = { Text("ИИ-дизайн", style = MaterialTheme.typography.labelLarge) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Outlined.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            )
                        }
                    }

                    val items = FurnitureCatalog.byCategory(selectedCategory)
                    LazyRow(
                        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(items, key = { it.type.name }) { item ->
                            val isArmed = (pendingPlacement as? PendingPlacement.FurnitureItem)?.type == item.type
                            FurnitureCatalogCard(
                                item = item,
                                isSelected = isArmed,
                                onClick = { onAddFurniture(item.type) }
                            )
                        }
                    }
                }

                EditorBottomTab.ARCHITECTURE -> {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(ArchitecturalElementType.entries) { elementType ->
                            val isArmed = (pendingPlacement as? PendingPlacement.ArchitecturalItem)?.type == elementType
                            ArchitecturalElementCard(
                                type = elementType,
                                isSelected = isArmed,
                                onClick = { onAddArchitecturalElement(elementType) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FurnitureCatalogCard(
    item: FurnitureCatalogItem,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(120.dp)
            .clip(RoundedCornerShape(ArchTokens.CornerRadius))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(ArchTokens.CornerRadius),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else ArchTokens.BorderWidth,
            color = if (isSelected) ArchSelection else ArchDivider
        ),
        color = if (isSelected) ArchSelectionTint else ArchBackground
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(ArchSurface)
                        .border(ArchTokens.BorderWidth, ArchDivider, RoundedCornerShape(6.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = iconForFurniture(item.type),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = if (isSelected) ArchSelection else ArchTextPrimary
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
            }
            Text(
                text = item.defaultName,
                style = MaterialTheme.typography.labelLarge,
                color = ArchTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${formatMeters(item.defaultWidth)} × ${formatMeters(item.defaultDepth)} м",
                style = MaterialTheme.typography.labelSmall,
                color = ArchTextSecondary
            )
        }
    }
}

@Composable
private fun ArchitecturalElementCard(
    type: ArchitecturalElementType,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val subtitle = when (type) {
        ArchitecturalElementType.DOOR -> "0.90 м (к стене)"
        ArchitecturalElementType.WINDOW -> "1.40 м (к стене)"
        ArchitecturalElementType.PARTITION -> "1.80 × 0.12 м"
        ArchitecturalElementType.INNER_WALL -> "2.40 × 0.15 м"
        ArchitecturalElementType.COLUMN -> "0.45 × 0.45 м"
        ArchitecturalElementType.OBSTACLE -> "0.80 × 0.60 м"
    }

    Surface(
        modifier = Modifier
            .width(132.dp)
            .clip(RoundedCornerShape(ArchTokens.CornerRadius))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(ArchTokens.CornerRadius),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else ArchTokens.BorderWidth,
            color = if (isSelected) ArchSelection else ArchDivider
        ),
        color = if (isSelected) ArchSelectionTint else ArchBackground
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(ArchSurface)
                    .border(ArchTokens.BorderWidth, ArchDivider, RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = iconForArchitectural(type),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = if (isSelected) ArchSelection else ArchTextPrimary
                )
            }
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = type.displayName,
                style = MaterialTheme.typography.labelLarge,
                color = ArchTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = ArchTextSecondary
            )
        }
    }
}

private fun iconForFurniture(type: FurnitureType): ImageVector = when (type) {
    FurnitureType.SOFA -> Icons.Outlined.Weekend
    FurnitureType.ARMCHAIR -> Icons.Outlined.Chair
    FurnitureType.COFFEE_TABLE -> Icons.Outlined.TableBar
    FurnitureType.TV -> Icons.Outlined.Tv
    FurnitureType.TV_STAND -> Icons.Outlined.ViewStream
    FurnitureType.BOOKCASE -> Icons.AutoMirrored.Outlined.MenuBook
    FurnitureType.SHELVES -> Icons.Outlined.ViewStream
    FurnitureType.SINGLE_BED -> Icons.Outlined.SingleBed
    FurnitureType.DOUBLE_BED -> Icons.Outlined.Bed
    FurnitureType.WARDROBE -> Icons.Outlined.Checkroom
    FurnitureType.NIGHTSTAND -> Icons.Outlined.CropSquare
    FurnitureType.DRESSER -> Icons.Outlined.ViewStream
    FurnitureType.DESK -> Icons.Outlined.Desk
    FurnitureType.KITCHEN_SET -> Icons.Outlined.Kitchen
    FurnitureType.REFRIGERATOR -> Icons.Outlined.Kitchen
    FurnitureType.STOVE -> Icons.Outlined.Kitchen
    FurnitureType.OVEN -> Icons.Outlined.Kitchen
    FurnitureType.SINK -> Icons.Outlined.Kitchen
    FurnitureType.DISHWASHER -> Icons.Outlined.Kitchen
    FurnitureType.MICROWAVE -> Icons.Outlined.Kitchen
    FurnitureType.RANGE_HOOD -> Icons.Outlined.Kitchen
    FurnitureType.KITCHEN_ISLAND -> Icons.Outlined.TableRestaurant
    FurnitureType.PANTRY -> Icons.Outlined.Kitchen
    FurnitureType.DINING_TABLE -> Icons.Outlined.TableRestaurant
    FurnitureType.CHAIR -> Icons.Outlined.Chair
    FurnitureType.BAR_STOOL -> Icons.Outlined.Chair
    FurnitureType.BAR_COUNTER -> Icons.Outlined.Restaurant
    FurnitureType.RUG -> Icons.Outlined.CropSquare
    FurnitureType.PLANT -> Icons.Outlined.LocalFlorist
    FurnitureType.DECOR -> Icons.Outlined.Deck
    FurnitureType.CUSTOM_ITEM -> Icons.Outlined.CropSquare
}

private fun iconForArchitectural(type: ArchitecturalElementType): ImageVector = when (type) {
    ArchitecturalElementType.DOOR -> Icons.Outlined.MeetingRoom
    ArchitecturalElementType.WINDOW -> Icons.Outlined.Window
    ArchitecturalElementType.PARTITION -> Icons.Outlined.BorderInner
    ArchitecturalElementType.INNER_WALL -> Icons.Outlined.DoorFront
    ArchitecturalElementType.COLUMN -> Icons.Outlined.ViewColumn
    ArchitecturalElementType.OBSTACLE -> Icons.Outlined.Sensors
}
