@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.luctify.android.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.luctify.android.R
import com.luctify.android.ui.component.AdaptiveModalBottomSheet
import com.luctify.shared.model.SongItem
import com.luctify.shared.model.isLive
import com.luctify.shared.ui.components.rememberModalSheetState
import com.luctify.shared.utils.formatDuration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

@Composable
internal fun BookOptionSheet(title: String, labels: List<String>, selected: String?, onDismiss: () -> Unit, onSelect: (String) -> Unit) {
    AdaptiveModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 14.dp)) {
            item { BookSheetTitle(title) }
            items(labels) { label ->
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(label == selected, role = Role.RadioButton,
                    onClick = { onSelect(label) }).padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    RadioButton(selected = label == selected, onClick = null)
                    Text(label, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

@Composable
internal fun BookCollectionSortSheet(singer: KaraokeSinger, dismiss: () -> Unit, onSelect: (CollectionSort) -> Unit) {
    val sorts = CollectionSort.entries.filter { it != CollectionSort.OPENED || singer.collections.any { it.openedAt > 0 } }
    BookOptionSheet("Sort collections", sorts.map { it.label }, singer.collectionSort.label, dismiss) { label ->
        onSelect(sorts.first { it.label == label })
    }
}

@Composable
internal fun BookCollectionActionsSheet(
    collection: KaraokeCollection, downloads: Set<String>, guest: Boolean, dismiss: () -> Unit,
    play: (Boolean) -> Unit, queue: () -> Unit, add: () -> Unit, download: () -> Unit, edit: () -> Unit,
    togglePin: () -> Unit, duplicate: () -> Unit, select: () -> Unit, delete: () -> Unit,
) {
    val context = LocalContext.current
    val availability = collection.songs.collectionAvailability(downloads, emptySet())
    AdaptiveModalBottomSheet(onDismissRequest = dismiss) {
        LazyColumn(contentPadding = PaddingValues(bottom = 14.dp)) {
            item {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    CollectionCoverArtwork(collection, Modifier.size(width = 72.dp, height = 52.dp).clip(RoundedCornerShape(12.dp)))
                    Column {
                        Text(collection.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("${availability.saved} of ${availability.total} downloaded", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            if (collection.songs.any { !it.isUnavailable }) {
                if (!guest) {
                    item { BookAction("Sing all", R.drawable.karaoke_symbol_mic_external_on_filled) { play(false) } }
                    if (collection.songs.size > 1) item { BookAction("Shuffle and sing", R.drawable.karaoke_symbol_shuffle) { play(true) } }
                }
                item { BookAction("Queue all", R.drawable.karaoke_symbol_playlist_add, onClick = queue) }
            }
            item { BookAction("Add songs", R.drawable.karaoke_symbol_add, onClick = add) }
            if (availability.remaining.isNotEmpty()) item {
                BookAction(if (availability.saved == 0) "Download all" else "Download remaining",
                    R.drawable.karaoke_symbol_download, onClick = download)
            }
            item { BookAction("Edit collection and cover", R.drawable.karaoke_symbol_edit, onClick = edit) }
            item { BookAction(if (collection.pinned) "Unpin collection" else "Pin collection", R.drawable.karaoke_symbol_push_pin, onClick = togglePin) }
            item { BookAction("Duplicate collection", R.drawable.karaoke_symbol_content_copy, onClick = duplicate) }
            item {
                BookAction("Share collection", R.drawable.karaoke_symbol_share) {
                    val content = buildString {
                        appendLine(collection.name)
                        collection.songs.forEach { song ->
                            val credits = karaokeDisplay(song)
                            appendLine(listOf(credits.title, credits.artist).filter(String::isNotBlank).joinToString(" · "))
                        }
                    }
                    dismiss()
                    context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain")
                        .putExtra(Intent.EXTRA_TEXT, content), null))
                }
            }
            item { BookAction("Select collections", R.drawable.karaoke_symbol_view_list, onClick = select) }
            item { BookAction("Delete collection", R.drawable.karaoke_symbol_delete, destructive = true, onClick = delete) }
        }
    }
}

@Composable
internal fun BookSongActionsSheet(
    song: SongItem, downloaded: Boolean, favorite: Boolean, guest: Boolean, dismiss: () -> Unit,
    onPlay: () -> Unit, onQueue: () -> Unit, onFavorite: () -> Unit, onSave: () -> Unit, onDownload: () -> Unit,
    onRemoveDownload: () -> Unit, onRemoveSong: (() -> Unit)?, onMoveUp: (() -> Unit)?, onMoveDown: (() -> Unit)?,
    onPlayNext: (() -> Unit)? = null,
) {
    val credits = remember(song) { karaokeSearchCredit(song) }
    AdaptiveModalBottomSheet(onDismissRequest = dismiss) {
        LazyColumn(contentPadding = PaddingValues(bottom = 14.dp)) {
            item {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    KaraokeArtwork(song, Modifier.size(52.dp))
                    Column {
                        Text(credits.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (credits.artist.isNotBlank()) Text(credits.artist, style = MaterialTheme.typography.bodyMedium)
                        val details = listOfNotNull(credits.version, credits.provider,
                            song.duration?.takeIf { it > 0 }?.let { formatDuration(it * 1000) })
                        if (details.isNotEmpty()) Text(details.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            if (!guest && !song.isUnavailable) item { BookAction("Sing now", R.drawable.karaoke_symbol_mic_external_on_filled, onClick = onPlay) }
            if (!guest && !song.isUnavailable && onPlayNext != null) item {
                BookAction("Play next", R.drawable.karaoke_symbol_queue_music, onClick = onPlayNext)
            }
            if (!song.isUnavailable) item { BookAction("Queue", R.drawable.karaoke_symbol_playlist_add, onClick = onQueue) }
            item { BookAction(if (favorite) "Remove favorite" else "Add to Favorites", R.drawable.karaoke_symbol_favorite, onClick = onFavorite) }
            item { BookAction("Add to collection", R.drawable.karaoke_symbol_menu_book, onClick = onSave) }
            if (downloaded) item { BookAction("Remove downloaded media", R.drawable.karaoke_symbol_delete, true, onRemoveDownload) }
            else if (!song.isUnavailable && !song.isLive) item { BookAction("Download video", R.drawable.karaoke_symbol_download, onClick = onDownload) }
            if (onMoveUp != null) item { BookAction("Move up", R.drawable.karaoke_symbol_sort, onClick = onMoveUp) }
            if (onMoveDown != null) item { BookAction("Move down", R.drawable.karaoke_symbol_sort, onClick = onMoveDown) }
            if (onRemoveSong != null) item { BookAction("Remove from collection", R.drawable.karaoke_symbol_delete, true, onRemoveSong) }
        }
    }
}

@Composable
internal fun BookSongPicker(
    existing: Set<String>, singer: KaraokeSinger, downloaded: List<SongItem>, queued: List<SongItem>, dismiss: () -> Unit,
    onAdd: (List<SongItem>) -> Unit,
) {
    var source by rememberSaveable { mutableStateOf("Library") }
    var query by rememberSaveable { mutableStateOf("") }
    var remote by remember { mutableStateOf<KaraokeBrowseResult?>(null) }
    val chosen = remember { mutableStateMapOf<String, SongItem>() }
    val sourceSongs = when (source) {
        "Favorites" -> singer.favorites
        "Downloaded" -> downloaded
        "History" -> singer.history
        "Queue" -> queued
        "Collections" -> singer.collections.flatMap { it.songs }
        "Karaoke search" -> remote?.songs.orEmpty()
        else -> singer.favorites + downloaded + singer.history + queued + singer.collections.flatMap { it.songs }
    }
    val songs = sourceSongs.distinctBy(SongItem::id).filter { source == "Karaoke search" || it.matchesSongbook(query) }
    LaunchedEffect(source, query) {
        remote = null
        if (source == "Karaoke search" && query.isNotBlank()) {
            delay(350)
            remote = searchKaraoke("${query.trim()} karaoke")
        }
    }
    AdaptiveModalBottomSheet(
        onDismissRequest = dismiss,
        sheetState = rememberModalSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded)),
    ) {
        Column(Modifier.padding(horizontal = 13.dp)) {
            BookSheetTitle("Add songs")
            BookSearchField(query, if (source == "Karaoke search") "Search karaoke online" else "Search available songs") { query = it }
            KaraokeFilterChips(listOf("Library", "Favorites", "Downloaded", "History", "Collections", "Queue", "Karaoke search"), source) { source = it }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("${chosen.size} selected", style = MaterialTheme.typography.labelLarge)
                if (songs.any { it.id !in existing && !it.isUnavailable }) TextButton(onClick = {
                    songs.filter { it.id !in existing && !it.isUnavailable }.forEach { chosen[it.id] = it }
                }) { Text("Select all") }
            }
            LazyColumn(Modifier.weight(1f, fill = false)) {
                if (songs.isEmpty()) item {
                    Text(when {
                        remote?.failed == true -> "Karaoke search is unavailable. Try your local library."
                        source == "Karaoke search" && query.isBlank() -> "Enter a song title or artist."
                        source == "Karaoke search" && remote == null -> "Searching…"
                        else -> "No matching songs."
                    }, Modifier.padding(vertical = 10.dp))
                }
                items(songs, key = SongItem::id) { song ->
                    BookPickerRow(song, song.id in chosen || song.id in existing, song.id in existing || song.isUnavailable) {
                        if (song.id in chosen) chosen.remove(song.id) else chosen[song.id] = song
                    }
                }
            }
            Button(onClick = { onAdd(chosen.values.toList()) }, enabled = chosen.isNotEmpty(),
                modifier = Modifier.align(Alignment.End).padding(vertical = 8.dp)) { Text("Add selected songs") }
        }
    }
}

@Composable
private fun BookPickerRow(song: SongItem, checked: Boolean, disabled: Boolean, onToggle: () -> Unit) {
    ListItem(
        modifier = Modifier.clickable(enabled = !disabled, onClick = onToggle),
        leadingContent = { KaraokeArtwork(song, Modifier.size(40.dp)) },
        supportingContent = { Text(if (disabled && !song.isUnavailable) "Already added" else karaokeDisplay(song).artist) },
        trailingContent = { Checkbox(checked, onCheckedChange = null, enabled = !disabled) },
    ) { Text(karaokeDisplay(song).title, maxLines = 2, overflow = TextOverflow.Ellipsis) }
}

@Composable
internal fun BookCollectionEditor(
    collection: KaraokeCollection?, library: List<SongItem>, singer: KaraokeSinger, downloaded: List<SongItem>, queued: List<SongItem>,
    dismiss: () -> Unit, onSave: (KaraokeCollection) -> Unit,
) {
    val newId = rememberSaveable { UUID.randomUUID().toString() }
    val original = remember(collection?.id, newId) { collection ?: KaraokeCollection(newId, "") }
    var name by rememberSaveable(original.id) { mutableStateOf(original.name) }
    var description by rememberSaveable(original.id) { mutableStateOf(original.description) }
    var pinned by rememberSaveable(original.id) { mutableStateOf(original.pinned) }
    var autoDownload by rememberSaveable(original.id) { mutableStateOf(original.autoDownload) }
    var coverType by rememberSaveable(original.id) { mutableStateOf(original.cover.type) }
    var coverUrl by rememberSaveable(original.id) { mutableStateOf(original.cover.reference) }
    var accent by rememberSaveable(original.id) { mutableStateOf(original.cover.accent) }
    var imageAnchor by rememberSaveable(original.id) { mutableStateOf("Center") }
    var songs by remember(original.id) { mutableStateOf(original.songs) }
    var choosingCover by rememberSaveable { mutableStateOf(false) }
    var choosingSong by rememberSaveable { mutableStateOf(false) }
    var addSongs by rememberSaveable { mutableStateOf(false) }
    var confirmCancel by rememberSaveable { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            coverType = CollectionCoverType.PHOTO
            coverUrl = uri.toString()
            imageAnchor = "Center"
        }
    }
    val draft = original.copy(name = name.trim(), description = description.trim(), cover = CollectionCover(coverType, coverUrl, accent),
        songs = songs, pinned = pinned, autoDownload = autoDownload)
    val duplicateName = singer.collections.any { it.id != original.id && it.name.equals(draft.name, ignoreCase = true) }
    fun close() { if (draft != original) confirmCancel = true else dismiss() }
    if (choosingCover) {
        val covers = CollectionCoverType.entries.filter { it != CollectionCoverType.SONG || library.any { song -> !song.thumbnail.isNullOrBlank() } }
        BookOptionSheet("Change cover", covers.map { it.label }, coverType.label, { choosingCover = false }) { label ->
            when (val type = covers.first { it.label == label }) {
                CollectionCoverType.PHOTO -> picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                CollectionCoverType.SONG -> choosingSong = true
                else -> { coverType = type; coverUrl = null }
            }
            choosingCover = false
        }
    } else if (choosingSong) {
        AdaptiveModalBottomSheet(onDismissRequest = { choosingSong = false }) {
            LazyColumn {
                item { BookSheetTitle("Choose song artwork") }
                items(library.filter { !it.thumbnail.isNullOrBlank() }.distinctBy(SongItem::thumbnail), key = SongItem::id) { song ->
                    BookPickerRow(song, coverUrl == song.thumbnail, false) {
                        coverType = CollectionCoverType.SONG
                        coverUrl = song.thumbnail
                        choosingSong = false
                    }
                }
            }
        }
    } else if (addSongs) {
        BookSongPicker(songs.mapTo(mutableSetOf(), SongItem::id), singer, downloaded, queued, { addSongs = false }) {
            songs = draft.withAddedSongs(it, System.currentTimeMillis()).songs
            addSongs = false
        }
    } else {
        AdaptiveModalBottomSheet(
            onDismissRequest = { if (!saving) close() },
            sheetState = rememberModalSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded)),
        ) {
            LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    Text(if (collection == null) "Create collection" else "Edit collection", style = MaterialTheme.typography.headlineSmall)
                    CollectionCoverArtwork(draft, Modifier.fillMaxWidth().aspectRatio(1.78f).clip(RoundedCornerShape(16.dp)),
                        photoAlignment = when (imageAnchor) {
                            "Top" -> Alignment.TopCenter
                            "Bottom" -> Alignment.BottomCenter
                            else -> Alignment.Center
                        })
                    TextButton(onClick = { choosingCover = true }) {
                        BookIcon(R.drawable.karaoke_symbol_add_photo_alternate, modifier = Modifier.size(19.dp))
                        Text("Change cover", Modifier.padding(start = 5.dp))
                    }
                    if (coverType == CollectionCoverType.PHOTO && coverUrl?.startsWith("content:") == true) {
                        Text("Crop position", style = MaterialTheme.typography.labelLarge)
                        KaraokeFilterChips(listOf("Top", "Center", "Bottom"), imageAnchor) { imageAnchor = it }
                    }
                }
                item {
                    OutlinedTextField(name, { name = it.take(100) }, Modifier.fillMaxWidth(), label = { Text("Collection name") },
                        placeholder = { Text("Give your collection a name") }, singleLine = true, isError = duplicateName)
                    if (duplicateName) Text("A collection with this name already exists.", color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall)
                }
                item { OutlinedTextField(description, { description = it.take(280) }, Modifier.fillMaxWidth(),
                    label = { Text("Description (optional)") }, maxLines = 3) }
                item {
                    Text("Cover accent", style = MaterialTheme.typography.titleSmall)
                    KaraokeFilterChips(CollectionAccent.entries.map { it.label }, accent.label) { label ->
                        accent = CollectionAccent.entries.first { it.label == label }
                    }
                    TextButton(onClick = { addSongs = true }) { Text("Add songs · ${queueSongCount(songs.size)}") }
                    BookEditorSwitch("Pin collection", pinned) { pinned = it }
                    BookEditorSwitch("Automatically download new songs on unmetered networks", autoDownload) { autoDownload = it }
                }
                item {
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { close() }, enabled = !saving) { Text("Cancel") }
                        Button(enabled = !saving && name.isNotBlank() && !duplicateName, onClick = {
                            saving = true
                            scope.launch {
                                val now = System.currentTimeMillis()
                                val url = draft.cover.reference
                                val local = if (draft.cover.type == CollectionCoverType.PHOTO && url?.startsWith("content:") == true) {
                                    copyCollectionPhoto(context, url, imageAnchor)
                                } else url
                                saving = false
                                if (url != null && local == null) {
                                    error = "The cover could not be read. Choose another image."
                                } else {
                                    onSave(draft.copy(cover = draft.cover.copy(reference = local),
                                        createdAt = original.createdAt.takeIf { it > 0 } ?: now, updatedAt = now))
                                }
                            }
                        }) { Text(if (saving) "Saving…" else if (collection == null) "Create" else "Save changes") }
                    }
                }
            }
        }
    }
    if (confirmCancel) QueueConfirmation("Discard changes?", "Your unsaved edits will be lost.", "Discard", { confirmCancel = false }, dismiss)
}

private suspend fun copyCollectionPhoto(context: Context, source: String, anchor: String): String? = withContext(Dispatchers.IO) {
    val folder = File(context.filesDir, "karaoke-collection-covers")
    if (!folder.isDirectory && !folder.mkdirs()) return@withContext null
    val target = File(folder, "${UUID.randomUUID()}.jpg")
    var success = false
    try {
        val resolver = context.contentResolver
        val uri = source.toUri()
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 1800) sample *= 2
        val bitmap = if (Build.VERSION.SDK_INT >= 28) {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { decoder, _, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.setTargetSampleSize(sample)
            }
        } else resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return@withContext null
        val width = minOf(bitmap.width, (bitmap.height * 16 / 9).coerceAtLeast(1))
        val height = minOf(bitmap.height, (width * 9 / 16).coerceAtLeast(1))
        val top = when (anchor) {
            "Top" -> 0
            "Bottom" -> bitmap.height - height
            else -> (bitmap.height - height) / 2
        }
        val cropped = Bitmap.createBitmap(bitmap, (bitmap.width - width) / 2, top, width, height)
        try {
            success = target.outputStream().use { cropped.compress(Bitmap.CompressFormat.JPEG, 90, it) }
            if (success) target.toUri().toString() else null
        } finally {
            if (cropped !== bitmap) cropped.recycle()
            bitmap.recycle()
        }
    } catch (_: java.io.IOException) {
        null
    } catch (_: SecurityException) {
        null
    } finally {
        if (!success) target.delete()
    }
}

@Composable
private fun BookEditorSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(checked, onCheckedChange = onChange)
    }
}

@Composable
internal fun BookSheetTitle(text: String) {
    Text(text, Modifier.padding(horizontal = 15.dp, vertical = 8.dp), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
}

@Composable
internal fun BookAction(label: String, icon: Int, destructive: Boolean = false, onClick: () -> Unit) {
    val color = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    ListItem(modifier = Modifier.clickable(role = Role.Button, onClick = onClick),
        leadingContent = { BookIcon(icon, tint = color, modifier = Modifier.size(22.dp)) }) {
        Text(label, color = color)
    }
}
