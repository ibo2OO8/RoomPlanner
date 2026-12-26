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
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Bathtub
import androidx.compose.material.icons.outlined.ChildFriendly
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Countertops
import androidx.compose.material.icons.outlined.Fireplace
import androidx.compose.material.icons.outlined.Flip
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.LocalLaundryService
import androidx.compose.material.icons.outlined.OutdoorGrill
import androidx.compose.material.icons.outlined.Shower
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.Wc
import androidx.compose.material.icons.outlined.BeachAccess
import androidx.compose.material.icons.outlined.ChildCare
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Microwave
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.Piano
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.WineBar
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
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                                    label = { Text("Авторасстановка") },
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
                                label = { Text("ИИ-дизайн") },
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

                    val items = FurnitureCatalog.forRoom(selectedCategory)
                    LazyRow(
                        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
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
    FurnitureType.DINING_TABLE -> Icons.Outlined.TableRestaurant
    FurnitureType.CHAIR -> Icons.Outlined.Chair
    FurnitureType.BAR_COUNTER -> Icons.Outlined.Restaurant
    FurnitureType.RUG -> Icons.Outlined.CropSquare
    FurnitureType.PLANT -> Icons.Outlined.LocalFlorist
    FurnitureType.DECOR -> Icons.Outlined.Deck
    FurnitureType.CUSTOM_ITEM -> Icons.Outlined.CropSquare
    FurnitureType.CORNER_SOFA -> Icons.Outlined.Weekend
    FurnitureType.FIREPLACE -> Icons.Outlined.Fireplace
    FurnitureType.SIDE_TABLE -> Icons.Outlined.TableBar
    FurnitureType.DISPLAY_CABINET -> Icons.Outlined.Inventory2
    FurnitureType.SLIDING_WARDROBE -> Icons.Outlined.Checkroom
    FurnitureType.DRESSING_TABLE -> Icons.Outlined.Flip
    FurnitureType.CRIB -> Icons.Outlined.ChildFriendly
    FurnitureType.OFFICE_CHAIR -> Icons.Outlined.Chair
    FurnitureType.DINING_TABLE_LARGE -> Icons.Outlined.TableRestaurant
    FurnitureType.ROUND_TABLE -> Icons.Outlined.TableRestaurant
    FurnitureType.BAR_STOOL -> Icons.Outlined.Chair
    FurnitureType.STOVE -> Icons.Outlined.OutdoorGrill
    FurnitureType.SINK -> Icons.Outlined.WaterDrop
    FurnitureType.DISHWASHER -> Icons.Outlined.CleaningServices
    FurnitureType.HOOD -> Icons.Outlined.Air
    FurnitureType.BASE_CABINET -> Icons.Outlined.Countertops
    FurnitureType.CORNER_CABINET -> Icons.Outlined.Countertops
    FurnitureType.WALL_CABINET -> Icons.Outlined.Storage
    FurnitureType.PANTRY -> Icons.Outlined.Inventory2
    FurnitureType.KITCHEN_ISLAND -> Icons.Outlined.Countertops
    FurnitureType.BATHTUB -> Icons.Outlined.Bathtub
    FurnitureType.SHOWER -> Icons.Outlined.Shower
    FurnitureType.TOILET -> Icons.Outlined.Wc
    FurnitureType.WASHBASIN -> Icons.Outlined.WaterDrop
    FurnitureType.WASHING_MACHINE -> Icons.Outlined.LocalLaundryService
    FurnitureType.BATH_CABINET -> Icons.Outlined.Storage
    FurnitureType.SHOE_RACK -> Icons.Outlined.Inventory2
    FurnitureType.COAT_RACK -> Icons.Outlined.Checkroom
    FurnitureType.BENCH -> Icons.Outlined.Chair
    FurnitureType.MIRROR -> Icons.Outlined.Flip
    FurnitureType.CONSOLE -> Icons.Outlined.TableBar
    FurnitureType.HALL_WARDROBE -> Icons.Outlined.Checkroom
    FurnitureType.POUF -> Icons.Outlined.Circle
    FurnitureType.RECLINER -> Icons.Outlined.Weekend
    FurnitureType.PIANO -> Icons.Outlined.Piano
    FurnitureType.AQUARIUM -> Icons.Outlined.Pets
    FurnitureType.DAYBED -> Icons.Outlined.Weekend
    FurnitureType.CHEST -> Icons.Outlined.Inventory2
    FurnitureType.TALL_DRESSER -> Icons.Outlined.Storage
    FurnitureType.KITCHEN_NOOK -> Icons.Outlined.TableRestaurant
    FurnitureType.FRIDGE_LARGE -> Icons.Outlined.Kitchen
    FurnitureType.OVEN_TOWER -> Icons.Outlined.Microwave
    FurnitureType.TROLLEY -> Icons.Outlined.ShoppingCart
    FurnitureType.SIDEBOARD -> Icons.Outlined.Storage
    FurnitureType.CHINA_CABINET -> Icons.Outlined.Inventory2
    FurnitureType.DINING_BENCH -> Icons.Outlined.Chair
    FurnitureType.WINE_RACK -> Icons.Outlined.WineBar
    FurnitureType.TEA_TROLLEY -> Icons.Outlined.ShoppingCart
    FurnitureType.HIGH_CHAIR -> Icons.Outlined.ChildFriendly
    FurnitureType.KIDS_BED -> Icons.Outlined.SingleBed
    FurnitureType.BUNK_BED -> Icons.Outlined.Bed
    FurnitureType.KIDS_DESK -> Icons.Outlined.Desk
    FurnitureType.TOY_BOX -> Icons.Outlined.Inventory2
    FurnitureType.TOY_SHELF -> Icons.Outlined.Storage
    FurnitureType.PLAY_TENT -> Icons.Outlined.Home
    FurnitureType.CHANGING_TABLE -> Icons.Outlined.ChildCare
    FurnitureType.KIDS_WARDROBE -> Icons.Outlined.Checkroom
    FurnitureType.OFFICE_DESK -> Icons.Outlined.Desk
    FurnitureType.CORNER_DESK -> Icons.Outlined.Desk
    FurnitureType.STANDING_DESK -> Icons.Outlined.Desk
    FurnitureType.FILING_CABINET -> Icons.Outlined.Inventory2
    FurnitureType.PRINTER_STAND -> Icons.Outlined.Print
    FurnitureType.MEETING_TABLE -> Icons.Outlined.TableRestaurant
    FurnitureType.WHITEBOARD -> Icons.Outlined.Dashboard
    FurnitureType.COAT_STAND -> Icons.Outlined.Checkroom
    FurnitureType.SHOE_BENCH -> Icons.Outlined.Chair
    FurnitureType.UMBRELLA_STAND -> Icons.Outlined.BeachAccess
    FurnitureType.BIDET -> Icons.Outlined.Wc
    FurnitureType.DOUBLE_SINK -> Icons.Outlined.WaterDrop
    FurnitureType.CORNER_BATH -> Icons.Outlined.Bathtub
    FurnitureType.TOWEL_WARMER -> Icons.Outlined.WaterDrop
    FurnitureType.LAUNDRY_BASKET -> Icons.Outlined.Delete
    FurnitureType.CLOTHES_RAIL -> Icons.Outlined.Checkroom
    FurnitureType.WARDROBE_SHELVES -> Icons.Outlined.Storage
    FurnitureType.SHOE_SHELF -> Icons.Outlined.Inventory2
    FurnitureType.DRAWER_ISLAND -> Icons.Outlined.Countertops
    FurnitureType.IRONING_BOARD -> Icons.Outlined.Checkroom
    FurnitureType.LOUNGER -> Icons.Outlined.Deck
    FurnitureType.FOLDING_TABLE -> Icons.Outlined.TableBar
    FurnitureType.FOLDING_CHAIR -> Icons.Outlined.Chair
    FurnitureType.FLOWER_STAND -> Icons.Outlined.LocalFlorist
    FurnitureType.STORAGE_BOX -> Icons.Outlined.Inventory2
    FurnitureType.CLOTHES_DRYER -> Icons.Outlined.Checkroom
    FurnitureType.HAMMOCK_CHAIR -> Icons.Outlined.Chair
    FurnitureType.FLOOR_LAMP -> Icons.Outlined.Lightbulb
}

private fun iconForArchitectural(type: ArchitecturalElementType): ImageVector = when (type) {
    ArchitecturalElementType.DOOR -> Icons.Outlined.MeetingRoom
    ArchitecturalElementType.WINDOW -> Icons.Outlined.Window
    ArchitecturalElementType.PARTITION -> Icons.Outlined.BorderInner
    ArchitecturalElementType.INNER_WALL -> Icons.Outlined.DoorFront
    ArchitecturalElementType.COLUMN -> Icons.Outlined.ViewColumn
    ArchitecturalElementType.OBSTACLE -> Icons.Outlined.Sensors
}
