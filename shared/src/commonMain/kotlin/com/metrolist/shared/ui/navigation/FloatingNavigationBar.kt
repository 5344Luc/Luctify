@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.metrolist.shared.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.ui.components.focusOutline
import com.metrolist.shared.ui.icons.MetrolistIcons

val LocalFloatingNavBar = compositionLocalOf { false }

private val BottomBarContentHeight = 70.dp
private val BottomBarCornerRadius = 26.dp
private val BottomBarItemWidth = 64.dp
private val BottomBarPillWidth = 56.dp
private val BottomBarPillHeight = 30.dp

@Composable
internal fun <T> FloatingNavigation(
    items: List<AdaptiveNavigationItem<T>>,
    selectedKey: T?,
    onSelect: (T) -> Unit,
    navigationVisible: Boolean,
    @Suppress("UNUSED_PARAMETER")
    separateKey: T?,
    itemModifier: @Composable (T) -> Modifier,
    onBarHeightChanged: (Dp) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    AnimatedVisibility(
        visible = navigationVisible,
        modifier = modifier.fillMaxWidth(),
        enter =
            expandVertically(
                animationSpec = spring(dampingRatio = 0.9f, stiffness = 700f),
                expandFrom = Alignment.Bottom,
            ),
        exit =
            shrinkVertically(
                animationSpec = spring(dampingRatio = 0.9f, stiffness = 700f),
                shrinkTowards = Alignment.Bottom,
            ),
    ) {
        FloatingNavigationBar(
            items = items,
            selectedKey = selectedKey,
            onSelect = onSelect,
            itemModifier = itemModifier,
            modifier =
                Modifier.onSizeChanged { size ->
                    onBarHeightChanged(with(density) { size.height.toDp() })
                },
        )
    }
}

@Composable
internal fun <T> FloatingNavigationBar(
    items: List<AdaptiveNavigationItem<T>>,
    selectedKey: T?,
    onSelect: (T) -> Unit,
    itemModifier: @Composable (T) -> Modifier = { Modifier },
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val barShape = RoundedCornerShape(topStart = BottomBarCornerRadius, topEnd = BottomBarCornerRadius)
    val borderColor = colorScheme.onSurface.copy(alpha = 0.14f)

    Surface(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(barShape)
                .drawWithContent {
                    drawContent()
                    val radiusPx = BottomBarCornerRadius.toPx().coerceAtMost(size.height).coerceAtMost(size.width / 2f)
                    val strokeWidth = 0.5.dp.toPx()
                    val halfStroke = strokeWidth / 2f
                    val path =
                        Path().apply {
                            moveTo(halfStroke, radiusPx)
                            arcTo(
                                rect =
                                    Rect(
                                        left = halfStroke,
                                        top = halfStroke,
                                        right = radiusPx * 2f - halfStroke,
                                        bottom = radiusPx * 2f - halfStroke,
                                    ),
                                startAngleDegrees = 180f,
                                sweepAngleDegrees = 90f,
                                forceMoveTo = false,
                            )
                            lineTo(size.width - radiusPx, halfStroke)
                            arcTo(
                                rect =
                                    Rect(
                                        left = size.width - radiusPx * 2f + halfStroke,
                                        top = halfStroke,
                                        right = size.width - halfStroke,
                                        bottom = radiusPx * 2f - halfStroke,
                                    ),
                                startAngleDegrees = 270f,
                                sweepAngleDegrees = 90f,
                                forceMoveTo = false,
                            )
                        }
                    drawPath(path = path, color = borderColor, style = Stroke(width = strokeWidth))
                },
        shape = barShape,
        color = colorScheme.surfaceContainer.copy(alpha = 0.72f),
        contentColor = colorScheme.onSurface,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                    .height(BottomBarContentHeight)
                    .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEach { item ->
                BottomNavItem(
                    item = item,
                    selected = item.key == selectedKey,
                    onClick = { onSelect(item.key) },
                    modifier = itemModifier(item.key),
                )
            }
        }
    }
}

@Composable
private fun <T> BottomNavItem(
    item: AdaptiveNavigationItem<T>,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val pillProgress by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "navPillProgress",
    )
    val pillScale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.78f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 650f),
        label = "navPillScale",
    )
    val iconColor by animateColorAsState(
        targetValue = if (selected) colorScheme.onSecondaryContainer else colorScheme.onSurface.copy(alpha = 0.80f),
        label = "navIconColor",
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) colorScheme.onSurface else colorScheme.onSurface.copy(alpha = 0.82f),
        label = "navLabelColor",
    )

    Column(
        modifier =
            modifier
                .width(BottomBarItemWidth)
                .clip(RoundedCornerShape(16.dp))
                .focusOutline(RoundedCornerShape(16.dp))
                .selectable(
                    selected = selected,
                    onClick = onClick,
                    role = Role.Tab,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = false, radius = 36.dp),
                ).padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
    ) {
        Box(
            modifier = Modifier.size(width = BottomBarPillWidth, height = BottomBarPillHeight),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier =
                    Modifier
                        .size(width = BottomBarPillWidth, height = BottomBarPillHeight)
                        .graphicsLayer {
                            alpha = pillProgress
                            scaleX = pillScale
                            scaleY = pillScale
                        }.clip(CircleShape)
                        .background(colorScheme.secondaryContainer),
            )
            Icon(
                imageVector = if (selected) item.selectedIcon else item.icon,
                contentDescription = item.label,
                tint = iconColor,
                modifier = Modifier.size(22.dp),
            )
        }
        Text(
            text = item.label,
            color = labelColor,
            fontSize = 12.sp,
            lineHeight = 14.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun previewNavItems(): List<AdaptiveNavigationItem<String>> =
    listOf(
        AdaptiveNavigationItem("home", "Home", MetrolistIcons.Outlined.Home, MetrolistIcons.Filled.Home),
        AdaptiveNavigationItem("history", "History", MetrolistIcons.Outlined.History, MetrolistIcons.Filled.History),
        AdaptiveNavigationItem("library", "Library", MetrolistIcons.Outlined.LibraryMusic, MetrolistIcons.Filled.LibraryMusic),
        AdaptiveNavigationItem("local", "Local", MetrolistIcons.Outlined.Storage, MetrolistIcons.Outlined.Storage),
        AdaptiveNavigationItem("search", "Search", MetrolistIcons.Outlined.Search, MetrolistIcons.Filled.Search),
    )

@Preview(name = "BottomNavBar Light", showBackground = true)
@Composable
private fun FloatingNavigationBarLightPreview() {
    MaterialTheme(colorScheme = lightColorScheme()) {
        FloatingNavigationBar(
            items = previewNavItems(),
            selectedKey = "home",
            onSelect = {},
        )
    }
}

@Preview(name = "BottomNavBar Dark", showBackground = true)
@Composable
private fun FloatingNavigationBarDarkPreview() {
    MaterialTheme(colorScheme = darkColorScheme()) {
        FloatingNavigationBar(
            items = previewNavItems(),
            selectedKey = "library",
            onSelect = {},
        )
    }
}
