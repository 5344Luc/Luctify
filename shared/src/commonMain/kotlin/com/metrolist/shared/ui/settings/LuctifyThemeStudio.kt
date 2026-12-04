package com.metrolist.shared.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.audio_quality_auto
import com.metrolist.shared.generated.resources.luctify_accent_amber
import com.metrolist.shared.generated.resources.luctify_accent_coral
import com.metrolist.shared.generated.resources.luctify_accent_cyan
import com.metrolist.shared.generated.resources.luctify_accent_green
import com.metrolist.shared.generated.resources.luctify_accent_lime
import com.metrolist.shared.generated.resources.luctify_accent_rose
import com.metrolist.shared.generated.resources.luctify_accent_sky
import com.metrolist.shared.generated.resources.luctify_accent_title
import com.metrolist.shared.generated.resources.luctify_accent_violet
import com.metrolist.shared.generated.resources.luctify_dark_theme_abyss
import com.metrolist.shared.generated.resources.luctify_dark_theme_dim
import com.metrolist.shared.generated.resources.luctify_dark_theme_dracula
import com.metrolist.shared.generated.resources.luctify_dark_theme_forest
import com.metrolist.shared.generated.resources.luctify_dark_theme_night
import com.metrolist.shared.generated.resources.luctify_dark_theme_sunset
import com.metrolist.shared.generated.resources.luctify_dark_theme_title
import com.metrolist.shared.generated.resources.pure_black
import com.metrolist.shared.generated.resources.theme_mode
import com.metrolist.shared.generated.resources.theme_mode_dark
import com.metrolist.shared.generated.resources.theme_mode_light
import com.metrolist.shared.settings.ThemeMode
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.theme.LuctifyAccent
import com.metrolist.shared.ui.theme.LuctifyDarkTheme
import com.metrolist.shared.ui.theme.luctifyAccent
import com.metrolist.shared.ui.theme.luctifyOnAccent
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun LuctifyThemeStudioCard(
    selectedMode: ThemeMode,
    selectedDarkTheme: LuctifyDarkTheme,
    selectedAccent: LuctifyAccent,
    onModeSelected: (ThemeMode) -> Unit,
    onDarkThemeSelected: (LuctifyDarkTheme) -> Unit,
    onAccentSelected: (LuctifyAccent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = luctifyAccent()
    val onAccent = luctifyOnAccent()
    val colorScheme = MaterialTheme.colorScheme

    val modes =
        listOf(
            ThemeMode.AUTO to stringResource(Res.string.audio_quality_auto),
            ThemeMode.LIGHT to stringResource(Res.string.theme_mode_light),
            ThemeMode.DARK to stringResource(Res.string.theme_mode_dark),
            ThemeMode.PURE_BLACK to stringResource(Res.string.pure_black),
        )
    val darkPresets =
        listOf(
            LuctifyDarkTheme.NIGHT to stringResource(Res.string.luctify_dark_theme_night),
            LuctifyDarkTheme.DIM to stringResource(Res.string.luctify_dark_theme_dim),
            LuctifyDarkTheme.FOREST to stringResource(Res.string.luctify_dark_theme_forest),
            LuctifyDarkTheme.DRACULA to stringResource(Res.string.luctify_dark_theme_dracula),
            LuctifyDarkTheme.SUNSET to stringResource(Res.string.luctify_dark_theme_sunset),
            LuctifyDarkTheme.ABYSS to stringResource(Res.string.luctify_dark_theme_abyss),
        )
    val accents =
        listOf(
            LuctifyAccent.AMBER to stringResource(Res.string.luctify_accent_amber),
            LuctifyAccent.GREEN to stringResource(Res.string.luctify_accent_green),
            LuctifyAccent.CYAN to stringResource(Res.string.luctify_accent_cyan),
            LuctifyAccent.VIOLET to stringResource(Res.string.luctify_accent_violet),
            LuctifyAccent.ROSE to stringResource(Res.string.luctify_accent_rose),
            LuctifyAccent.SKY to stringResource(Res.string.luctify_accent_sky),
            LuctifyAccent.LIME to stringResource(Res.string.luctify_accent_lime),
            LuctifyAccent.CORAL to stringResource(Res.string.luctify_accent_coral),
        )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.4f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. Mode segmented pill
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(Res.string.theme_mode),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface,
                )
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(colorScheme.surfaceContainer)
                            .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    modes.forEach { (mode, label) ->
                        val selected = mode == selectedMode
                        Box(
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) accent else Color.Transparent)
                                    .clickable(role = Role.RadioButton) { onModeSelected(mode) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) onAccent else colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // 2. DaisyUI Dark Presets (always visible, 2-column visual cards)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(Res.string.luctify_dark_theme_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface,
                )
                darkPresets.chunked(2).forEach { rowPresets ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowPresets.forEach { (preset, label) ->
                            val selected = preset == selectedDarkTheme
                            Surface(
                                onClick = {
                                    onDarkThemeSelected(preset)
                                    if (selectedMode == ThemeMode.LIGHT) {
                                        onModeSelected(ThemeMode.DARK)
                                    }
                                },
                                shape = RoundedCornerShape(16.dp),
                                color = preset.background,
                                border =
                                    BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) accent else preset.outlineVariant,
                                    ),
                                modifier = Modifier.weight(1f).height(58.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    // Mini surface preview badge
                                    Box(
                                        modifier =
                                            Modifier
                                                .size(30.dp)
                                                .clip(RoundedCornerShape(9.dp))
                                                .background(preset.surfaceContainerHigh),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Box(
                                            modifier =
                                                Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(accent),
                                        )
                                    }
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                        color = preset.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (selected) {
                                        Icon(
                                            imageVector = MetrolistIcons.Filled.Check,
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                        if (rowPresets.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            // 3. Accent Color Swatches (always visible)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(Res.string.luctify_accent_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface,
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    accents.forEach { (item, label) ->
                        val selected = item == selectedAccent
                        Surface(
                            onClick = { onAccentSelected(item) },
                            shape = CircleShape,
                            color = if (selected) item.color.copy(alpha = 0.16f) else colorScheme.surfaceContainer,
                            border =
                                BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) item.color else colorScheme.outlineVariant.copy(alpha = 0.35f),
                                ),
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 7.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    modifier =
                                        Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(item.color),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = MetrolistIcons.Filled.Check,
                                            contentDescription = null,
                                            tint = item.onColor,
                                            modifier = Modifier.size(12.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = colorScheme.onSurface,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
