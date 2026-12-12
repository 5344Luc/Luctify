@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.luctify.android.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.luctify.android.R
import com.luctify.android.playback.KaraokeVideoTransfer
import com.luctify.shared.model.SongItem
import com.luctify.shared.model.isLive
import com.luctify.shared.ui.components.images.AsyncImage
import com.luctify.shared.ui.haptics.HapticEvent
import com.luctify.shared.ui.haptics.rememberMetrolistHaptics
import com.luctify.shared.ui.icons.LuctifyIcons
import com.luctify.shared.utils.formatDuration
import com.luctify.shared.youtube.playback.PlaybackNetworkStateStore
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

internal data class KaraokeBookActions(
    val updateSinger: ((KaraokeSinger) -> KaraokeSinger) -> Unit,
    val saveCollection: (KaraokeCollection) -> Unit,
    val addSongs: (KaraokeCollection, List<SongItem>) -> Unit,
    val removeSongs: (KaraokeCollection, Set<String>) -> Unit,
    val deleteCollections: (Set<String>) -> Unit,
    val play: (List<SongItem>) -> Unit,
    val playCollection: (List<SongItem>, Boolean) -> Unit,
    val queue: (List<SongItem>) -> Unit,
    val download: (List<SongItem>) -> Unit,
    val removeDownloads: (Set<String>) -> Unit,
    val dismissFailed: (Set<String>) -> Unit,
    val toggleFavorite: (SongItem) -> Unit,
    val playNext: (SongItem) -> Unit,
    val downloadSettings: () -> Unit,
    val saveSong: (SongItem) -> Unit,
    val find: () -> Unit,
)

@Composable
internal fun KaraokeSongbook(
    singer: KaraokeSinger,
    photo: String?,
    shelf: String?,
    onShelf: (String?) -> Unit,
    downloaded: List<SongItem>,
    pending: Set<String>,
    transfers: Map<String, KaraokeVideoTransfer>,
    storageBytes: Long,
    downloadSizes: Map<String, Long>,
    waitingSongs: List<SongItem>,
    guest: Boolean,
    dashboardState: LazyListState,
    actions: KaraokeBookActions,
) {
    val saved = remember(downloaded) { downloaded.mapTo(mutableSetOf(), SongItem::id) }
    val library = remember(singer.favorites, singer.collections, singer.history, downloaded, waitingSongs) {
        (singer.favorites + downloaded + singer.collections.flatMap { it.songs } + singer.history + waitingSongs)
            .distinctBy(SongItem::id)
    }
    var search by rememberSaveable { mutableStateOf("") }
    var sortSheet by rememberSaveable { mutableStateOf(false) }
    var menuId by rememberSaveable { mutableStateOf<String?>(null) }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var pickingId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedCollections by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var transferSongs by remember { mutableStateOf<Pair<List<SongItem>, Boolean>?>(null) }
    var deleteIds by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var removeMedia by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    val collection = singer.collections.firstOrNull { it.id == shelf }
    val focus = shelf == SONGBOOK_FAVORITES || shelf == SONGBOOK_DOWNLOADED || collection != null
    val currentMenu = singer.collections.firstOrNull { it.id == menuId }
    val haptics = rememberMetrolistHaptics()
    fun updateCollection(id: String, change: (KaraokeCollection) -> KaraokeCollection) =
        actions.updateSinger { singer -> singer.copy(collections = singer.collections.map { if (it.id == id) change(it) else it }) }
    fun selectCollection(id: String) {
        selectedCollections = ArrayList(if (id in selectedCollections) selectedCollections - id else selectedCollections + id)
    }
    fun edit(id: String) { editingId = id; menuId = null }
    fun show(id: String) {
        if (id != SONGBOOK_FAVORITES && id != SONGBOOK_DOWNLOADED) {
            updateCollection(id) { it.copy(openedAt = System.currentTimeMillis()) }
        }
        onShelf(id)
    }

    BackHandler(!focus && selectedCollections.isNotEmpty()) { selectedCollections = arrayListOf() }
    if (focus) {
        key(shelf) {
            BookCollectionDetails(
                singer, photo, shelf.orEmpty(), collection, downloaded, saved, pending, transfers, storageBytes, downloadSizes, library, guest,
                onBack = { onShelf(null) },
                onEdit = { collection?.let { edit(it.id) } },
                onMenu = { collection?.let { menuId = it.id } },
                onPick = { collection?.let { pickingId = it.id } },
                onChangeSongs = { songs -> collection?.let { updateCollection(it.id) { c ->
                    c.copy(songs = songs, updatedAt = System.currentTimeMillis())
                } } },
                onAdd = { song -> collection?.let { actions.addSongs(it, listOf(song)) }; haptics.perform(HapticEvent.CONFIRM) },
                onRemoveSongs = { ids -> collection?.let { actions.removeSongs(it, ids) } },
                onTransfer = if (collection != null && singer.collections.any { it.id != collection.id }) {
                    { songs, move -> transferSongs = songs to move }
                } else null,
                onRemoveMedia = { removeMedia = ArrayList(it) },
                actions = actions,
            )
        }
    } else {
        val collections = remember(singer.collections, singer.collectionSort, search) {
            singer.collections.songbookSorted(singer.collectionSort).filter { it.name.contains(search.trim(), true) }
        }
        val songs = remember(library, search) {
            if (search.isBlank()) emptyList() else library.filter { it.matchesSongbook(search) }
        }
        val reorder = rememberReorderableLazyListState(dashboardState) { from, to ->
            val source = from.key as? String
            val destination = to.key as? String
            if (source != null && destination != null) actions.updateSinger {
                it.copy(collections = it.collections.moveCollection(source, destination))
            }
        }
        BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 14.dp), contentAlignment = Alignment.TopCenter) {
            val columns = if (singer.songbookGrid) (maxWidth.value / 160).toInt().coerceIn(1, 5) else 1
            val draggable = !singer.songbookGrid && singer.collectionSort == CollectionSort.CUSTOM && search.isBlank() && selectedCollections.isEmpty()
            LazyColumn(Modifier.widthIn(max = 1192.dp).fillMaxSize(), state = dashboardState,
                verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 14.dp)) {
                item("title") { BookHomeHeading { edit("") } }
                item("search") { BookSearchField(search, "Search your songbook") { search = it } }
                if (search.isBlank()) item("shortcuts") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BookShortcut("Favorites", singer.favorites.size, R.drawable.karaoke_book_favorite_wave,
                            R.drawable.karaoke_symbol_favorite, Modifier.weight(1f)) { show(SONGBOOK_FAVORITES) }
                        BookShortcut("Downloaded", downloaded.size, R.drawable.karaoke_book_download_wave,
                            R.drawable.karaoke_symbol_download, Modifier.weight(1f)) { show(SONGBOOK_DOWNLOADED) }
                    }
                }
                item("collections-heading") {
                    Row(Modifier.fillMaxWidth().heightIn(min = 49.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(if (selectedCollections.isEmpty()) "My collections" else "${selectedCollections.size} selected",
                            Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        if (selectedCollections.isEmpty()) {
                            IconButton(onClick = { sortSheet = true }) { BookIcon(R.drawable.karaoke_symbol_sort, "Sort collections") }
                            VerticalDivider(Modifier.height(20.dp))
                            IconButton(onClick = { actions.updateSinger { it.copy(songbookGrid = !it.songbookGrid) } }) {
                                BookIcon(if (singer.songbookGrid) R.drawable.karaoke_symbol_grid_view else R.drawable.karaoke_symbol_view_list,
                                    if (singer.songbookGrid) "Switch to list view" else "Switch to grid view", tint = MaterialTheme.colorScheme.primary)
                            }
                        } else {
                            IconButton(onClick = { deleteIds = ArrayList(selectedCollections) }) { BookIcon(R.drawable.karaoke_symbol_delete, "Delete selected collections") }
                            IconButton(onClick = { selectedCollections = arrayListOf() }) { BookIcon(R.drawable.karaoke_symbol_close, "Cancel selection") }
                        }
                    }
                }
                if (collections.isEmpty() && search.isBlank()) item("empty-collections") {
                    Column(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        BookIcon(R.drawable.karaoke_symbol_menu_book, modifier = Modifier.size(34.dp), tint = MaterialTheme.colorScheme.primary)
                        Text("Make your songbook yours", style = MaterialTheme.typography.titleLarge)
                        Text("Create a collection for your favorite karaoke songs.")
                        TextButton(onClick = { edit("") }) { Text("Create collection") }
                    }
                }
                if (singer.songbookGrid) {
                    items(collections.chunked(columns), key = { "grid:" + it.first().id }) { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            row.forEach { entry ->
                                BookCollectionTile(entry, saved, true, entry.id in selectedCollections, Modifier.weight(1f),
                                    onOpen = { if (selectedCollections.isEmpty()) show(entry.id) else selectCollection(entry.id) },
                                    onSelect = { selectCollection(entry.id) }, onMenu = { menuId = entry.id })
                            }
                            repeat(columns - row.size) { Box(Modifier.weight(1f)) }
                        }
                    }
                } else {
                    items(collections, key = KaraokeCollection::id) { entry ->
                        ReorderableItem(reorder, key = entry.id, enabled = draggable) {
                            BookCollectionTile(entry, saved, false, entry.id in selectedCollections, Modifier.fillMaxWidth(),
                                onOpen = { if (selectedCollections.isEmpty()) show(entry.id) else selectCollection(entry.id) },
                                onSelect = { selectCollection(entry.id) }, onMenu = { menuId = entry.id },
                                handle = if (draggable) Modifier.draggableHandle(onDragStarted = { haptics.perform(HapticEvent.DRAG_START) }) else null,
                            )
                        }
                    }
                }
                if (songs.isNotEmpty()) item("song-results") {
                    Text("Songs", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                }
                items(songs, key = { "result:${it.id}" }) { song ->
                    BookSongRow(song, song.id in saved, song.id in pending, song.id in singer.favorites.map(SongItem::id),
                        onOpen = { if (guest) actions.queue(listOf(song)) else actions.play(listOf(song)) },
                        onQueue = { actions.queue(listOf(song)) }, onMenu = { actions.saveSong(song) },
                        onDownload = { actions.download(listOf(song)) })
                }
                if (search.isNotBlank() && collections.isEmpty() && songs.isEmpty()) item("empty-results") {
                    Text("No matching collections or songs.", Modifier.padding(top = 8.dp))
                    TextButton(onClick = { search = "" }) { Text("Clear search") }
                }
            }
        }
    }

    if (sortSheet) BookCollectionSortSheet(singer, { sortSheet = false }) { sort ->
        actions.updateSinger { it.copy(collectionSort = sort, songbookGrid = if (sort == CollectionSort.CUSTOM) false else it.songbookGrid) }
        sortSheet = false
    }
    currentMenu?.let { entry ->
        BookCollectionActionsSheet(entry, saved, guest, { menuId = null },
            play = { shuffle -> menuId = null; actions.playCollection(entry.songs, shuffle) },
            queue = { menuId = null; actions.queue(entry.songs) },
            add = { menuId = null; pickingId = entry.id },
            download = { menuId = null; actions.download(entry.songs.collectionAvailability(saved, pending).remaining) },
            edit = { edit(entry.id) },
            togglePin = { menuId = null; updateCollection(entry.id) { it.copy(pinned = !it.pinned) }; haptics.perform(HapticEvent.CONFIRM) },
            duplicate = {
                menuId = null
                val existing = singer.collections.map { it.name.lowercase() }.toSet()
                val title = generateSequence(1) { it + 1 }.map {
                    if (it == 1) "${entry.name} (Copy)" else "${entry.name} (Copy $it)"
                }.first { it.lowercase() !in existing }
                val now = System.currentTimeMillis()
                actions.saveCollection(entry.copy(id = java.util.UUID.randomUUID().toString(), name = title,
                    pinned = false, createdAt = now, updatedAt = now, openedAt = 0))
            },
            select = { menuId = null; if (focus) onShelf(null); selectedCollections = arrayListOf(entry.id) },
            delete = { menuId = null; deleteIds = arrayListOf(entry.id) })
    }
    editingId?.let { id ->
        val entry = singer.collections.firstOrNull { it.id == id }
        BookCollectionEditor(entry, library, singer, downloaded, waitingSongs, { editingId = null }) { edited ->
            actions.saveCollection(edited)
            editingId = null
            show(edited.id)
        }
    }
    pickingId?.let { id ->
        singer.collections.firstOrNull { it.id == id }?.let { entry ->
            BookSongPicker(entry.songs.mapTo(mutableSetOf(), SongItem::id), singer, downloaded, waitingSongs, { pickingId = null }) {
                actions.addSongs(entry, it)
                pickingId = null
            }
        }
    }
    transferSongs?.let { (songs, move) ->
        val destinations = singer.collections.filterNot { it.id == collection?.id }
        BookOptionSheet(if (move) "Move songs to collection" else "Add songs to collection",
            destinations.map { it.name }, null, { transferSongs = null }) { name ->
            val destination = destinations.firstOrNull { it.name == name }
            if (destination != null && collection != null) {
                val allowed = songs.filterNot(SongItem::isUnavailable)
                actions.addSongs(destination, allowed)
                if (move && allowed.isNotEmpty()) {
                    val ids = allowed.mapTo(mutableSetOf(), SongItem::id)
                    updateCollection(collection.id) { it.copy(songs = it.songs.filterNot { song -> song.id in ids }, updatedAt = System.currentTimeMillis()) }
                }
            }
            transferSongs = null
        }
    }
    if (deleteIds.isNotEmpty()) QueueConfirmation("Delete ${if (deleteIds.size == 1) "collection?" else "${deleteIds.size} collections?"}",
        "Downloaded media, favorites, and playback requests will remain available.", "Delete", { deleteIds = arrayListOf() }) {
        actions.deleteCollections(deleteIds.toSet())
        if (shelf in deleteIds) onShelf(null)
        selectedCollections = arrayListOf()
        deleteIds = arrayListOf()
    }
    if (removeMedia.isNotEmpty()) QueueConfirmation("Remove ${queueSongCount(removeMedia.size)} from this device?",
        "This frees about ${android.text.format.Formatter.formatFileSize(LocalContext.current, removeMedia.sumOf { downloadSizes[it] ?: 0L })}. " +
            "Every singer will need a connection for these songs. Favorites and collections will remain.",
        "Remove downloads", { removeMedia = arrayListOf() }) {
        actions.removeDownloads(removeMedia.toSet())
        removeMedia = arrayListOf()
    }
}

@Composable
private fun BookHomeHeading(onCreate: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val small = maxWidth < 350.dp || LocalDensity.current.fontScale > 1.25f
        Row(Modifier.fillMaxWidth().heightIn(min = 50.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Songbook", Modifier.weight(1f, fill = false), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
                if (!small) KaraokeWaveform(Modifier.size(width = 44.dp, height = 29.dp))
            }
            FilledTonalButton(onClick = onCreate, contentPadding = PaddingValues(horizontal = 12.dp)) {
                BookIcon(R.drawable.karaoke_symbol_add, if (small) "New collection" else null, Modifier.size(21.dp))
                if (!small) Text("New collection", Modifier.padding(start = 4.dp))
            }
        }
    }
}

@Composable
internal fun BookSearchField(value: String, placeholder: String, modifier: Modifier = Modifier, onChange: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    TextField(value = value, onValueChange = onChange, modifier = modifier.fillMaxWidth(),
        placeholder = { Text(placeholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = { BookIcon(R.drawable.karaoke_symbol_search) },
        trailingIcon = if (value.isNotEmpty()) {
            { IconButton(onClick = { onChange("") }) { BookIcon(R.drawable.karaoke_symbol_close, "Clear search") } }
        } else null, singleLine = true, shape = CircleShape,
        colors = TextFieldDefaults.colors(focusedContainerColor = colors.surfaceContainerHigh,
            unfocusedContainerColor = colors.surfaceContainerHigh, focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent))
}

@Composable
private fun BookShortcut(title: String, count: Int, art: Int, icon: Int, modifier: Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(onClick = onClick, modifier = modifier, shape = RoundedCornerShape(17.dp), color = colors.surfaceContainerHigh) {
        Box(Modifier.fillMaxWidth().heightIn(min = 92.dp)) {
            val light = colors.surface.luminance() > .5f
            val shade = if (light) colors.inverseSurface else colors.surfaceContainerLow
            Box(Modifier.matchParentSize()) {
                Image(painterResource(art), null, Modifier.align(Alignment.CenterEnd).fillMaxWidth(.62f).fillMaxHeight(),
                    alignment = Alignment.CenterEnd, contentScale = ContentScale.Crop)
            }
            Box(Modifier.matchParentSize().background(Brush.horizontalGradient(
                listOf(shade, shade.copy(alpha = .87f), Color.Transparent),
            )))
            val foreground = if (light) colors.inverseOnSurface else colors.onSurface
            Column(Modifier.padding(horizontal = 13.dp, vertical = 10.dp).align(Alignment.BottomStart)) {
                BookIcon(icon, modifier = Modifier.size(27.dp), tint = foreground)
                Text(title, style = MaterialTheme.typography.titleMedium, color = foreground, fontWeight = FontWeight.Bold)
                Text(queueSongCount(count), style = MaterialTheme.typography.bodyMedium, color = foreground)
            }
        }
    }
}

@Composable
private fun BookCollectionTile(
    collection: KaraokeCollection,
    saved: Set<String>,
    grid: Boolean,
    selected: Boolean,
    modifier: Modifier,
    onOpen: () -> Unit,
    onSelect: () -> Unit,
    onMenu: () -> Unit,
    handle: Modifier? = null,
) {
    val colors = MaterialTheme.colorScheme
    val availability = collection.songs.collectionAvailability(saved, emptySet())
    val shape = RoundedCornerShape(16.dp)
    val artwork: @Composable (Modifier) -> Unit = { cover ->
        Box(cover.clip(shape)) {
            CollectionCoverArtwork(collection, Modifier.matchParentSize())
            if (collection.pinned || selected) Surface(Modifier.align(Alignment.TopEnd).padding(6.dp),
                shape = CircleShape, color = colors.primary, contentColor = colors.onPrimary) {
                if (selected) Icon(LuctifyIcons.Filled.Check, "Selected", Modifier.padding(4.dp).size(15.dp))
                else BookIcon(R.drawable.karaoke_symbol_push_pin, "Pinned", Modifier.padding(4.dp).size(15.dp))
            }
        }
    }
    val metadata: @Composable (Modifier) -> Unit = { textModifier ->
        Column(textModifier) {
            Text(collection.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                BookIcon(if (availability.offline) R.drawable.karaoke_symbol_offline_pin else R.drawable.karaoke_symbol_download,
                    modifier = Modifier.size(16.dp), tint = colors.onSurfaceVariant)
                Text(if (availability.total == 0) "0 songs" else "${availability.saved} of ${availability.total} downloaded",
                    style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
        }
    }
    val touch = modifier.clip(shape).combinedClickable(onClick = onOpen, onLongClickLabel = "Select collection", onLongClick = onSelect)
    if (grid) {
        Column(touch) {
            artwork(Modifier.fillMaxWidth().aspectRatio(1.59f))
            Row(Modifier.padding(start = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                metadata(Modifier.weight(1f))
                IconButton(onClick = onMenu) { BookIcon(R.drawable.karaoke_symbol_more_vert, "Options for ${collection.name}", Modifier.size(21.dp)) }
            }
        }
    } else {
        Row(touch, horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            artwork(Modifier.size(width = 86.dp, height = 56.dp))
            metadata(Modifier.weight(1f))
            if (handle != null) Box(handle.size(48.dp), contentAlignment = Alignment.Center) {
                BookIcon(R.drawable.karaoke_symbol_drag_handle, "Drag to reorder ${collection.name}")
            }
            IconButton(onClick = onMenu) { BookIcon(R.drawable.karaoke_symbol_more_vert, "Options for ${collection.name}") }
        }
    }
}
