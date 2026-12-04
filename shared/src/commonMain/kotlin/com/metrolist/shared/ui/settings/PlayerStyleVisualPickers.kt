package com.metrolist.shared.ui.settings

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.settings.PlayerBackgroundStyle
import com.metrolist.shared.settings.PlayerType
import com.metrolist.shared.settings.SliderStyle
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.theme.luctifyAccent
import com.metrolist.shared.ui.theme.luctifyOnAccent
import kotlin.math.PI
import kotlin.math.sin

@Composable
internal fun PlayerTypeVisualPicker(
    choices: List<SettingsChoice>,
    selected: PlayerType,
    onSelect: (PlayerType) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth().padding(vertical = 8.dp),
        contentPadding = PaddingValues(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(choices, key = { it.id }) { choice ->
            val type = runCatching { PlayerType.valueOf(choice.id) }.getOrNull() ?: return@items
            val isSelected = type == selected
            VisualOptionCard(
                label = choice.label,
                selected = isSelected,
                onClick = { onSelect(type) },
                modifier = Modifier.width(108.dp),
            ) {
                PlayerTypeMiniPreview(type = type)
            }
        }
    }
}

@Composable
internal fun PlayerBackgroundVisualPicker(
    choices: List<SettingsChoice>,
    selected: PlayerBackgroundStyle,
    onSelect: (PlayerBackgroundStyle) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth().padding(vertical = 8.dp),
        contentPadding = PaddingValues(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(choices, key = { it.id }) { choice ->
            val style = runCatching { PlayerBackgroundStyle.valueOf(choice.id) }.getOrNull() ?: return@items
            val isSelected = style == selected
            VisualOptionCard(
                label = choice.label,
                selected = isSelected,
                onClick = { onSelect(style) },
                modifier = Modifier.width(108.dp),
            ) {
                PlayerBackgroundMiniPreview(style = style)
            }
        }
    }
}

@Composable
internal fun SliderStyleVisualPicker(
    choices: List<SettingsChoice>,
    selected: SliderStyle,
    onSelect: (SliderStyle) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth().padding(vertical = 8.dp),
        contentPadding = PaddingValues(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(choices, key = { it.id }) { choice ->
            val style = runCatching { SliderStyle.valueOf(choice.id) }.getOrNull() ?: return@items
            val isSelected = style == selected
            VisualOptionCard(
                label = choice.label,
                selected = isSelected,
                onClick = { onSelect(style) },
                modifier = Modifier.width(116.dp),
            ) {
                SliderStyleMiniPreview(style = style)
            }
        }
    }
}

@Composable
private fun VisualOptionCard(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    preview: @Composable () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (selected) colorScheme.primaryContainer.copy(alpha = 0.45f) else colorScheme.surfaceContainer,
        border =
            BorderStroke(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) colorScheme.primary else colorScheme.outlineVariant.copy(alpha = 0.4f),
            ),
        modifier = modifier.clip(RoundedCornerShape(18.dp)).clickable(role = Role.Button, onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                preview()
                if (selected) {
                    Box(
                        modifier =
                            Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(colorScheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = MetrolistIcons.Filled.Check,
                            contentDescription = null,
                            tint = colorScheme.onPrimary,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                }
            }
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) colorScheme.primary else colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun PlayerTypeMiniPreview(type: PlayerType) {
    val colorScheme = MaterialTheme.colorScheme
    val accent = luctifyAccent()
    val onAccent = luctifyOnAccent()
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(114.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colorScheme.surfaceContainerHigh)
                .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Mini artwork
        Box(
            modifier =
                Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(if (type == PlayerType.LUCTIFY) 12.dp else 8.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(colorScheme.primary.copy(alpha = 0.7f), colorScheme.tertiary.copy(alpha = 0.7f)),
                        ),
                    ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = MetrolistIcons.Outlined.MusicNote,
                contentDescription = null,
                tint = colorScheme.onPrimary,
                modifier = Modifier.size(20.dp),
            )
        }

        // Mini progress bar
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(colorScheme.onSurface.copy(alpha = 0.16f)),
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth(0.55f)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(accent),
            )
        }

        // Mini transport controls depicting each style
        when (type) {
            PlayerType.LUCTIFY -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MiniDot(colorScheme.onSurfaceVariant, 6.dp)
                    MiniDot(colorScheme.onSurface, 10.dp)
                    Box(
                        Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(accent),
                        contentAlignment = Alignment.Center,
                    ) {
                        MiniDot(onAccent, 7.dp)
                    }
                    MiniDot(colorScheme.onSurface, 10.dp)
                    MiniDot(colorScheme.onSurfaceVariant, 6.dp)
                }
            }

            PlayerType.MODERN -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.width(18.dp).height(18.dp).clip(CircleShape).background(colorScheme.secondaryContainer))
                    Box(Modifier.width(30.dp).height(18.dp).clip(CircleShape).background(accent))
                    Box(Modifier.width(18.dp).height(18.dp).clip(CircleShape).background(colorScheme.secondaryContainer))
                }
            }

            PlayerType.VINTAGE -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MiniDot(colorScheme.onSurface, 12.dp)
                    Box(Modifier.size(20.dp).clip(CircleShape).background(colorScheme.onSurface))
                    MiniDot(colorScheme.onSurface, 12.dp)
                }
            }

            PlayerType.CLASSIC -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MiniDot(colorScheme.onSurfaceVariant, 6.dp)
                    MiniDot(colorScheme.onSurface, 9.dp)
                    Box(Modifier.size(18.dp).clip(CircleShape).background(colorScheme.onSurface))
                    MiniDot(colorScheme.onSurface, 9.dp)
                    MiniDot(colorScheme.primary, 7.dp)
                }
            }

            PlayerType.MINIMAL -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MiniDot(colorScheme.onSurface, 8.dp)
                    Box(
                        Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(colorScheme.onSurface.copy(alpha = 0.16f))
                            .border(1.dp, colorScheme.onSurface.copy(alpha = 0.3f), CircleShape),
                    )
                    MiniDot(colorScheme.onSurface, 8.dp)
                }
            }
        }
    }
}

@Composable
private fun PlayerBackgroundMiniPreview(style: PlayerBackgroundStyle) {
    val colorScheme = MaterialTheme.colorScheme
    val accent = luctifyAccent()
    val bgModifier =
        when (style) {
            PlayerBackgroundStyle.SOLID -> {
                Modifier.background(colorScheme.surfaceContainerHigh)
            }

            PlayerBackgroundStyle.GRADIENT -> {
                Modifier.background(
                    Brush.verticalGradient(
                        listOf(colorScheme.primaryContainer, colorScheme.surfaceContainerLow),
                    ),
                )
            }

            PlayerBackgroundStyle.ANIMATED_GRADIENT -> {
                Modifier.background(
                    Brush.linearGradient(
                        listOf(colorScheme.primary.copy(alpha = 0.75f), colorScheme.tertiaryContainer, colorScheme.secondaryContainer),
                    ),
                )
            }

            PlayerBackgroundStyle.LIQUID -> {
                Modifier.background(
                    Brush.radialGradient(
                        listOf(accent.copy(alpha = 0.8f), colorScheme.tertiary.copy(alpha = 0.6f), colorScheme.surfaceContainerHigh),
                    ),
                )
            }

            PlayerBackgroundStyle.BLURRED_ARTWORK -> {
                Modifier.background(
                    Brush.linearGradient(
                        listOf(
                            colorScheme.secondary.copy(alpha = 0.45f),
                            colorScheme.primary.copy(alpha = 0.35f),
                            colorScheme.surfaceContainerHigh,
                        ),
                    ),
                )
            }
        }

    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(68.dp)
                .clip(RoundedCornerShape(12.dp))
                .then(bgModifier),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(colorScheme.surface.copy(alpha = 0.85f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = MetrolistIcons.Outlined.MusicNote,
                contentDescription = null,
                tint = colorScheme.onSurface,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

@Composable
private fun SliderStyleMiniPreview(style: SliderStyle) {
    val colorScheme = MaterialTheme.colorScheme
    val accent = luctifyAccent()
    val trackColor = colorScheme.onSurface.copy(alpha = 0.2f)
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colorScheme.surfaceContainerHigh)
                .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(20.dp)) {
            val midY = size.height / 2f
            val splitX = size.width * 0.58f
            val isWavy =
                style == SliderStyle.SQUIGGLY ||
                    style == SliderStyle.WAVY ||
                    style == SliderStyle.LINEAR_WAVY
            val isSlim = style == SliderStyle.SLIM || style == SliderStyle.LINEAR

            // Inactive track
            drawLine(
                color = trackColor,
                start = Offset(splitX, midY),
                end = Offset(size.width, midY),
                strokeWidth = if (isSlim) 2.dp.toPx() else 3.5.dp.toPx(),
                cap = StrokeCap.Round,
            )

            // Active track
            if (isWavy) {
                val path = Path().apply {
                    moveTo(0f, midY)
                    val steps = 24
                    val amp = 3.dp.toPx()
                    for (i in 1..steps) {
                        val x = (splitX * i) / steps
                        val y = midY + sin((i.toFloat() / steps) * 4f * PI).toFloat() * amp
                        lineTo(x, y)
                    }
                }
                drawPath(
                    path = path,
                    color = accent,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                )
            } else {
                drawLine(
                    color = accent,
                    start = Offset(0f, midY),
                    end = Offset(splitX, midY),
                    strokeWidth = if (isSlim) 2.dp.toPx() else 3.5.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            // Thumb
            drawCircle(
                color = accent,
                radius = if (isSlim) 4.dp.toPx() else 5.5.dp.toPx(),
                center = Offset(splitX, midY),
            )
        }
    }
}

@Composable
private fun MiniDot(
    color: Color,
    size: Dp,
) {
    Box(Modifier.size(size).clip(CircleShape).background(color))
}
