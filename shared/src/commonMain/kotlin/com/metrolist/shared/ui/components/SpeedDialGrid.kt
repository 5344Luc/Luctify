package com.metrolist.shared.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.model.YTItem
import com.metrolist.shared.model.canonicalHomeItemId
import com.metrolist.shared.model.displayThumbnailUrl
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.haptics.HapticEvent
import com.metrolist.shared.ui.haptics.rememberMetrolistHaptics
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.menu.onSecondaryClick
import com.metrolist.shared.ui.navigation.navigationPopupSource

private val SpotifyCardShape = RoundedCornerShape(8.dp)
private val SpotifyCardHeight = 56.dp
private val SpotifyGridGap = 8.dp

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SpeedDialGrid(
    items: List<YTItem>,
    pinnedIds: List<String>,
    @Suppress("UNUSED_PARAMETER") surprisePinned: Boolean,
    onItemClick: (YTItem) -> Unit,
    onShowSpeedDialMenu: ((YTItem) -> Unit)? = null,
    onShowSpeedDialSecondaryMenu: ((YTItem) -> Unit)? = null,
    @Suppress("UNUSED_PARAMETER") onShowSurpriseMenu: (() -> Unit)? = null,
    @Suppress("UNUSED_PARAMETER") onShowSurpriseSecondaryMenu: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    isLandscape: Boolean = false,
    @Suppress("UNUSED_PARAMETER") landscapeMaxItemSize: Dp = 136.dp,
    @Suppress("UNUSED_PARAMETER") gridState: LazyGridState,
    @Suppress("UNUSED_PARAMETER") showSurprise: Boolean = true,
    @Suppress("UNUSED_PARAMETER") surpriseAtEndOfFirstPage: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    currentSongId: State<String?>,
    isPlaying: State<Boolean>,
    isItemEnabled: (YTItem) -> Boolean = { true },
) {
    val columns = if (isLandscape) 3 else 2
    val maxCards = if (isLandscape) 9 else 8
    val visibleItems = items.take(maxCards)
    if (visibleItems.isEmpty()) return

    val rows = visibleItems.chunked(columns)

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(contentPadding)
                .padding(top = 8.dp, bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(SpotifyGridGap),
    ) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(SpotifyGridGap),
            ) {
                rowItems.forEach { item ->
                    key(canonicalHomeItemId(item)) {
                        val enabled = isItemEnabled(item)
                        val playback by rememberItemPlayback(item.id, currentSongId, isPlaying)
                        SpotifyShortcutCard(
                            item = item,
                            isPinned = item.id in pinnedIds,
                            isCurrent = playback.isCurrent,
                            isPlaying = playback.isPlaying,
                            enabled = enabled,
                            onClick = { onItemClick(item) },
                            onShowMenu = onShowSpeedDialMenu?.takeIf { enabled }?.let { menu -> { menu(item) } },
                            onShowSecondaryMenu =
                                onShowSpeedDialSecondaryMenu?.takeIf { enabled }?.let { menu -> { menu(item) } },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                repeat(columns - rowItems.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SpotifyShortcutCard(
    item: YTItem,
    isPinned: Boolean,
    isCurrent: Boolean,
    isPlaying: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    onShowMenu: (() -> Unit)?,
    onShowSecondaryMenu: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberMetrolistHaptics()
    val containerColor =
        if (isCurrent) {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        }
    val border =
        if (isCurrent) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
        } else {
            null
        }

    Surface(
        shape = SpotifyCardShape,
        color = containerColor,
        border = border,
        modifier =
            modifier
                .height(SpotifyCardHeight)
                .graphicsLayer { alpha = if (enabled) 1f else 0.42f }
                .clip(SpotifyCardShape)
                .navigationPopupSource(SpotifyCardShape)
                .onSecondaryClick {
                    if (enabled) onShowSecondaryMenu?.invoke()
                }.combinedClickable(
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick,
                    onLongClick =
                        onShowMenu?.let { menu ->
                            {
                                haptics.perform(HapticEvent.LONG_PRESS)
                                menu()
                            }
                        },
                ),
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier =
                    Modifier
                        .size(SpotifyCardHeight)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                AsyncImage(
                    url = item.displayThumbnailUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                if (isCurrent) {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.42f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector =
                                if (isPlaying) {
                                    MetrolistIcons.Outlined.Equalizer
                                } else {
                                    MetrolistIcons.Filled.PlayArrow
                                },
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }

            Row(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.labelLarge,
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color =
                        if (isCurrent) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (isPinned) {
                    Icon(
                        imageVector = MetrolistIcons.Filled.PushPin,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
    }
}
