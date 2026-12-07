@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.metrolist.android.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.action_like
import com.metrolist.shared.generated.resources.album_art
import com.metrolist.shared.generated.resources.lock_screen_lyrics_unavailable
import com.metrolist.shared.generated.resources.lock_screen_queue_empty
import com.metrolist.shared.generated.resources.lock_screen_unlock_hint
import com.metrolist.shared.generated.resources.lock_screen_up_next
import com.metrolist.shared.generated.resources.lyrics
import com.metrolist.shared.generated.resources.next
import com.metrolist.shared.generated.resources.pause
import com.metrolist.shared.generated.resources.play
import com.metrolist.shared.generated.resources.previous
import com.metrolist.shared.generated.resources.queue
import com.metrolist.shared.generated.resources.repeat
import com.metrolist.shared.generated.resources.unlike
import com.metrolist.shared.model.LyricsEntry
import com.metrolist.shared.settings.LockScreenTemplate
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.viewmodels.PlayerViewModel
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

private enum class LockScreenPanel {
    NONE,
    QUEUE,
    LYRICS,
}

@Composable
internal fun LockScreenPlayerOverlay(
    viewModel: PlayerViewModel,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsState()
    val positionMs by viewModel.currentPosition.collectAsState()
    val currentSong = uiState.currentSong ?: return
    val durationMs = uiState.duration.coerceAtLeast(1L)
    val progress = (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    val template = Settings.shared.lockScreenTemplate
    val colorScheme = MaterialTheme.colorScheme

    var activePanel by remember(template) {
        mutableStateOf(
            if (template == LockScreenTemplate.LYRICS) LockScreenPanel.LYRICS else LockScreenPanel.NONE,
        )
    }

    LaunchedEffect(currentSong.id, activePanel, template) {
        if ((activePanel == LockScreenPanel.LYRICS || template == LockScreenTemplate.LYRICS) && uiState.lyrics.isEmpty()) {
            viewModel.loadLyrics(currentSong)
        }
    }

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1_000L)
        }
    }
    val timeText =
        remember(nowMs) {
            SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMs))
        }
    val dateText =
        remember(nowMs) {
            SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(nowMs))
        }

    val songTitle = currentSong.title
    val songArtists = remember(currentSong.artists) { currentSong.artists.joinToString(", ") { it.name } }
    val artworkUrl = currentSong.thumbnail
    val isPureOled = template == LockScreenTemplate.MINIMAL_OLED
    val isPoster = template == LockScreenTemplate.POSTER

    val primaryTextColor = if (isPureOled || isPoster) Color.White else colorScheme.onSurface
    val secondaryTextColor =
        if (isPureOled || isPoster) Color.White.copy(alpha = 0.74f) else colorScheme.onSurfaceVariant

    Box(modifier = modifier.fillMaxSize()) {
        // Backdrop per template
        when (template) {
            LockScreenTemplate.MINIMAL_OLED -> {
                Box(Modifier.fillMaxSize().background(Color.Black))
            }

            LockScreenTemplate.POSTER -> {
                if (!artworkUrl.isNullOrBlank()) {
                    AsyncImage(
                        url = artworkUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(Modifier.fillMaxSize().background(colorScheme.surfaceContainerLowest))
                }
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            colors =
                                listOf(
                                    Color.Black.copy(alpha = 0.55f),
                                    Color.Black.copy(alpha = 0.20f),
                                    Color.Black.copy(alpha = 0.88f),
                                    Color.Black.copy(alpha = 0.96f),
                                ),
                        ),
                    ),
                )
            }

            else -> {
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            colors =
                                listOf(
                                    colorScheme.primaryContainer.copy(alpha = 0.42f),
                                    colorScheme.surface,
                                    colorScheme.surfaceContainerLowest,
                                ),
                        ),
                    ),
                )
            }
        }

        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top clock header (compact when lyrics/queue open)
            val compactHeader = activePanel != LockScreenPanel.NONE || template == LockScreenTemplate.LYRICS
            if (compactHeader) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colorScheme.surfaceContainerHigh,
                        modifier = Modifier.size(48.dp),
                    ) {
                        if (!artworkUrl.isNullOrBlank()) {
                            AsyncImage(
                                url = artworkUrl,
                                contentDescription = stringResource(Res.string.album_art),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = songTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = primaryTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (songArtists.isNotBlank()) {
                            Text(
                                text = songArtists,
                                style = MaterialTheme.typography.bodySmall,
                                color = secondaryTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = primaryTextColor,
                    )
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(top = if (template == LockScreenTemplate.COMPACT_CARD) 32.dp else 8.dp),
                ) {
                    Text(
                        text = timeText,
                        fontSize = if (template == LockScreenTemplate.COMPACT_CARD) 62.sp else 50.sp,
                        fontWeight = if (isPoster) FontWeight.Bold else FontWeight.Light,
                        letterSpacing = (-1.5).sp,
                        color = primaryTextColor,
                    )
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = secondaryTextColor,
                    )
                }
            }

            // Center stage: Artwork, Queue, or Synced Lyrics
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = activePanel,
                    label = "lockScreenCenterPanel",
                ) { panel ->
                    when (panel) {
                        LockScreenPanel.QUEUE -> {
                            LockScreenQueuePanel(
                                queueItems = uiState.queueItems,
                                currentIndex = uiState.currentQueueIndex,
                                isDarkBackdrop = isPureOled || isPoster,
                            )
                        }

                        LockScreenPanel.LYRICS -> {
                            LockScreenLyricsPanel(
                                lyrics = uiState.lyrics,
                                positionMs = positionMs,
                                primaryColor = primaryTextColor,
                                secondaryColor = secondaryTextColor,
                                accentColor = colorScheme.primary,
                            )
                        }

                        LockScreenPanel.NONE -> {
                            when (template) {
                                LockScreenTemplate.EDITORIAL -> {
                                    EditorialArtworkStage(
                                        artworkUrl = artworkUrl,
                                        title = songTitle,
                                        artists = songArtists,
                                        primaryColor = primaryTextColor,
                                        secondaryColor = secondaryTextColor,
                                    )
                                }

                                LockScreenTemplate.VINYL -> {
                                    VinylArtworkStage(
                                        artworkUrl = artworkUrl,
                                        title = songTitle,
                                        artists = songArtists,
                                        isPlaying = uiState.isPlaying,
                                        primaryColor = primaryTextColor,
                                        secondaryColor = secondaryTextColor,
                                    )
                                }

                                LockScreenTemplate.MINIMAL_OLED -> {
                                    OledRingArtworkStage(
                                        artworkUrl = artworkUrl,
                                        title = songTitle,
                                        artists = songArtists,
                                        progress = progress,
                                        ringColor = colorScheme.primary,
                                    )
                                }

                                LockScreenTemplate.COMPACT_CARD -> {
                                    Spacer(Modifier.fillMaxSize())
                                }

                                LockScreenTemplate.POSTER -> {
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalArrangement = Arrangement.Bottom,
                                        horizontalAlignment = Alignment.Start,
                                    ) {
                                        Text(
                                            text = songTitle,
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (songArtists.isNotBlank()) {
                                            Text(
                                                text = songArtists,
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = Color.White.copy(alpha = 0.85f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
                                            )
                                        }
                                    }
                                }

                                LockScreenTemplate.LYRICS -> {
                                    LockScreenLyricsPanel(
                                        lyrics = uiState.lyrics,
                                        positionMs = positionMs,
                                        primaryColor = primaryTextColor,
                                        secondaryColor = secondaryTextColor,
                                        accentColor = colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Controls Card (Compact Card wraps everything; other templates render cleanly)
            val controlsBlock: @Composable () -> Unit = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (template == LockScreenTemplate.COMPACT_CARD && activePanel == LockScreenPanel.NONE) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = colorScheme.surfaceContainerHighest,
                                modifier = Modifier.size(54.dp),
                            ) {
                                if (!artworkUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        url = artworkUrl,
                                        contentDescription = stringResource(Res.string.album_art),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = songTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (songArtists.isNotBlank()) {
                                    Text(
                                        text = songArtists,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }

                    // Material You Animated Squiggly Progress Slider
                    LockScreenSquigglySlider(
                        progress = progress,
                        isPlaying = uiState.isPlaying,
                        activeColor = if (isPoster) Color.White else colorScheme.primary,
                        inactiveColor =
                            if (isPoster || isPureOled) {
                                Color.White.copy(alpha = 0.24f)
                            } else {
                                colorScheme.surfaceVariant
                            },
                        onSeek = { targetProgress ->
                            viewModel.seekTo(targetProgress, durationMs, currentSong.id)
                        },
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = formatLockScreenTime(positionMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = secondaryTextColor,
                        )
                        Text(
                            text = formatLockScreenTime(durationMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = secondaryTextColor,
                        )
                    }

                    // 5-button Transport Controls
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = viewModel::toggleLike) {
                            Icon(
                                imageVector =
                                    if (uiState.isLiked) MetrolistIcons.Filled.Favorite else MetrolistIcons.Outlined.FavoriteBorder,
                                contentDescription = stringResource(if (uiState.isLiked) Res.string.unlike else Res.string.action_like),
                                tint = if (uiState.isLiked) colorScheme.primary else primaryTextColor,
                            )
                        }
                        IconButton(onClick = viewModel::previous) {
                            Icon(
                                imageVector = MetrolistIcons.Rounded.SkipPrevious,
                                contentDescription = stringResource(Res.string.previous),
                                tint = primaryTextColor,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                        FilledIconButton(
                            onClick = viewModel::togglePlayPause,
                            shape = if (uiState.isPlaying) RoundedCornerShape(20.dp) else CircleShape,
                            colors =
                                IconButtonDefaults.filledIconButtonColors(
                                    containerColor = colorScheme.primary,
                                    contentColor = colorScheme.onPrimary,
                                ),
                            modifier = Modifier.size(62.dp),
                        ) {
                            Icon(
                                imageVector =
                                    if (uiState.isPlaying) MetrolistIcons.Filled.Pause else MetrolistIcons.Filled.PlayArrow,
                                contentDescription = stringResource(if (uiState.isPlaying) Res.string.pause else Res.string.play),
                                modifier = Modifier.size(30.dp),
                            )
                        }
                        IconButton(onClick = viewModel::next) {
                            Icon(
                                imageVector = MetrolistIcons.Rounded.SkipNext,
                                contentDescription = stringResource(Res.string.next),
                                tint = primaryTextColor,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                        IconButton(onClick = viewModel::toggleRepeat) {
                            Icon(
                                imageVector = MetrolistIcons.Outlined.Repeat,
                                contentDescription = stringResource(Res.string.repeat),
                                tint = primaryTextColor,
                            )
                        }
                    }

                    // Queue & Lyrics Quick Toggle Pills
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        LockScreenPanelChip(
                            label = stringResource(Res.string.queue),
                            icon = MetrolistIcons.AutoMirrored.Outlined.QueueMusic,
                            selected = activePanel == LockScreenPanel.QUEUE,
                            onClick = {
                                activePanel =
                                    if (activePanel == LockScreenPanel.QUEUE) LockScreenPanel.NONE else LockScreenPanel.QUEUE
                            },
                            modifier = Modifier.weight(1f),
                        )
                        LockScreenPanelChip(
                            label = stringResource(Res.string.lyrics),
                            icon = MetrolistIcons.Outlined.Lyrics,
                            selected = activePanel == LockScreenPanel.LYRICS,
                            onClick = {
                                activePanel =
                                    if (activePanel == LockScreenPanel.LYRICS) LockScreenPanel.NONE else LockScreenPanel.LYRICS
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            if (template == LockScreenTemplate.COMPACT_CARD) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.35f)),
                    tonalElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(Modifier.padding(16.dp)) {
                        controlsBlock()
                    }
                }
            } else {
                controlsBlock()
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(Res.string.lock_screen_unlock_hint),
                style = MaterialTheme.typography.labelSmall,
                color = secondaryTextColor.copy(alpha = 0.72f),
                modifier = Modifier.clickable(onClick = onDismiss).padding(vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun EditorialArtworkStage(
    artworkUrl: String?,
    title: String,
    artists: String,
    primaryColor: Color,
    secondaryColor: Color,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shadowElevation = 12.dp,
            modifier = Modifier.size(230.dp),
        ) {
            if (!artworkUrl.isNullOrBlank()) {
                AsyncImage(
                    url = artworkUrl,
                    contentDescription = stringResource(Res.string.album_art),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = primaryColor,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (artists.isNotBlank()) {
            Text(
                text = artists,
                style = MaterialTheme.typography.bodyMedium,
                color = secondaryColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun VinylArtworkStage(
    artworkUrl: String?,
    title: String,
    artists: String,
    isPlaying: Boolean,
    primaryColor: Color,
    secondaryColor: Color,
) {
    val infinite = rememberInfiniteTransition(label = "vinylSpin")
    val angle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(10_000, easing = LinearEasing), RepeatMode.Restart),
        label = "vinylAngle",
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .size(224.dp)
                    .graphicsLayer { rotationZ = if (isPlaying) angle else 0f }
                    .clip(CircleShape)
                    .background(Color(0xFF141418))
                    .border(2.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), CircleShape),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(106.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            ) {
                if (!artworkUrl.isNullOrBlank()) {
                    AsyncImage(
                        url = artworkUrl,
                        contentDescription = stringResource(Res.string.album_art),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            Box(
                modifier =
                    Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF0E0E12))
                        .border(2.dp, Color.White.copy(alpha = 0.4f), CircleShape),
            )
        }
        Spacer(Modifier.height(18.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = primaryColor,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (artists.isNotBlank()) {
            Text(
                text = artists,
                style = MaterialTheme.typography.bodyMedium,
                color = secondaryColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

@Composable
private fun OledRingArtworkStage(
    artworkUrl: String?,
    title: String,
    artists: String,
    progress: Float,
    ringColor: Color,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(164.dp),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                drawArc(
                    color = Color.White.copy(alpha = 0.16f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = stroke,
                )
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * progress.coerceIn(0f, 1f),
                    useCenter = false,
                    style = stroke,
                )
            }
            Box(
                modifier =
                    Modifier
                        .size(142.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF161618)),
            ) {
                if (!artworkUrl.isNullOrBlank()) {
                    AsyncImage(
                        url = artworkUrl,
                        contentDescription = stringResource(Res.string.album_art),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (artists.isNotBlank()) {
            Text(
                text = artists,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.65f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 3.dp),
            )
        }
    }
}

@Composable
private fun LockScreenQueuePanel(
    queueItems: List<PlayerViewModel.QueueItemUiModel>,
    currentIndex: Int,
    isDarkBackdrop: Boolean,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(24.dp),
        color =
            if (isDarkBackdrop) {
                Color.Black.copy(alpha = 0.58f)
            } else {
                colorScheme.surfaceContainerLow.copy(alpha = 0.92f)
            },
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxSize().padding(vertical = 4.dp),
    ) {
        if (queueItems.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(Res.string.lock_screen_queue_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isDarkBackdrop) Color.White.copy(alpha = 0.7f) else colorScheme.onSurfaceVariant,
                )
            }
        } else {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                Text(
                    text = stringResource(Res.string.lock_screen_up_next),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.primary,
                    modifier = Modifier.padding(bottom = 10.dp),
                )
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    itemsIndexed(queueItems, key = { idx, item -> "${idx}_${item.id}" }) { index, item ->
                        val isCurrent = index == currentIndex
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (isCurrent) {
                                            colorScheme.primaryContainer.copy(alpha = 0.55f)
                                        } else {
                                            Color.Transparent
                                        },
                                    ).padding(horizontal = 8.dp, vertical = 6.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colorScheme.surfaceContainerHigh,
                                modifier = Modifier.size(40.dp),
                            ) {
                                if (!item.thumbnail.isNullOrBlank()) {
                                    AsyncImage(
                                        url = item.thumbnail,
                                        contentDescription = item.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                    color =
                                        when {
                                            isCurrent -> colorScheme.primary
                                            isDarkBackdrop -> Color.White
                                            else -> colorScheme.onSurface
                                        },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (item.artists.isNotBlank()) {
                                    Text(
                                        text = item.artists,
                                        style = MaterialTheme.typography.bodySmall,
                                        color =
                                            if (isDarkBackdrop) {
                                                Color.White.copy(alpha = 0.65f)
                                            } else {
                                                colorScheme.onSurfaceVariant
                                            },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LockScreenLyricsPanel(
    lyrics: List<LyricsEntry>,
    positionMs: Long,
    primaryColor: Color,
    secondaryColor: Color,
    accentColor: Color,
) {
    if (lyrics.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(Res.string.lock_screen_lyrics_unavailable),
                style = MaterialTheme.typography.bodyMedium,
                color = secondaryColor,
                textAlign = TextAlign.Center,
            )
        }
        return
    }
    val activeIndex =
        remember(lyrics, positionMs) {
            lyrics.indexOfLast { it.time <= positionMs }.coerceAtLeast(0)
        }
    val listState = rememberLazyListState()
    LaunchedEffect(activeIndex) {
        listState.animateScrollToItem((activeIndex - 1).coerceAtLeast(0))
    }
    LazyColumn(
        state = listState,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize().padding(vertical = 8.dp),
    ) {
        itemsIndexed(lyrics, key = { idx, line -> "${idx}_${line.time}" }) { idx, line ->
            val isCurrent = idx == activeIndex
            Text(
                text = line.text,
                fontSize = if (isCurrent) 21.sp else 16.sp,
                lineHeight = if (isCurrent) 28.sp else 22.sp,
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                color = if (isCurrent) primaryColor else secondaryColor.copy(alpha = 0.45f),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .then(
                            if (isCurrent) {
                                Modifier.padding(vertical = 2.dp)
                            } else {
                                Modifier
                            },
                        ),
            )
        }
    }
}

@Composable
private fun LockScreenPanelChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color =
            if (selected) {
                colorScheme.primaryContainer
            } else {
                colorScheme.surfaceContainerHigh.copy(alpha = 0.78f)
            },
        border =
            BorderStroke(
                1.dp,
                if (selected) colorScheme.primary else colorScheme.outlineVariant.copy(alpha = 0.3f),
            ),
        modifier = modifier.heightIn(min = 40.dp).clip(CircleShape).clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = if (selected) colorScheme.onPrimaryContainer else colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun LockScreenSquigglySlider(
    progress: Float,
    isPlaying: Boolean,
    activeColor: Color,
    inactiveColor: Color,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val infinite = rememberInfiniteTransition(label = "squigglyPhase")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1_400, easing = LinearEasing), RepeatMode.Restart),
        label = "wavePhase",
    )
    val clamped = progress.coerceIn(0f, 1f)
    Canvas(
        modifier =
            modifier
                .fillMaxWidth()
                .height(26.dp)
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        if (size.width > 0) onSeek((offset.x / size.width.toFloat()).coerceIn(0f, 1f))
                    }
                }.pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        if (size.width > 0) onSeek((change.position.x / size.width.toFloat()).coerceIn(0f, 1f))
                    }
                },
    ) {
        val centerY = size.height / 2f
        val thumbX = size.width * clamped
        val strokeWidth = 3.5.dp.toPx()

        // Remaining track
        drawLine(
            color = inactiveColor,
            start = Offset(thumbX, centerY),
            end = Offset(size.width, centerY),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )

        // Squiggly active track
        val path = Path()
        val amplitude = if (isPlaying) 4.dp.toPx() else 0f
        val wavelength = 24.dp.toPx()
        val stepPx = 3f
        var x = 0f
        path.moveTo(0f, centerY)
        while (x <= thumbX) {
            val y =
                if (amplitude > 0f) {
                    centerY + sin((x / wavelength) * 2f * PI.toFloat() - phase) * amplitude
                } else {
                    centerY
                }
            path.lineTo(x, y)
            x += stepPx
        }
        drawPath(
            path = path,
            color = activeColor,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )

        // Material You thumb pill
        drawCircle(
            color = activeColor,
            radius = 7.dp.toPx(),
            center = Offset(thumbX, centerY),
        )
    }
}

private fun formatLockScreenTime(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "$minutes:${seconds.toString().padStart(2, '0')}"
}
