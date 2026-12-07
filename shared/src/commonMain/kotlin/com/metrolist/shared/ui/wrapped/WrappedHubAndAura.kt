@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.metrolist.shared.ui.wrapped

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.db.HistoryStatisticsSnapshot
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.back
import com.metrolist.shared.generated.resources.wrapped
import com.metrolist.shared.generated.resources.wrapped_aura_devotee_desc
import com.metrolist.shared.generated.resources.wrapped_aura_devotee_title
import com.metrolist.shared.generated.resources.wrapped_aura_explorer_desc
import com.metrolist.shared.generated.resources.wrapped_aura_explorer_title
import com.metrolist.shared.generated.resources.wrapped_aura_kicker
import com.metrolist.shared.generated.resources.wrapped_aura_listener_desc
import com.metrolist.shared.generated.resources.wrapped_aura_listener_title
import com.metrolist.shared.generated.resources.wrapped_aura_purist_desc
import com.metrolist.shared.generated.resources.wrapped_aura_purist_title
import com.metrolist.shared.generated.resources.wrapped_aura_replay_desc
import com.metrolist.shared.generated.resources.wrapped_aura_replay_title
import com.metrolist.shared.generated.resources.wrapped_aura_tag_albums
import com.metrolist.shared.generated.resources.wrapped_aura_tag_curious
import com.metrolist.shared.generated.resources.wrapped_aura_tag_loyal
import com.metrolist.shared.generated.resources.wrapped_aura_tag_nonstop
import com.metrolist.shared.generated.resources.wrapped_aura_tag_replays
import com.metrolist.shared.generated.resources.wrapped_aura_tag_vibe
import com.metrolist.shared.generated.resources.wrapped_bento_top_artists
import com.metrolist.shared.generated.resources.wrapped_bento_top_songs
import com.metrolist.shared.generated.resources.wrapped_hub_artist_mix_subtitle
import com.metrolist.shared.generated.resources.wrapped_hub_artist_mix_title
import com.metrolist.shared.generated.resources.wrapped_hub_hero_subtitle
import com.metrolist.shared.generated.resources.wrapped_hub_hero_title
import com.metrolist.shared.generated.resources.wrapped_hub_lets_go
import com.metrolist.shared.generated.resources.wrapped_hub_made_for_you
import com.metrolist.shared.generated.resources.wrapped_hub_minutes_card_subtitle
import com.metrolist.shared.generated.resources.wrapped_hub_minutes_card_title
import com.metrolist.shared.generated.resources.wrapped_hub_share_summary
import com.metrolist.shared.generated.resources.wrapped_hub_sound_aura
import com.metrolist.shared.generated.resources.wrapped_hub_top_albums
import com.metrolist.shared.generated.resources.wrapped_hub_top_artists
import com.metrolist.shared.generated.resources.wrapped_hub_top_songs
import com.metrolist.shared.generated.resources.wrapped_hub_top_songs_subtitle
import com.metrolist.shared.generated.resources.wrapped_hub_your_wrapped
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.screens.StatisticsItem
import com.metrolist.shared.ui.screens.StatisticsUiState
import com.metrolist.shared.ui.statistics.rememberStatisticsFormatter
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

internal enum class WrappedPersonalityKind {
    REPLAY_LEGEND,
    DEVOTEE,
    EXPLORER,
    ALBUM_PURIST,
    ALL_DAY_LISTENER,
}

internal data class WrappedPersonality(
    val kind: WrappedPersonalityKind,
    val titleRes: StringResource,
    val descRes: StringResource,
    val tagResList: List<StringResource>,
    val primaryColor: Color,
    val secondaryColor: Color,
    val accentColor: Color,
)

internal fun computeWrappedPersonality(
    state: StatisticsUiState,
    snapshot: HistoryStatisticsSnapshot,
): WrappedPersonality {
    val totalPlays = state.totalPlays.coerceAtLeast(1)
    val topSongShare = (snapshot.songs.firstOrNull()?.playCount ?: 0).toFloat() / totalPlays
    val topArtistShare = (snapshot.artists.firstOrNull()?.playCount ?: 0).toFloat() / totalPlays
    return when {
        topSongShare >= 0.14f -> {
            WrappedPersonality(
                kind = WrappedPersonalityKind.REPLAY_LEGEND,
                titleRes = Res.string.wrapped_aura_replay_title,
                descRes = Res.string.wrapped_aura_replay_desc,
                tagResList = listOf(Res.string.wrapped_aura_tag_replays, Res.string.wrapped_aura_tag_loyal, Res.string.wrapped_aura_tag_vibe),
                primaryColor = Color(0xFFFF2E93),
                secondaryColor = Color(0xFF5E17EB),
                accentColor = Color(0xFFFFEA00),
            )
        }

        topArtistShare >= 0.22f -> {
            WrappedPersonality(
                kind = WrappedPersonalityKind.DEVOTEE,
                titleRes = Res.string.wrapped_aura_devotee_title,
                descRes = Res.string.wrapped_aura_devotee_desc,
                tagResList = listOf(Res.string.wrapped_aura_tag_loyal, Res.string.wrapped_aura_tag_replays, Res.string.wrapped_aura_tag_vibe),
                primaryColor = Color(0xFF9B5DE5),
                secondaryColor = Color(0xFFF15BB5),
                accentColor = Color(0xFFFEE440),
            )
        }

        state.artistCount >= 20 -> {
            WrappedPersonality(
                kind = WrappedPersonalityKind.EXPLORER,
                titleRes = Res.string.wrapped_aura_explorer_title,
                descRes = Res.string.wrapped_aura_explorer_desc,
                tagResList = listOf(Res.string.wrapped_aura_tag_curious, Res.string.wrapped_aura_tag_nonstop, Res.string.wrapped_aura_tag_vibe),
                primaryColor = Color(0xFF00BBF9),
                secondaryColor = Color(0xFF06D6A0),
                accentColor = Color(0xFFB5FFFC),
            )
        }

        state.albumCount >= 8 && state.albumCount >= state.artistCount / 2 -> {
            WrappedPersonality(
                kind = WrappedPersonalityKind.ALBUM_PURIST,
                titleRes = Res.string.wrapped_aura_purist_title,
                descRes = Res.string.wrapped_aura_purist_desc,
                tagResList = listOf(Res.string.wrapped_aura_tag_albums, Res.string.wrapped_aura_tag_loyal, Res.string.wrapped_aura_tag_vibe),
                primaryColor = Color(0xFFFF9F1C),
                secondaryColor = Color(0xFFE71D36),
                accentColor = Color(0xFFFFE66D),
            )
        }

        else -> {
            WrappedPersonality(
                kind = WrappedPersonalityKind.ALL_DAY_LISTENER,
                titleRes = Res.string.wrapped_aura_listener_title,
                descRes = Res.string.wrapped_aura_listener_desc,
                tagResList = listOf(Res.string.wrapped_aura_tag_nonstop, Res.string.wrapped_aura_tag_curious, Res.string.wrapped_aura_tag_vibe),
                primaryColor = Color(0xFF4361EE),
                secondaryColor = Color(0xFF7209B7),
                accentColor = Color(0xFF4CC9F0),
            )
        }
    }
}

@Composable
internal fun WrappedHubScreen(
    year: Int,
    state: StatisticsUiState,
    snapshot: HistoryStatisticsSnapshot,
    motionEnabled: Boolean,
    topContentPadding: Dp = 0.dp,
    bottomContentPadding: Dp,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onOpenStory: (WrappedChapter) -> Unit,
    onPlayTopSongs: () -> Unit,
    onPlayTopArtistMix: () -> Unit,
    onShare: () -> Unit,
) {
    val formatter = rememberStatisticsFormatter()
    val colorScheme = MaterialTheme.colorScheme
    val yearText = year.toString()
    val personality = remember(state, snapshot) { computeWrappedPersonality(state, snapshot) }
    val topSong = state.tracks.firstOrNull()
    val topArtist = state.artists.firstOrNull()
    val topAlbum = state.albums.firstOrNull()
    val totalMinutes = (state.totalTimeMs / 60_000L).coerceAtLeast(1L)

    val embeddedInChrome = topContentPadding > 0.dp
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(colorScheme.surface)
                .then(
                    if (embeddedInChrome) {
                        Modifier
                    } else {
                        Modifier.windowInsetsPadding(WindowInsets.statusBars)
                    },
                ).verticalScroll(rememberScrollState())
                .padding(
                    top = if (embeddedInChrome) topContentPadding + 10.dp else 0.dp,
                    bottom = bottomContentPadding + 28.dp,
                ).then(
                    if (embeddedInChrome) {
                        Modifier
                    } else {
                        Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    },
                ),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        if (!embeddedInChrome) {
            // Top header bar (only when opened standalone outside Luctify's fixed top bar)
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = if (showBackButton) 6.dp else 18.dp, end = 12.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (showBackButton) {
                    IconButton(onClick = onBack) {
                        Icon(MetrolistIcons.AutoMirrored.Filled.ArrowBack, stringResource(Res.string.back))
                    }
                }
                Text(
                    text = stringResource(Res.string.wrapped),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onShare) {
                    Icon(MetrolistIcons.Outlined.Share, stringResource(Res.string.wrapped_hub_share_summary))
                }
            }
        }

        // 2-Column Quick-Access Grid (Spotify Wrapped Hub style)
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                WrappedHubQuickTile(
                    title = stringResource(Res.string.wrapped_hub_your_wrapped),
                    thumbnailUrl = null,
                    fallbackIcon = MetrolistIcons.Outlined.AutoAwesome,
                    badgeGradient = listOf(Color(0xFF9DF25D), Color(0xFF4F6BF7)),
                    onClick = { onOpenStory(WrappedChapter.COVER) },
                    modifier = Modifier.weight(1f),
                )
                WrappedHubQuickTile(
                    title = stringResource(Res.string.wrapped_hub_top_songs, yearText),
                    thumbnailUrl = topSong?.thumbnailUrl,
                    fallbackIcon = MetrolistIcons.Outlined.MusicNote,
                    badgeGradient = listOf(Color(0xFFFF2E93), Color(0xFF8338EC)),
                    onClick = onPlayTopSongs,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                WrappedHubQuickTile(
                    title = stringResource(Res.string.wrapped_hub_sound_aura),
                    thumbnailUrl = null,
                    fallbackIcon = MetrolistIcons.Outlined.Palette,
                    badgeGradient = listOf(personality.primaryColor, personality.secondaryColor),
                    onClick = { onOpenStory(WrappedChapter.AURA) },
                    modifier = Modifier.weight(1f),
                )
                WrappedHubQuickTile(
                    title = stringResource(Res.string.wrapped_hub_top_artists),
                    thumbnailUrl = topArtist?.thumbnailUrl,
                    fallbackIcon = MetrolistIcons.Outlined.Person,
                    badgeGradient = listOf(Color(0xFF06D6A0), Color(0xFF118AB2)),
                    onClick = { onOpenStory(WrappedChapter.ARTISTS) },
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                WrappedHubQuickTile(
                    title = stringResource(Res.string.wrapped_hub_top_albums),
                    thumbnailUrl = topAlbum?.thumbnailUrl,
                    fallbackIcon = MetrolistIcons.Outlined.LibraryMusic,
                    badgeGradient = listOf(Color(0xFFFF9F1C), Color(0xFFE71D36)),
                    onClick = { onOpenStory(WrappedChapter.ALBUMS) },
                    modifier = Modifier.weight(1f),
                )
                WrappedHubQuickTile(
                    title = stringResource(Res.string.wrapped_hub_share_summary),
                    thumbnailUrl = null,
                    fallbackIcon = MetrolistIcons.Outlined.Share,
                    badgeGradient = listOf(Color(0xFF4361EE), Color(0xFF7209B7)),
                    onClick = onShare,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Animated Center Hero Banner Card ("Your 2026 Wrapped — Dive into your year in listening. [ Let's go ]")
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF12101C),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(256.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(role = Role.Button) { onOpenStory(WrappedChapter.COVER) },
        ) {
            Box(Modifier.fillMaxSize()) {
                WrappedHeroWaveBackdrop(
                    motionEnabled = motionEnabled,
                    modifier = Modifier.matchParentSize(),
                )
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = stringResource(Res.string.wrapped_hub_hero_title, yearText),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(Res.string.wrapped_hub_hero_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(26.dp))
                    Button(
                        onClick = { onOpenStory(WrappedChapter.COVER) },
                        shape = CircleShape,
                        colors =
                            ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color(0xFF12101C),
                            ),
                        contentPadding = PaddingValues(horizontal = 28.dp, vertical = 12.dp),
                    ) {
                        Text(
                            text = stringResource(Res.string.wrapped_hub_lets_go),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        // "Made for you" Horizontal Poster Showcase
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = stringResource(Res.string.wrapped_hub_made_for_you),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 18.dp).semantics { heading() },
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item(key = "top_songs_poster") {
                    WrappedMadeForYouPoster(
                        title = stringResource(Res.string.wrapped_hub_top_songs, yearText),
                        subtitle = stringResource(Res.string.wrapped_hub_top_songs_subtitle, yearText),
                        gradient = listOf(Color(0xFF2B1033), Color(0xFFFF2E93), Color(0xFF111218)),
                        thumbnailUrl = topSong?.thumbnailUrl,
                        onClick = onPlayTopSongs,
                    )
                }
                if (topArtist != null) {
                    item(key = "top_artist_mix") {
                        WrappedMadeForYouPoster(
                            title = stringResource(Res.string.wrapped_hub_artist_mix_title, topArtist.title),
                            subtitle = stringResource(Res.string.wrapped_hub_artist_mix_subtitle, topArtist.title),
                            gradient = listOf(Color(0xFF0A2A22), Color(0xFF06D6A0), Color(0xFF10151C)),
                            thumbnailUrl = topArtist.thumbnailUrl,
                            circularArtwork = true,
                            onClick = onPlayTopArtistMix,
                        )
                    }
                }
                item(key = "sound_aura_poster") {
                    WrappedAuraPosterCard(
                        personality = personality,
                        motionEnabled = motionEnabled,
                        onClick = { onOpenStory(WrappedChapter.AURA) },
                    )
                }
                item(key = "minutes_poster") {
                    WrappedMadeForYouPoster(
                        title = stringResource(Res.string.wrapped_hub_minutes_card_title, formatter.number(totalMinutes)),
                        subtitle =
                            stringResource(
                                Res.string.wrapped_hub_minutes_card_subtitle,
                                formatter.number(state.totalPlays.toLong()),
                            ),
                        gradient = listOf(Color(0xFF072AC8), Color(0xFF1E96FC), Color(0xFF0A1128)),
                        thumbnailUrl = null,
                        onClick = { onOpenStory(WrappedChapter.TIME) },
                    )
                }
            }
        }
    }
}

@Composable
private fun WrappedHubQuickTile(
    title: String,
    thumbnailUrl: String?,
    fallbackIcon: ImageVector,
    badgeGradient: List<Color>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colorScheme.surfaceContainerHigh,
        border = BorderStroke(0.5.dp, colorScheme.outlineVariant.copy(alpha = 0.25f)),
        modifier = modifier.height(56.dp).clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onClick),
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(56.dp).background(Brush.linearGradient(badgeGradient)),
                contentAlignment = Alignment.Center,
            ) {
                if (!thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(
                        url = thumbnailUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = fallbackIcon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 16.sp,
                modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
            )
        }
    }
}

@Composable
private fun WrappedMadeForYouPoster(
    title: String,
    subtitle: String,
    gradient: List<Color>,
    thumbnailUrl: String?,
    circularArtwork: Boolean = false,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier.width(164.dp).clickable(role = Role.Button, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF14151C),
            modifier = Modifier.size(164.dp),
        ) {
            Box(
                modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(gradient)).padding(14.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (!thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(
                        url = thumbnailUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        shape = if (circularArtwork) CircleShape else RoundedCornerShape(14.dp),
                        modifier = Modifier.size(96.dp),
                    )
                } else {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                    )
                }
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun WrappedAuraPosterCard(
    personality: WrappedPersonality,
    motionEnabled: Boolean,
    onClick: () -> Unit,
) {
    val personalityTitle = stringResource(personality.titleRes)
    Column(
        modifier = Modifier.width(164.dp).clickable(role = Role.Button, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF150C24),
            modifier = Modifier.size(164.dp),
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                WrappedAuraSphere(
                    primary = personality.primaryColor,
                    secondary = personality.secondaryColor,
                    accent = personality.accentColor,
                    motionEnabled = motionEnabled,
                    modifier = Modifier.size(136.dp),
                )
            }
        }
        Text(
            text = stringResource(Res.string.wrapped_hub_sound_aura),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = personalityTitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun WrappedAuraChapter(
    state: StatisticsUiState,
    snapshot: HistoryStatisticsSnapshot,
    palette: WrappedPalette,
    visible: Boolean,
    motionEnabled: Boolean,
    spin: () -> Float,
) {
    val personality = remember(state, snapshot) { computeWrappedPersonality(state, snapshot) }
    val tags = personality.tagResList.map { stringResource(it) }

    WrappedStage(WrappedPattern.RINGS, palette, motionEnabled, spin) { side ->
        WrappedAuraSphere(
            primary = personality.primaryColor,
            secondary = personality.secondaryColor,
            accent = personality.accentColor,
            motionEnabled = motionEnabled,
            modifier = Modifier.size(minOf(side * 0.92f, 260.dp)),
        )
    }
    WrappedSticker(
        stringResource(Res.string.wrapped_aura_kicker),
        palette,
        visible,
        motionEnabled,
        Modifier.semantics { heading() },
    )
    WrappedHeadline(
        stringResource(personality.titleRes),
        palette,
        Modifier.fillMaxWidth().wrappedEntrance(visible, motionEnabled, 1),
        maxFontSize = 68.sp,
        visible = visible,
        motionEnabled = motionEnabled,
    )
    Text(
        text = stringResource(personality.descRes),
        style = MaterialTheme.typography.bodyLarge,
        color = palette.ink.copy(alpha = 0.88f),
        modifier = Modifier.wrappedEntrance(visible, motionEnabled, 2),
    )
    WrappedPills(
        labels = tags,
        palette = palette,
        visible = visible,
        motionEnabled = motionEnabled,
    )
}

@Composable
internal fun WrappedBentoSummaryCard(
    state: StatisticsUiState,
    snapshot: HistoryStatisticsSnapshot,
    palette: WrappedPalette,
) {
    val personality = remember(state, snapshot) { computeWrappedPersonality(state, snapshot) }
    val topArtists = state.artists.take(5)
    val topSongs = state.tracks.take(5)
    if (topArtists.isEmpty() && topSongs.isEmpty()) return

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = palette.ink.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, palette.ink.copy(alpha = 0.16f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(personality.titleRes),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = palette.fill,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (topArtists.isNotEmpty()) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(Res.string.wrapped_bento_top_artists),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.ink.copy(alpha = 0.72f),
                        )
                        topArtists.forEachIndexed { idx, artist ->
                            Text(
                                text = "${idx + 1}. ${artist.title}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                if (topSongs.isNotEmpty()) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(Res.string.wrapped_bento_top_songs),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.ink.copy(alpha = 0.72f),
                        )
                        topSongs.forEachIndexed { idx, song ->
                            Text(
                                text = "${idx + 1}. ${song.title}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.ink,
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
