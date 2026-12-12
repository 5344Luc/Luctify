@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.luctify.android.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.luctify.android.R
import com.luctify.android.ui.component.AdaptiveModalBottomSheet
import com.luctify.shared.model.SongItem
import com.luctify.shared.playback.MusicQueueEntry
import com.luctify.shared.ui.icons.LuctifyIcons
import com.luctify.shared.utils.formatDuration

@Composable
internal fun QueueEntrySheet(
    entry: MusicQueueEntry,
    position: Int,
    total: Int,
    editable: Boolean,
    favorite: Boolean,
    canDownload: Boolean,
    hasPartner: Boolean,
    onDismiss: () -> Unit,
    onPlay: () -> Unit,
    onMove: (Int) -> Unit,
    onSinger: () -> Unit,
    onPartner: () -> Unit,
    onFavorite: () -> Unit,
    onSave: () -> Unit,
    onDownload: () -> Unit,
    onRemove: () -> Unit,
) {
    val song = entry.song
    val provider = song.artists.joinToString(", ") { it.name }
    val artist = karaokeDisplay(song).artist
    AdaptiveModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(contentPadding = PaddingValues(bottom = 14.dp)) {
            item {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    KaraokeArtwork(song, Modifier.size(62.dp))
                    Column(Modifier.weight(1f)) {
                        Text(song.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (artist.isNotBlank()) Text(artist, style = MaterialTheme.typography.bodyMedium)
                        if (provider.isNotBlank() && provider != artist) {
                            Text(provider, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(song.queueSingerName().ifBlank { "Unassigned" }, style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            if (editable) {
                item { QueueSheetAction("Sing now", painterResource(R.drawable.karaoke_symbol_mic_external_on_filled), onClick = onPlay) }
                if (position > 0) {
                    item { QueueSheetAction("Play next", rememberVectorPainter(LuctifyIcons.Rounded.SkipNext), onClick = { onMove(0) }) }
                    if (position > 1) item { QueueSheetAction("Move up", rememberVectorPainter(LuctifyIcons.Outlined.KeyboardArrowUp), onClick = { onMove(position - 1) }) }
                }
                if (position + 1 < total) item {
                    QueueSheetAction("Move down", rememberVectorPainter(LuctifyIcons.Outlined.KeyboardArrowDown), onClick = { onMove(position + 1) })
                }
                item {
                    QueueSheetAction(if (song.queueSingerName().isBlank()) "Assign singer" else "Change singer",
                        painterResource(R.drawable.karaoke_symbol_person_add), onClick = onSinger)
                }
                if (song.queueSingerName().isNotBlank() && hasPartner) item {
                    QueueSheetAction(if (song.karaokeTurn?.partnerId != null) "Change duet partner" else "Add duet partner",
                        painterResource(R.drawable.karaoke_symbol_person_add), onClick = onPartner)
                }
            }
            item { QueueSheetAction(if (favorite) "Remove from Favorites" else "Add to Favorites", onClick = onFavorite) }
            item { QueueSheetAction("Save to Songbook", painterResource(R.drawable.karaoke_symbol_menu_book), onClick = onSave) }
            if (canDownload) item { QueueSheetAction("Download video", onClick = onDownload) }
            if (editable) item {
                QueueSheetAction("Remove from queue", rememberVectorPainter(LuctifyIcons.Outlined.Delete), destructive = true, onClick = onRemove)
            }
        }
    }
}

@Composable
internal fun QueueManagementSheet(
    entries: List<MusicQueueEntry>,
    preferences: KaraokePreferences,
    editable: Boolean,
    group: Boolean,
    hasSavedQueues: Boolean,
    onDismiss: () -> Unit,
    onMode: (KaraokeQueueMode) -> Unit,
    onReshuffle: () -> Unit,
    onDisplay: ((KaraokePreferences) -> KaraokePreferences) -> Unit,
    onManageSingers: () -> Unit,
    onAssign: () -> Unit,
    onSave: () -> Unit,
    onRestore: () -> Unit,
    onRemoveDuplicates: () -> Unit,
    onClearCompleted: (() -> Unit)?,
    onClear: () -> Unit,
) {
    val waiting = entries.count { it.song.karaokeTurn.singerIds().isEmpty() }
    val singers = entries.flatMap { it.song.karaokeTurn.singerIds() }.toSet().size
    val seconds = entries.map { it.song.duration }
    AdaptiveModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(contentPadding = PaddingValues(bottom = 14.dp)) {
            item {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("Manage queue", style = MaterialTheme.typography.headlineSmall)
                    Text("${queueSongCount(entries.size)} · $singers ${if (singers == 1) "singer" else "singers"} · $waiting unassigned",
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (seconds.isNotEmpty() && seconds.all { it != null && it > 0 }) {
                        Text("Upcoming duration ~${formatDuration(seconds.filterNotNull().sum() * 1000L)}",
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (editable) {
                item { QueueSheetHeading("Queue mode") }
                items(KaraokeQueueMode.entries) { mode ->
                    QueueRadioRow(mode.label, preferences.queueMode == mode) { if (mode != preferences.queueMode) onMode(mode) }
                }
                if (preferences.queueMode == KaraokeQueueMode.SHUFFLE && entries.size > 1) item {
                    QueueSheetAction("Reshuffle upcoming songs", painterResource(R.drawable.karaoke_symbol_shuffle), onClick = onReshuffle)
                }
            }
            item { QueueSheetHeading("Display") }
            items(KaraokeQueueLayout.entries) { layout -> QueueRadioRow(layout.label, preferences.queueLayout == layout) {
                onDisplay { it.copy(queueLayout = layout) }
            } }
            item { QueueSwitchRow("Show queue numbers", preferences.showQueueNumbers) { value -> onDisplay { it.copy(showQueueNumbers = value) } } }
            item { QueueSwitchRow("Show song durations", preferences.showQueueDurations ?: !group) { value ->
                onDisplay { it.copy(showQueueDurations = value) }
            } }
            item { QueueSwitchRow("Show singer avatars", preferences.showQueueAvatars) { value -> onDisplay { it.copy(showQueueAvatars = value) } } }
            item { QueueSheetAction("Manage singers", painterResource(R.drawable.karaoke_symbol_person), onClick = onManageSingers) }
            if (editable) {
                if (waiting > 0) item { QueueSheetAction("Assign unassigned songs", painterResource(R.drawable.karaoke_symbol_person_add), onClick = onAssign) }
                if (entries.isNotEmpty()) item { QueueSheetAction("Save queue as collection", onClick = onSave) }
                if (hasSavedQueues) item { QueueSheetAction("Restore a saved queue", onClick = onRestore) }
                if (entries.groupBy { it.song.id to it.song.karaokeTurn.singerIds() }.any { it.value.size > 1 }) item {
                    QueueSheetAction("Remove duplicate requests", destructive = true, onClick = onRemoveDuplicates)
                }
                if (onClearCompleted != null) item { QueueSheetAction("Clear completed entries", destructive = true, onClick = onClearCompleted) }
                if (entries.isNotEmpty()) item { QueueSheetAction("Clear upcoming queue", destructive = true, onClick = onClear) }
            }
        }
    }
}

@Composable
internal fun QueueSingerSheet(
    title: String,
    singers: List<KaraokeSinger>,
    defaultPhoto: String?,
    selectedId: String?,
    allowNone: Boolean,
    onDismiss: () -> Unit,
    onSelect: (KaraokeSinger?) -> Unit,
) {
    AdaptiveModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(contentPadding = PaddingValues(bottom = 14.dp)) {
            item { QueueSheetHeading(title) }
            if (allowNone) item { QueueSheetAction("Unassigned", painterResource(R.drawable.karaoke_symbol_person), onClick = { onSelect(null) }) }
            items(singers, key = KaraokeSinger::id) { candidate ->
                ListItem(
                    headlineContent = { Text(candidate.name) },
                    leadingContent = { KaraokeSingerAvatar(candidate.name, candidate.profilePhoto(defaultPhoto), 36.dp) },
                    trailingContent = { if (candidate.id == selectedId) Icon(LuctifyIcons.Filled.Check, "Selected") },
                    modifier = Modifier.clickable { onSelect(candidate) },
                )
            }
        }
    }
}

@Composable
internal fun QueueAddSongSheet(
    singer: KaraokeSinger,
    singers: List<KaraokeSinger>,
    downloads: List<SongItem>,
    guest: Boolean,
    onDismiss: () -> Unit,
    onSearch: (KaraokeSinger) -> Unit,
    onAdd: (SongItem, KaraokeSinger) -> Unit,
) {
    var source by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedSinger by rememberSaveable(singer.id) { mutableStateOf(singer.id) }
    var selectingSinger by rememberSaveable { mutableStateOf(false) }
    val selected = singers.firstOrNull { it.id == selectedSinger } ?: singer
    if (selectingSinger) {
        QueueSingerSheet("Choose a singer", singers, null, selected.id, false, { selectingSinger = false }) {
            selectedSinger = it?.id ?: singer.id
            selectingSinger = false
        }
        return
    }
    val sources = linkedMapOf(
        "favorites" to ("Favorites" to selected.favorites),
        "downloads" to ("Downloaded songs" to downloads),
        "history" to ("Recently performed" to selected.history),
    ) + selected.collections.associate { "collection:${it.id}" to (it.name to it.songs) }
    val chosen = sources[source]
    AdaptiveModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(contentPadding = PaddingValues(bottom = 14.dp)) {
            item { QueueSheetHeading(chosen?.first ?: "Add song") }
            if (chosen == null) {
                if (!guest && singers.size > 1) item {
                    QueueSheetAction("Singer · ${selected.name}", painterResource(R.drawable.karaoke_symbol_person), onClick = { selectingSinger = true })
                }
                item { QueueSheetAction("Search karaoke", painterResource(R.drawable.karaoke_symbol_search), onClick = { onSearch(selected) }) }
                sources.filterValues { (_, songs) -> songs.isNotEmpty() }.forEach { (key, value) ->
                    item(key) { QueueSheetAction(value.first, painterResource(R.drawable.karaoke_symbol_menu_book), onClick = { source = key }) }
                }
            } else {
                item { TextButton(onClick = { source = null }, modifier = Modifier.padding(start = 8.dp)) { Text("All sources") } }
                items(chosen.second.filterNot(SongItem::isUnavailable).distinctBy(SongItem::id), key = SongItem::id) { song ->
                    val credits = karaokeDisplay(song)
                    ListItem(
                        headlineContent = { Text(credits.title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                        supportingContent = credits.artist.takeIf(String::isNotBlank)?.let { { Text(it) } },
                        leadingContent = { KaraokeArtwork(song, Modifier.size(42.dp)) },
                        trailingContent = { Icon(LuctifyIcons.Filled.Add, "Add to queue") },
                        modifier = Modifier.clickable { onAdd(song, selected) },
                    )
                }
            }
        }
    }
}

@Composable
internal fun QueueRestoreSheet(collections: List<KaraokeCollection>, onDismiss: () -> Unit, onSelect: (KaraokeCollection) -> Unit) {
    AdaptiveModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(contentPadding = PaddingValues(bottom = 14.dp)) {
            item { QueueSheetHeading("Restore a saved queue") }
            items(collections, key = KaraokeCollection::id) { collection ->
                QueueSheetAction("${collection.name} · ${queueSongCount(collection.savedQueue.size)}",
                    painterResource(R.drawable.karaoke_symbol_menu_book), onClick = { onSelect(collection) })
            }
        }
    }
}

@Composable
internal fun QueueConfirmation(title: String, body: String, confirm: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(onDismissRequest = onDismiss, title = { Text(title) }, text = { Text(body) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirm) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

@Composable
private fun QueueSheetHeading(label: String) {
    Text(label, Modifier.padding(horizontal = 16.dp, vertical = 9.dp), style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.SemiBold)
}

@Composable
private fun QueueSheetAction(label: String, icon: Painter? = null, destructive: Boolean = false, onClick: () -> Unit) {
    val color = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    ListItem(headlineContent = { Text(label, color = color) },
        leadingContent = icon?.let { { Icon(it, null, Modifier.size(22.dp), tint = color) } },
        modifier = Modifier.clickable(role = Role.Button, onClick = onClick))
}

@Composable
private fun QueueRadioRow(label: String, checked: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(checked, role = Role.RadioButton, onClick = onClick).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        RadioButton(selected = checked, onClick = null)
        Text(label)
    }
}

@Composable
private fun QueueSwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, Modifier.weight(1f))
        Switch(checked, onCheckedChange = onChange)
    }
}
