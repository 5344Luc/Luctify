package com.metrolist.shared.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.home_pulse_badge
import com.metrolist.shared.generated.resources.home_pulse_mood_title
import com.metrolist.shared.generated.resources.home_pulse_play
import com.metrolist.shared.generated.resources.home_pulse_subtitle
import com.metrolist.shared.generated.resources.home_pulse_title
import com.metrolist.shared.generated.resources.recognize_music
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.theme.luctifyAccent
import com.metrolist.shared.ui.theme.luctifyOnAccent
import org.jetbrains.compose.resources.stringResource

@Composable
fun LuctifyPulseCard(
    selectedMood: String?,
    onPlayPulse: () -> Unit,
    onRecognizeMusic: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val accent = luctifyAccent()
    val onAccent = luctifyOnAccent()
    val colorScheme = MaterialTheme.colorScheme
    val title =
        if (selectedMood.isNullOrBlank()) {
            stringResource(Res.string.home_pulse_title)
        } else {
            stringResource(Res.string.home_pulse_mood_title, selectedMood)
        }
    val playLabel = stringResource(Res.string.home_pulse_play)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.32f)),
        modifier =
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .clickable(
                    role = Role.Button,
                    onClickLabel = playLabel,
                    onClick = onPlayPulse,
                ),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors =
                                listOf(
                                    accent.copy(alpha = 0.16f),
                                    accent.copy(alpha = 0.05f),
                                    Color.Transparent,
                                ),
                        ),
                    ),
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val center = Offset(size.width * 0.88f, size.height * 0.5f)
                val stroke = 1.dp.toPx()
                for (i in 0..2) {
                    val radius = (34 + i * 22).dp.toPx()
                    drawCircle(
                        color = accent.copy(alpha = 0.18f - i * 0.05f),
                        radius = radius,
                        center = center,
                        style = Stroke(width = stroke),
                    )
                }
            }

            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(accent),
                        )
                        Text(
                            text = stringResource(Res.string.home_pulse_badge).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.9.sp,
                            color = accent,
                        )
                    }

                    Spacer(Modifier.height(4.dp))

                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Spacer(Modifier.height(2.dp))

                    Text(
                        text = stringResource(Res.string.home_pulse_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (onRecognizeMusic != null) {
                    Surface(
                        onClick = onRecognizeMusic,
                        shape = CircleShape,
                        color = colorScheme.surfaceContainerHighest.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.4f)),
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Icon(
                                imageVector = MetrolistIcons.Outlined.AudioCapture,
                                contentDescription = stringResource(Res.string.recognize_music),
                                tint = colorScheme.onSurface,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                Surface(
                    onClick = onPlayPulse,
                    shape = CircleShape,
                    color = accent,
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(46.dp),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            imageVector = MetrolistIcons.Filled.PlayArrow,
                            contentDescription = playLabel,
                            tint = onAccent,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
            }
        }
    }
}
