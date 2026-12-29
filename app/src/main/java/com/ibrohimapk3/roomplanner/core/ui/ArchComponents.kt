package com.ibrohimapk3.roomplanner.core.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ibrohimapk3.roomplanner.ui.theme.ArchDivider
import com.ibrohimapk3.roomplanner.ui.theme.ArchSelection
import com.ibrohimapk3.roomplanner.ui.theme.ArchSelectionTint
import com.ibrohimapk3.roomplanner.ui.theme.ArchSurface
import com.ibrohimapk3.roomplanner.ui.theme.ArchSurfaceSubtle
import com.ibrohimapk3.roomplanner.ui.theme.ArchTextPrimary
import com.ibrohimapk3.roomplanner.ui.theme.ArchTextSecondary

object ArchTokens {
    val CornerRadius = 8.dp
    val CornerRadiusLarge = 10.dp
    val ButtonHeight = 42.dp
    val IconButtonSize = 36.dp
    val BorderWidth = 1.dp
}

@Composable
fun ArchDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier,
        thickness = ArchTokens.BorderWidth,
        color = ArchDivider
    )
}

@Composable
fun ArchTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onNavigateBack: (() -> Unit)? = null,
    leadingContent: (@Composable () -> Unit)? = null,
    onTitleClick: (() -> Unit)? = null,
    titleTrailing: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = ArchSurface
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .height(54.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onNavigateBack != null) {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Назад",
                            tint = ArchTextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                } else if (leadingContent != null) {
                    Box(modifier = Modifier.padding(start = 8.dp, end = 10.dp)) {
                        leadingContent()
                    }
                } else {
                    Spacer(modifier = Modifier.width(8.dp))
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .then(
                            if (onTitleClick != null) {
                                Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable(onClick = onTitleClick)
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            } else {
                                Modifier.padding(horizontal = 4.dp)
                            }
                        )
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = ArchTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (titleTrailing != null) {
                            Spacer(modifier = Modifier.width(4.dp))
                            titleTrailing()
                        }
                    }
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = ArchTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    content = actions
                )
            }
            ArchDivider()
        }
    }
}

@Composable
fun ArchSurfacePanel(
    modifier: Modifier = Modifier,
    borderColor: Color = ArchDivider,
    backgroundColor: Color = ArchSurface,
    cornerRadius: Dp = ArchTokens.CornerRadius,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(cornerRadius),
        color = backgroundColor,
        border = BorderStroke(ArchTokens.BorderWidth, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun ArchSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: String? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
            color = ArchTextSecondary
        )
        if (!trailing.isNullOrBlank()) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelMedium,
                color = ArchTextSecondary
            )
        }
    }
}

@Composable
fun ArchPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(ArchTokens.ButtonHeight),
        shape = RoundedCornerShape(ArchTokens.CornerRadius),
        colors = ButtonDefaults.buttonColors(
            containerColor = ArchTextPrimary,
            contentColor = ArchSurface,
            disabledContainerColor = ArchSurfaceSubtle,
            disabledContentColor = ArchTextSecondary
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun ArchSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(ArchTokens.ButtonHeight),
        shape = RoundedCornerShape(ArchTokens.CornerRadius),
        border = BorderStroke(ArchTokens.BorderWidth, ArchDivider),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = ArchSurface,
            contentColor = ArchTextPrimary,
            disabledContentColor = ArchTextSecondary
        ),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(17.dp))
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun ArchToolIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    size: Dp = ArchTokens.IconButtonSize
) {
    val bg = when {
        !enabled -> ArchSurface
        selected -> ArchSelectionTint
        else -> ArchSurface
    }
    val border = when {
        selected -> ArchSelection
        else -> ArchDivider
    }
    val tint = when {
        !enabled -> ArchTextSecondary.copy(alpha = 0.45f)
        selected -> ArchSelection
        else -> ArchTextPrimary
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(ArchTokens.CornerRadius))
            .background(bg)
            .border(ArchTokens.BorderWidth, border, RoundedCornerShape(ArchTokens.CornerRadius))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun ArchFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    useAccentSelection: Boolean = false,
    textStyle: TextStyle = MaterialTheme.typography.labelMedium,
    leadingIcon: ImageVector? = null
) {
    val bg = when {
        selected && useAccentSelection -> ArchSelectionTint
        selected -> ArchTextPrimary
        else -> ArchSurface
    }
    val border = when {
        selected && useAccentSelection -> ArchSelection
        selected -> ArchTextPrimary
        else -> ArchDivider
    }
    val textColor = when {
        selected && useAccentSelection -> ArchSelection
        selected -> ArchSurface
        else -> ArchTextPrimary
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(ArchTokens.CornerRadius))
            .background(bg)
            .border(ArchTokens.BorderWidth, border, RoundedCornerShape(ArchTokens.CornerRadius))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = textStyle,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = textColor,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ArchEmptyState(
    icon: ImageVector,
    title: String,
    description: String,
    actionText: String,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier,
    actionIcon: ImageVector? = null
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(ArchTokens.CornerRadiusLarge))
                .background(ArchSurface)
                .border(ArchTokens.BorderWidth, ArchDivider, RoundedCornerShape(ArchTokens.CornerRadiusLarge)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(34.dp),
                tint = ArchTextPrimary
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = ArchTextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = ArchTextSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))
        ArchPrimaryButton(
            text = actionText,
            onClick = onActionClick,
            icon = actionIcon
        )
    }
}
