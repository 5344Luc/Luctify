package com.luctify.android.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.luctify.android.R
import com.luctify.android.playback.PlayerConnection
import com.luctify.shared.model.SongItem
import com.luctify.shared.playback.MusicQueueEntry
import com.luctify.shared.ui.components.images.AsyncImage
import com.luctify.shared.ui.haptics.HapticEvent
import com.luctify.shared.ui.haptics.rememberMetrolistHaptics
import com.luctify.shared.ui.icons.LuctifyIcons
import com.luctify.shared.utils.formatDuration
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

internal data class KaraokeQueuePlayback(
    val song: SongItem?,
    val singerName: String?,
    val playing: Boolean,
    val connection: PlayerConnection?,
    val remotePositionMs: Long = 0,
    val remoteDurationMs: Long = 0,
    val onOpen: (() -> Unit)? = null,
    val onToggle: (() -> Unit)? = null,
    val onSkip: (() -> Unit)? = null,
)

internal fun SongItem.queueSingerName(): String =
    listOfNotNull(karaokeTurn?.singerName?.takeIf(String::isNotBlank), karaokeTurn?.partnerName).joinToString(" & ")

@Composable
internal fun KaraokeQueueScreen(
    playback: KaraokeQueuePlayback,
    entries: List<MusicQueueEntry>,
    singer: KaraokeSinger,
    singerId: String?,
    singers: Map<String, KaraokeSinger>,
    defaultPhoto: String?,
    preferences: KaraokePreferences,
    downloadedIds: Set<String>,
    editable: Boolean,
    restoring: Boolean,
    listState: LazyListState,
    focusEntry: Long?,
    onFocusHandled: () -> Unit,
    onAdd: () -> Unit,
    onSongbook: () -> Unit,
    onReminder: () -> Unit,
    onManage: () -> Unit,
    onEntry: (MusicQueueEntry) -> Unit,
    onAssign: (MusicQueueEntry) -> Unit,
    onMove: (MusicQueueEntry, MusicQueueEntry) -> Unit,
) {
    var filter by rememberSaveable { mutableStateOf(KaraokeQueueFilter.ALL) }
    val participants = remember(entries, playback.song, singerId) {
        (entries.flatMap { it.song.karaokeTurn.singerIds() } + playback.song?.karaokeTurn.singerIds() + listOfNotNull(singerId)).toSet()
    }
    val group = preferences.queueLayout.isGroup(entries, playback.song, singerId)
    val availableFilters = KaraokeQueueFilter.entries.filter { group || it != KaraokeQueueFilter.MINE }
    val selected = filter.takeIf { it in availableFilters } ?: KaraokeQueueFilter.ALL
    val rows = remember(entries, singerId, selected) { entries.queueRows(selected, singerId) }
    val byKey = remember(entries) { entries.associateBy(MusicQueueEntry::key) }
    val allowDrag = editable && selected == KaraokeQueueFilter.ALL
    val reorder = rememberReorderableLazyListState(listState) { from, to ->
        if (allowDrag) {
            val source = byKey[from.key]
            val target = byKey[to.key]
            if (source != null && target != null) onMove(source, target)
        }
    }
    val haptics = rememberMetrolistHaptics()
    val hasPlayback = playback.song != null
    val showReminder = group && (hasPlayback || entries.isNotEmpty())
    BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentAlignment = Alignment.TopCenter) {
        val twoPanes = maxWidth >= 660.dp || (maxWidth >= 560.dp && maxHeight < 430.dp)
        val heroVisible by remember(listState) { derivedStateOf { listState.firstVisibleItemIndex <= 1 } }
        LaunchedEffect(focusEntry, twoPanes, rows) {
            val entry = focusEntry ?: return@LaunchedEffect
            val target = rows.indexOfFirst { it.value.key == entry }
            if (target >= 0) {
                listState.scrollToItem(target + if (twoPanes) 2 else 3 + (if (hasPlayback) 1 else 0) + (if (showReminder) 1 else 0))
                onFocusHandled()
            } else if (selected != KaraokeQueueFilter.ALL) {
                filter = KaraokeQueueFilter.ALL
            } else {
                onFocusHandled()
            }
        }
        val queueContent: LazyListScope.() -> Unit = {
            item("up-next") {
                QueueSectionHeader(entries.size, onManage)
            }
            item("filters") {
                if (entries.isNotEmpty()) {
                    KaraokeFilterChips(availableFilters.map { it.label }, selected.label) { label ->
                        filter = availableFilters.first { it.label == label }
                    }
                }
            }
            if (restoring) {
                item("restoring") {
                    Text("Restoring queue…", Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else if (rows.isEmpty()) {
                item("empty") { EmptyKaraokeQueue(hasPlayback, entries.isNotEmpty(), selected, onAdd, onSongbook) }
            }
            items(rows, key = { it.value.key }) { (index, entry) ->
                ReorderableItem(reorder, key = entry.key, enabled = allowDrag) { dragging ->
                    QueueSongRow(
                        entry, index, singerId, singers, defaultPhoto, group, preferences, entry.song.id in downloadedIds,
                        dragging, onEntry = { onEntry(entry) }, onAssign = { onAssign(entry) }.takeIf { editable },
                        handle = if (allowDrag) {
                            Modifier.draggableHandle(onDragStarted = { haptics.perform(HapticEvent.DRAG_START) },
                                onDragStopped = { haptics.perform(HapticEvent.DRAG_SNAP) })
                        } else null,
                    )
                }
            }
        }
        Column(Modifier.widthIn(max = 1192.dp).fillMaxSize()) {
            if (twoPanes) {
                QueuePageHeader(playback.playing, onAdd)
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    LazyColumn(Modifier.weight(0.42f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 12.dp)) {
                        if (hasPlayback) item { NowSingingHeroCard(playback) }
                        if (showReminder) item { PersonalTurnReminder(singer, singerId, defaultPhoto, playback, entries, onReminder, onAdd) }
                        if (entries.isNotEmpty()) item {
                            Text("${participants.size} participating · ${queueSongCount(entries.size)}",
                                color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    LazyColumn(Modifier.weight(0.58f).fillMaxHeight(), state = listState,
                        contentPadding = PaddingValues(bottom = 16.dp), content = queueContent)
                }
            } else {
                AnimatedVisibility(visible = hasPlayback && !heroVisible, enter = expandVertically(), exit = ExitTransition.None) {
                    CollapsedQueuePlayer(playback)
                }
                LazyColumn(Modifier.weight(1f), state = listState, contentPadding = PaddingValues(bottom = 16.dp)) {
                    item("page-header") { QueuePageHeader(playback.playing, onAdd) }
                    if (hasPlayback) item("hero") {
                        Box(Modifier.padding(top = 8.dp, bottom = 10.dp)) { NowSingingHeroCard(playback) }
                    }
                    if (showReminder) item("personal-turn") {
                        Box(Modifier.padding(bottom = 6.dp)) {
                            PersonalTurnReminder(singer, singerId, defaultPhoto, playback, entries, onReminder, onAdd)
                        }
                    }
                    queueContent()
                }
            }
        }
    }
}

@Composable
private fun QueuePageHeader(playing: Boolean, onAdd: () -> Unit) {
    val amplitude by animateFloatAsState(if (playing) 1f else 0.65f, label = "Queue waveform")
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val showWaveform = maxWidth >= 280.dp && LocalDensity.current.fontScale < 1.35f
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Queue", Modifier.weight(1f, fill = false), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
                if (showWaveform) KaraokeWaveform(Modifier.size(width = 52.dp, height = 32.dp), amplitude = amplitude)
            }
            FilledTonalButton(onClick = onAdd, modifier = Modifier.heightIn(min = 48.dp), contentPadding = PaddingValues(horizontal = 12.dp)) {
                Icon(LuctifyIcons.Filled.Add, null, Modifier.size(20.dp))
                Text("Add song", Modifier.padding(start = 5.dp), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun NowSingingHeroCard(playback: KaraokeQueuePlayback) {
    val song = playback.song ?: return
    val credits = remember(song) { karaokeDisplay(song) }
    val colors = MaterialTheme.colorScheme
    val dark = colors.onSurface.luminance() > colors.surface.luminance()
    val background = if (dark) colors.surfaceContainerHigh else colors.inverseSurface
    val foreground = if (dark) colors.onSurface else colors.inverseOnSurface
    val accent = if (dark) colors.primary else colors.inversePrimary
    val shape = RoundedCornerShape(24.dp)
    BoxWithConstraints(Modifier.fillMaxWidth().clip(shape).background(background)) {
        val stageWidth = maxWidth * .48f
        Box(Modifier.matchParentSize()) {
            val fallback = painterResource(R.drawable.karaoke_queue_stage)
            if (song.thumbnail.isNullOrBlank()) {
                Image(fallback, null, Modifier.align(Alignment.CenterEnd).width(stageWidth).fillMaxHeight(),
                    alignment = Alignment.TopCenter, contentScale = ContentScale.Crop)
            } else {
                AsyncImage(song.thumbnail, Modifier.matchParentSize(), alignment = Alignment.CenterEnd, error = fallback)
            }
            Box(Modifier.matchParentSize().background(Brush.horizontalGradient(
                0f to background, .46f to background.copy(alpha = .98f), .69f to background.copy(alpha = .66f),
                1f to background.copy(alpha = .06f),
            )).then(if (playback.onOpen != null) Modifier.clickable(onClickLabel = "Open karaoke player", onClick = playback.onOpen)
                else Modifier))
        }
        Column(
            Modifier.fillMaxWidth().heightIn(min = 192.dp).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val amplitude by animateFloatAsState(if (playback.playing) 1f else .50f, label = "Now singing waveform")
                KaraokeWaveform(Modifier.size(width = 22.dp, height = 17.dp), accent, amplitude)
                Text(listOfNotNull("Now singing", playback.singerName).joinToString(" • "),
                    color = foreground, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Text(credits.title, Modifier.fillMaxWidth(.69f), color = foreground,
                style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, maxLines = 3, overflow = TextOverflow.Ellipsis)
            if (credits.artist.isNotBlank()) Text(credits.artist, Modifier.fillMaxWidth(.80f), color = accent,
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            QueueProgress(playback, Modifier.padding(top = 6.dp).fillMaxWidth(.62f), accent, foreground, showTime = true)
            if (playback.onToggle != null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KaraokePlaybackButton(playback.playing, playback.onToggle, size = 48.dp)
                    IconButton(onClick = { playback.onSkip?.invoke() }, enabled = playback.onSkip != null) {
                        Icon(LuctifyIcons.Rounded.SkipNext, "Next song", tint = foreground.copy(alpha = if (playback.onSkip != null) 1f else .45f))
                    }
                }
            }
        }
    }
}

@Composable
private fun CollapsedQueuePlayer(playback: KaraokeQueuePlayback) {
    val song = playback.song ?: return
    val colors = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(18.dp), color = colors.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).then(if (playback.onOpen != null) Modifier.clickable(onClickLabel = "Open karaoke player",
                onClick = playback.onOpen) else Modifier), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                KaraokeArtwork(song, Modifier.size(42.dp))
                Column(Modifier.weight(1f)) {
                    Text(karaokeDisplay(song).title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    playback.singerName?.let { Text(it, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    QueueProgress(playback, Modifier.fillMaxWidth().padding(top = 4.dp), colors.primary, colors.onSurface, showTime = false)
                }
            }
            playback.onToggle?.let { KaraokePlaybackButton(playback.playing, it, size = 48.dp) }
        }
    }
}

@Composable
private fun QueueProgress(playback: KaraokeQueuePlayback, modifier: Modifier, accent: Color, textColor: Color, showTime: Boolean) {
    val position = playback.connection?.currentPosition?.collectAsStateWithLifecycle()?.value ?: playback.remotePositionMs
    val duration = playback.connection?.duration?.collectAsStateWithLifecycle()?.value?.takeIf { it > 0 }
        ?: playback.remoteDurationMs.takeIf { it > 0 } ?: playback.song?.duration?.times(1000L) ?: 0L
    val fraction = if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
    Column(modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(textColor.copy(alpha = .25f))
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f) }) {
            Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().clip(CircleShape).background(accent))
        }
        if (showTime) Text("${formatDuration(position.coerceAtLeast(0))} / ${if (duration > 0) formatDuration(duration) else "–"}",
            style = MaterialTheme.typography.bodySmall, color = textColor)
    }
}

@Composable
private fun PersonalTurnReminder(
    singer: KaraokeSinger,
    singerId: String?,
    defaultPhoto: String?,
    playback: KaraokeQueuePlayback,
    entries: List<MusicQueueEntry>,
    onReminder: () -> Unit,
    onAdd: () -> Unit,
) {
    val position = playback.connection?.currentPosition?.collectAsStateWithLifecycle()?.value ?: playback.remotePositionMs
    val duration = playback.connection?.duration?.collectAsStateWithLifecycle()?.value ?: playback.remoteDurationMs
    val speed = playback.connection?.playbackSpeedFlow?.collectAsStateWithLifecycle()?.value ?: 1f
    val text = karaokeTurnMessage(singerId, playback.song, entries, position, duration, speed)
    val colors = MaterialTheme.colorScheme
    Surface(color = colors.secondaryContainer, contentColor = colors.onSecondaryContainer,
        shape = RoundedCornerShape(17.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KaraokeSingerAvatar(singer.name, singer.profilePhoto(defaultPhoto), 36.dp)
            VerticalDivider(Modifier.height(24.dp), color = colors.onSecondaryContainer.copy(alpha = .30f))
            Column(Modifier.weight(1f)) {
                AnimatedContent(text, label = "Personal turn") { message ->
                    Text(message, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                if (entries.none { it.song.isSungBy(singerId) } && playback.song?.isSungBy(singerId) != true) {
                    TextButton(onClick = onAdd) { Text("Add song") }
                }
            }
            IconButton(onClick = onReminder) {
                Icon(painterResource(if (singer.turnReminder) R.drawable.karaoke_symbol_notifications_active else R.drawable.karaoke_symbol_notifications),
                    if (singer.turnReminder) "Disable turn reminder" else "Enable turn reminder")
            }
        }
    }
}

internal fun queueSongCount(count: Int) = "$count ${if (count == 1) "song" else "songs"}"

@Composable
private fun QueueSectionHeader(count: Int, onManage: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 46.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Up next", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        AnimatedContent(count, label = "Upcoming song count") { Text(queueSongCount(it), style = MaterialTheme.typography.bodyMedium) }
        IconButton(onClick = onManage) {
            Icon(painterResource(R.drawable.karaoke_symbol_tune), "Manage queue", tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun QueueSongRow(
    entry: MusicQueueEntry,
    index: Int,
    singerId: String?,
    singers: Map<String, KaraokeSinger>,
    defaultPhoto: String?,
    group: Boolean,
    preferences: KaraokePreferences,
    downloaded: Boolean,
    dragging: Boolean,
    onEntry: () -> Unit,
    onAssign: (() -> Unit)?,
    handle: Modifier?,
) {
    val song = entry.song
    val credits = remember(song) { karaokeDisplay(song) }
    val mine = group && song.isSungBy(singerId)
    val assigned = song.karaokeTurn.singerIds().isNotEmpty()
    val colors = MaterialTheme.colorScheme
    val foreground = if (mine) colors.primary else colors.onSurface
    val tint by animateColorAsState(if (dragging) colors.surfaceContainerHigh else Color.Transparent, label = "Queue row")
    Surface(color = tint, shape = RoundedCornerShape(14.dp), shadowElevation = if (dragging) 3.dp else 0.dp) {
        Row(Modifier.fillMaxWidth().heightIn(min = 59.dp).padding(start = 3.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            if (preferences.showQueueNumbers) {
                Box(Modifier.sizeIn(minWidth = 27.dp, minHeight = 27.dp).clip(RoundedCornerShape(7.dp))
                    .background(colors.secondaryContainer).padding(horizontal = 4.dp), contentAlignment = Alignment.Center) {
                    Text((index + 1).toString(), color = colors.onSecondaryContainer,
                        style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
            }
            if (group) {
                if (preferences.showQueueAvatars) QueueSingerAvatars(song, singers, defaultPhoto)
            } else {
                KaraokeArtwork(song, Modifier.size(43.dp), 10.dp)
            }
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(credits.title, Modifier.weight(1f, fill = false), color = foreground,
                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    AnimatedVisibility(index == 0) {
                        Surface(shape = CircleShape, color = colors.secondaryContainer, contentColor = colors.onSecondaryContainer) {
                            Text("Next", Modifier.padding(horizontal = 7.dp, vertical = 3.dp), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                if (!assigned && onAssign != null) {
                    Row(Modifier.heightIn(min = 48.dp).clickable(onClick = onAssign),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(painterResource(R.drawable.karaoke_symbol_person_add), null, Modifier.size(17.dp))
                        Text("Assign singer", style = MaterialTheme.typography.bodyMedium)
                    }
                } else {
                    val label = if (group) {
                        song.queueSingerName().ifBlank { "Unassigned" } + if (mine) " (You)" else ""
                    } else credits.artist
                    val details = listOfNotNull(label.takeIf(String::isNotBlank),
                        song.duration?.takeIf { (preferences.showQueueDurations ?: !group) && it > 0 }?.let { formatDuration(it * 1000L) },
                        "Downloaded".takeIf { downloaded && !group })
                    if (details.isNotEmpty()) Text(details.joinToString(" · "), style = MaterialTheme.typography.bodyMedium,
                        color = if (mine) foreground else colors.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            if (handle != null) Box(handle.size(48.dp), contentAlignment = Alignment.Center) {
                Icon(painterResource(R.drawable.karaoke_symbol_drag_handle), "Drag to reorder turn ${index + 1}", Modifier.size(22.dp))
            }
            IconButton(onClick = onEntry) {
                Icon(painterResource(R.drawable.karaoke_symbol_more_vert), "Actions for ${credits.title}", Modifier.size(22.dp))
            }
        }
    }
}

@Composable
private fun QueueSingerAvatars(song: SongItem, singers: Map<String, KaraokeSinger>, defaultPhoto: String?) {
    val turn = song.karaokeTurn
    val primary = turn?.singerName.orEmpty()
    val partner = turn?.partnerName.orEmpty()
    val colors = MaterialTheme.colorScheme
    when {
        primary.isBlank() -> Surface(shape = CircleShape, color = colors.secondaryContainer, modifier = Modifier.size(43.dp)) {
            Box(contentAlignment = Alignment.Center) { Icon(painterResource(R.drawable.karaoke_symbol_person), null, Modifier.size(24.dp)) }
        }
        partner.isNotBlank() -> Box(Modifier.size(width = 52.dp, height = 43.dp)) {
            Box(Modifier.align(Alignment.CenterStart)) { KaraokeSingerAvatar(primary, singers[turn?.singerId]?.profilePhoto(defaultPhoto), 33.dp) }
            Surface(Modifier.align(Alignment.CenterEnd).padding(top = 6.dp), shape = CircleShape, color = colors.surface) {
                Box(Modifier.padding(1.dp)) { KaraokeSingerAvatar(partner, singers[turn?.partnerId]?.profilePhoto(defaultPhoto), 30.dp) }
            }
        }
        else -> KaraokeSingerAvatar(primary, singers[turn?.singerId]?.profilePhoto(defaultPhoto), 43.dp)
    }
}

@Composable
private fun EmptyKaraokeQueue(
    hasPlayback: Boolean,
    hasEntries: Boolean,
    filter: KaraokeQueueFilter,
    onAdd: () -> Unit,
    onSongbook: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(vertical = 20.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp)) {
        if (!hasEntries && !hasPlayback) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                Icon(painterResource(R.drawable.karaoke_symbol_mic_external_on_filled), null,
                    Modifier.padding(17.dp).size(32.dp))
            }
        }
        Text(when {
            hasEntries && filter == KaraokeQueueFilter.MINE -> "No songs queued for you"
            hasEntries -> "Every song has a singer"
            hasPlayback -> "Nothing up next"
            else -> "Your stage is ready!"
        }, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        if (!hasEntries) {
            if (!hasPlayback) Text("Add your first song to start a karaoke session.", style = MaterialTheme.typography.bodyMedium)
            FilledTonalButton(onClick = onAdd) { Text("Add song") }
            if (!hasPlayback) TextButton(onClick = onSongbook) { Text("Browse Songbook") }
        }
    }
}
