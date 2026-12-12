@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.luctify.android.ui.screens

import android.text.format.Formatter
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalDensity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.luctify.android.R
import com.luctify.android.playback.KaraokeVideoTransfer
import com.luctify.shared.model.SongItem
import com.luctify.shared.model.isLive
import com.luctify.shared.ui.components.images.AsyncImage
import com.luctify.shared.ui.haptics.HapticEvent
import com.luctify.shared.ui.haptics.rememberMetrolistHaptics
import com.luctify.shared.utils.formatDuration
import com.luctify.shared.youtube.playback.PlaybackNetworkStateStore
import kotlinx.coroutines.launch
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

private enum class BookSongSort(val label: String) {
    CUSTOM("Custom order"), FAVORITED("Recently favorited"), RECENT_DOWNLOAD("Recently downloaded"),
    PERFORMED("Recently performed"), TITLE("Alphabetical A–Z"), TITLE_DESC("Alphabetical Z–A"),
    ARTIST("Artist"), DURATION("Duration"), SIZE("Largest file"),
}

@Composable
internal fun BookCollectionDetails(
    singer: KaraokeSinger,
    photo: String?,
    shelf: String,
    collection: KaraokeCollection?,
    downloaded: List<SongItem>,
    saved: Set<String>,
    pending: Set<String>,
    transfers: Map<String, KaraokeVideoTransfer>,
    storageBytes: Long,
    downloadSizes: Map<String, Long>,
    library: List<SongItem>,
    guest: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onMenu: () -> Unit,
    onPick: () -> Unit,
    onChangeSongs: (List<SongItem>) -> Unit,
    onAdd: (SongItem) -> Unit,
    onRemoveSongs: (Set<String>) -> Unit,
    onTransfer: ((List<SongItem>, Boolean) -> Unit)?,
    onRemoveMedia: (Set<String>) -> Unit,
    actions: KaraokeBookActions,
) {
    val favorites = shelf == SONGBOOK_FAVORITES
    val offline = shelf == SONGBOOK_DOWNLOADED
    val title = collection?.name ?: if (favorites) "Favorites" else "Downloaded"
    val songs = collection?.songs ?: if (favorites) singer.favorites else downloaded
    val playable = remember(songs) { songs.filterNot(SongItem::isUnavailable) }
    val available = songs.collectionAvailability(saved, pending)
    val startedTransfers = transfers.values.filter { it.failure == null }
    val failedTransfers = transfers.values.filter { it.failure != null }
    val favoriteIds = remember(singer.favorites) { singer.favorites.mapTo(mutableSetOf(), SongItem::id) }
    var search by rememberSaveable { mutableStateOf("") }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var savedSearchIndex by rememberSaveable { mutableIntStateOf(0) }
    var savedSearchOffset by rememberSaveable { mutableIntStateOf(0) }
    val searchFocus = remember { FocusRequester() }
    val scope = rememberCoroutineScope()
    var localSort by rememberSaveable { mutableStateOf(if (offline) BookSongSort.RECENT_DOWNLOAD else BookSongSort.CUSTOM) }
    val sort = if (favorites) BookSongSort.entries.firstOrNull { it.label == singer.favoriteSort } ?: BookSongSort.FAVORITED
        else localSort
    var sortOpen by rememberSaveable { mutableStateOf(false) }
    var chosenFilter by rememberSaveable { mutableStateOf("") }
    var manage by rememberSaveable { mutableStateOf(false) }
    var selection by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var confirmRemove by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var songMenuId by rememberSaveable { mutableStateOf<String?>(null) }
    var contextMenu by rememberSaveable { mutableStateOf(false) }
    val list = rememberLazyListState()
    val haptics = rememberMetrolistHaptics()
    val filters = when {
        favorites -> listOf("All", "Offline", "Duets")
        offline -> listOf("Ready", "In progress", "Failed")
        songs.size > 5 -> listOf("All", "Downloaded", "Favorites", "Duets", "Not downloaded")
        else -> emptyList()
    }
    val filter = chosenFilter.takeIf { it in filters } ?: filters.firstOrNull().orEmpty()
    val rows = remember(songs, transfers, search, sort, filter, saved, favoriteIds, downloadSizes, singer.history) {
        val selected = when (filter) {
            "In progress" -> startedTransfers.map { it.song }
            "Failed" -> failedTransfers.map { it.song }
            "Offline", "Downloaded" -> songs.filter { it.id in saved }
            "Not downloaded" -> songs.filterNot { it.id in saved }
            "Favorites" -> songs.filter { it.id in favoriteIds }
            "Duets" -> songs.filter { it.karaokeTurn?.partnerId != null || it.title.contains(Regex("""\bduet\b""", RegexOption.IGNORE_CASE)) }
            else -> songs
        }.filter { if (collection == null) it.matchesKaraokeSearch(search) else it.matchesSongbook(search) }.distinctBy(SongItem::id)
        when (sort) {
            BookSongSort.CUSTOM, BookSongSort.FAVORITED, BookSongSort.RECENT_DOWNLOAD -> selected
            BookSongSort.TITLE -> selected.sortedBy { karaokeDisplay(it).title.lowercase() }
            BookSongSort.TITLE_DESC -> selected.sortedByDescending { karaokeDisplay(it).title.lowercase() }
            BookSongSort.ARTIST -> selected.sortedBy { karaokeDisplay(it).artist.lowercase() }
            BookSongSort.DURATION -> selected.sortedBy { it.duration ?: Long.MAX_VALUE }
            BookSongSort.SIZE -> selected.sortedByDescending { downloadSizes[it.id] ?: 0L }
            BookSongSort.PERFORMED -> {
                val order = singer.history.mapIndexed { index, song -> song.id to index }.toMap()
                selected.sortedBy { order[it.id] ?: Int.MAX_VALUE }
            }
        }
    }
    val reordering = collection != null && sort == BookSongSort.CUSTOM && search.isBlank() &&
        (filter.isEmpty() || filter == "All") && selection.isEmpty()
    fun move(from: String, to: String) {
        val first = songs.indexOfFirst { it.id == from }
        val second = songs.indexOfFirst { it.id == to }
        if (first >= 0 && second >= 0 && first != second) onChangeSongs(songs.toMutableList().apply { add(second, removeAt(first)) })
    }
    val reorder = rememberReorderableLazyListState(list) { from, to ->
        if (reordering) move((from.key as String).removePrefix("song:"), (to.key as String).removePrefix("song:"))
    }
    val songMenu = (songs + rows).firstOrNull { it.id == songMenuId }
    val selectedSongs = rows.filter { it.id in selection }
    fun toggleSearch() {
        if (searchOpen) {
            searchOpen = false
            search = ""
            if (collection == null) scope.launch { list.requestScrollToItem(savedSearchIndex, savedSearchOffset) }
        } else {
            savedSearchIndex = list.firstVisibleItemIndex
            savedSearchOffset = list.firstVisibleItemScrollOffset
            searchOpen = true
            if (collection == null) list.requestScrollToItem(0)
        }
    }
    BackHandler(selection.isNotEmpty() || searchOpen) {
        if (selection.isNotEmpty()) selection = arrayListOf()
        else toggleSearch()
    }
    val context = LocalContext.current
    val sortOptions = BookSongSort.entries.filter { option ->
        when (option) {
            BookSongSort.FAVORITED -> favorites
            BookSongSort.CUSTOM -> collection != null
            BookSongSort.PERFORMED -> favorites && songs.any { song -> singer.history.any { it.id == song.id } }
            BookSongSort.RECENT_DOWNLOAD -> offline
            BookSongSort.SIZE -> offline && downloadSizes.isNotEmpty()
            BookSongSort.DURATION -> songs.any { (it.duration ?: 0) > 0 }
            BookSongSort.TITLE_DESC -> collection == null
            else -> true
        }
    }
    val favoriteFailures = failedTransfers.filter { it.song.id in favoriteIds && it.song.id !in saved }
    fun select(song: SongItem) {
        selection = ArrayList(if (song.id in selection) selection - song.id else selection + song.id)
    }
    val hero: @Composable () -> Unit = {
        BookCollectionHero(title, singer, photo, collection, favorites, offline, playable, guest, actions)
        Box(Modifier.padding(top = 9.dp, bottom = 5.dp)) {
            if (offline) BookStatusStrip(
                "${Formatter.formatFileSize(context, storageBytes)} on device",
                "Manage", null, R.drawable.karaoke_symbol_storage, onAction = { manage = true },
            )
            else if (available.total > 0) BookStatusStrip(
                when {
                    available.pending > 0 -> "Downloading · ${available.saved} of ${available.total} saved"
                    favorites && favoriteFailures.isNotEmpty() -> "${favoriteFailures.size} download${if (favoriteFailures.size == 1) "" else "s"} failed"
                    available.offline -> if (favorites) "All songs available offline" else "Available offline"
                    else -> "${available.saved} of ${available.total} ${if (favorites) "offline" else "downloaded"}"
                },
                when {
                    favorites && favoriteFailures.isNotEmpty() && available.pending == 0 -> "Retry failed"
                    available.offline -> "Manage"
                    available.remaining.isEmpty() -> null
                    available.saved == 0 -> "Download all"
                    favorites -> "Download rest"
                    else -> "Download remaining"
                },
                available.saved.toFloat() / available.total, R.drawable.karaoke_symbol_offline_pin,
                onAction = {
                    if (available.offline) manage = true
                    else if (favorites && favoriteFailures.isNotEmpty() && available.pending == 0) actions.download(favoriteFailures.map { it.song })
                    else actions.download(available.remaining)
                },
            )
        }
    }
    val content: LazyListScope.() -> Unit = {
        if (searchOpen && collection != null) item("search") { BookSearchField(search, "Search $title") { search = it } }
        if (filters.isNotEmpty() && selection.isEmpty()) item("filters") {
            if (collection != null) KaraokeFilterChips(filters, filter) { chosenFilter = it }
            else KaraokeShelfChips(filters, filter, mapOf(
                "Offline" to R.drawable.karaoke_symbol_download,
                "Duets" to R.drawable.karaoke_symbol_person_add,
                "In progress" to R.drawable.karaoke_symbol_refresh,
                "Failed" to R.drawable.karaoke_symbol_error,
            )) { chosenFilter = it }
        }
        item("heading") {
            Row(Modifier.fillMaxWidth().heightIn(min = 47.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(when {
                    selection.isNotEmpty() -> "${selection.size} selected"
                    favorites -> "Favorite songs"
                    offline && filter == "Failed" -> "Failed downloads"
                    offline && filter == "In progress" -> "Downloading"
                    offline -> "Available offline"
                    else -> "Songs"
                }, Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                if (selection.isNotEmpty()) {
                    TextButton(onClick = { selection = ArrayList(rows.map(SongItem::id)) }) { Text("Select all") }
                    IconButton(onClick = { selection = arrayListOf() }) { BookIcon(R.drawable.karaoke_symbol_close, "Cancel selection") }
                } else if (collection != null) {
                    FilledTonalButton(onClick = onPick, contentPadding = PaddingValues(horizontal = 11.dp)) {
                        BookIcon(R.drawable.karaoke_symbol_add, modifier = Modifier.size(20.dp))
                        Text("Add songs", Modifier.padding(start = 4.dp))
                    }
                    if (songs.size > 5) IconButton(onClick = { sortOpen = true }) { BookIcon(R.drawable.karaoke_symbol_sort, "Sort songs") }
                } else {
                    IconButton(onClick = { sortOpen = true }) { BookIcon(R.drawable.karaoke_symbol_sort, "Sort songs") }
                }
            }
        }
        if (offline && filter == "Failed" && rows.isNotEmpty()) item("retry-failed") {
            TextButton(onClick = { actions.download(rows) }) { Text("Retry failed") }
        }
        if (selection.isNotEmpty()) item("selection") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = { actions.queue(selectedSongs); selection = arrayListOf() }) { Text("Queue selected") }
                if (!offline) TextButton(onClick = { actions.download(selectedSongs); selection = arrayListOf() }) { Text("Download selected") }
                if (!favorites) TextButton(onClick = {
                    actions.updateSinger { profile -> profile.copy(favorites = (profile.favorites + selectedSongs.map(SongItem::asSongbookVersion)).distinctBy(SongItem::id)) }
                    selection = arrayListOf()
                }) { Text("Add to Favorites") }
                if (offline) TextButton(onClick = { onRemoveMedia(selection.toSet()); selection = arrayListOf() }) { Text("Remove downloads") }
                if (onTransfer != null && selectedSongs.any { !it.isUnavailable }) {
                    TextButton(onClick = { onTransfer(selectedSongs, false); selection = arrayListOf() }) { Text("Add to collection") }
                    TextButton(onClick = { onTransfer(selectedSongs, true); selection = arrayListOf() }) { Text("Move to collection") }
                }
                if (collection != null) TextButton(onClick = { confirmRemove = ArrayList(selection) }) { Text("Remove songs") }
            }
        }
        if (rows.isEmpty()) item("empty") {
            Column(Modifier.fillMaxWidth().padding(vertical = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(when {
                    search.isNotBlank() -> "No matching songs"
                    offline && filter == "In progress" -> "No active downloads"
                    offline && filter == "Failed" -> "No failed downloads"
                    songs.isNotEmpty() -> "No songs match this filter"
                    favorites -> "Your favorite songs will appear here"
                    offline -> "No downloaded karaoke songs"
                    else -> "Your collection is ready"
                }, style = MaterialTheme.typography.titleMedium)
                if (search.isNotBlank()) TextButton(onClick = { search = "" }) { Text("Clear search") }
                else if (songs.isEmpty() && (!offline || filter == "Ready")) TextButton(onClick = if (collection != null) onPick else actions.find) {
                    Text(if (collection != null) "Add songs" else "Find karaoke songs")
                }
            }
        }
        items(rows, key = { "song:${it.id}" }) { song ->
            ReorderableItem(reorder, key = "song:${song.id}", enabled = reordering) {
                Column {
                    val activeTransfer = transfers[song.id]
                    if (offline && filter != "Ready" && activeTransfer != null) {
                        BookTransferRow(activeTransfer, onRetry = { actions.download(listOf(song)) },
                            onDismiss = { actions.dismissFailed(setOf(song.id)) })
                    } else BookSongRow(song, song.id in saved, activeTransfer?.failure == null && song.id in pending,
                        song.id in favoriteIds,
                        onOpen = {
                            if (selection.isNotEmpty()) select(song)
                            else if (guest) actions.queue(listOf(song))
                            else actions.play(listOf(song))
                        },
                        onQueue = { actions.queue(listOf(song)) }, onMenu = { songMenuId = song.id },
                        onDownload = { actions.download(listOf(song)) },
                        onSelect = { if (favorites) songMenuId = song.id else select(song) },
                        longPressLabel = if (favorites) "Song actions" else "Select song",
                        selected = song.id in selection,
                        selectable = selection.isNotEmpty(),
                        handle = if (reordering && songs.size > 4) {
                            Modifier.draggableHandle(onDragStarted = { haptics.perform(HapticEvent.DRAG_START) })
                        } else null,
                        transfer = transfers[song.id]?.failure?.message,
                        showFavorite = favorites,
                        showDownload = !favorites && !offline,
                        showOfflineCheck = offline,
                        onFavorite = { actions.toggleFavorite(song) },
                    )
                    HorizontalDivider(Modifier.padding(start = 9.dp, end = 9.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .54f))
                }
            }
        }
        if (collection != null && collection.songs.isNotEmpty()) item("recommendations") {
            BookRecommendations(singer, collection, library, onAdd)
        }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 9.dp)) {
        val collapsed by remember { derivedStateOf { list.firstVisibleItemIndex > 0 } }
        Row(Modifier.fillMaxWidth().heightIn(min = 50.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { BookIcon(R.drawable.karaoke_symbol_arrow_back, "Back to Songbook") }
            Text(if (collapsed && collection != null) title else "Songbook", Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (collection == null || collapsed || songs.size > 5) {
                IconButton(onClick = ::toggleSearch) {
                    BookIcon(if (searchOpen && collection == null) R.drawable.karaoke_symbol_close else R.drawable.karaoke_symbol_search,
                        if (searchOpen && collection == null) "Close search" else "Search $title")
                }
            }
            if (collection != null) IconButton(onClick = onEdit) { BookIcon(R.drawable.karaoke_symbol_edit, "Edit collection") }
            Box {
                IconButton(onClick = if (collection != null) onMenu else { { contextMenu = true } }) {
                    BookIcon(R.drawable.karaoke_symbol_more_vert, "More options")
                }
                if (collection == null) DropdownMenu(contextMenu, onDismissRequest = { contextMenu = false }) {
                    DropdownMenuItem(text = { Text("Sort songs") }, onClick = { contextMenu = false; sortOpen = true })
                    DropdownMenuItem(text = { Text("Manage downloads") }, onClick = { contextMenu = false; manage = true })
                    if (offline) DropdownMenuItem(text = { Text("Download settings") },
                        onClick = { contextMenu = false; actions.downloadSettings() })
                }
            }
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            val twoPanes = maxWidth >= 670.dp || (maxWidth >= 580.dp && maxHeight < 420.dp)
            val searchField: @Composable () -> Unit = {
                if (searchOpen && collection == null) {
                    LaunchedEffect(Unit) { searchFocus.requestFocus() }
                    BookSearchField(search, if (favorites) "Search favorites" else "Search downloads",
                        Modifier.focusRequester(searchFocus).padding(bottom = 5.dp)) { search = it }
                }
            }
            if (twoPanes) {
                Row(Modifier.widthIn(max = 1192.dp).fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    LazyColumn(Modifier.weight(.43f), contentPadding = PaddingValues(bottom = 12.dp)) { item("hero") { hero() } }
                    Column(Modifier.weight(.57f)) {
                        searchField()
                        LazyColumn(Modifier.weight(1f), state = list, contentPadding = PaddingValues(bottom = 12.dp), content = content)
                    }
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    searchField()
                    LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = list, contentPadding = PaddingValues(bottom = 12.dp)) {
                        if (!searchOpen || collection != null) item("hero") { hero() }
                        content()
                    }
                }
            }
        }
    }
    if (sortOpen) BookOptionSheet("Sort songs", sortOptions.map { it.label }, sort.label, { sortOpen = false }) { label ->
        if (favorites) actions.updateSinger { it.copy(favoriteSort = label) }
        else localSort = sortOptions.first { it.label == label }
        sortOpen = false
    }
    if (manage) BookDownloadsSheet(downloaded.filter { current -> offline || songs.any { it.id == current.id } },
        transfers.filterKeys { id -> offline || songs.any { it.id == id } }, downloadSizes,
        { manage = false }, { manage = false; onRemoveMedia(it) }, actions.download, actions.dismissFailed,
        onSettings = { manage = false; actions.downloadSettings() })
    songMenu?.let { song ->
        val index = songs.indexOfFirst { it.id == song.id }
        BookSongActionsSheet(song, song.id in saved, song.id in favoriteIds, guest, { songMenuId = null },
            onPlay = { songMenuId = null; actions.play(listOf(song)) },
            onQueue = { songMenuId = null; actions.queue(listOf(song)) },
            onFavorite = { songMenuId = null; actions.toggleFavorite(song) },
            onSave = { songMenuId = null; actions.saveSong(song) },
            onDownload = { songMenuId = null; actions.download(listOf(song)) },
            onRemoveDownload = { songMenuId = null; onRemoveMedia(setOf(song.id)) },
            onRemoveSong = if (collection != null) {{ songMenuId = null; confirmRemove = arrayListOf(song.id) }} else null,
            onMoveUp = if (reordering && index > 0) {{ move(song.id, songs[index - 1].id); songMenuId = null }} else null,
            onMoveDown = if (reordering && index >= 0 && index < songs.lastIndex) {{ move(song.id, songs[index + 1].id); songMenuId = null }} else null,
            onPlayNext = { songMenuId = null; actions.playNext(song) },
        )
    }
    if (confirmRemove.isNotEmpty()) QueueConfirmation("Remove selected songs?",
        "They will be removed from this collection. Favorites and downloaded files will remain.", "Remove",
        { confirmRemove = arrayListOf() }) {
        onRemoveSongs(confirmRemove.toSet())
        confirmRemove = arrayListOf()
        selection = arrayListOf()
    }
}

@Composable
private fun BookCollectionHero(
    title: String,
    singer: KaraokeSinger,
    photo: String?,
    collection: KaraokeCollection?,
    favorites: Boolean,
    offline: Boolean,
    songs: List<SongItem>,
    guest: Boolean,
    actions: KaraokeBookActions,
) {
    val colors = MaterialTheme.colorScheme
    val dark = colors.surface.luminance() < .5f
    val contextual = favorites || offline
    val scrim = when {
        favorites -> Color(0xFF260411)
        offline -> Color(0xFF031E17)
        dark -> colors.surfaceContainerLowest
        else -> colors.inverseSurface
    }
    val foreground = if (contextual) Color.White else if (dark) colors.onSurface else colors.inverseOnSurface
    val sectionArt = if (favorites) R.drawable.karaoke_book_favorite_hero else R.drawable.karaoke_book_download_hero
    BoxWithConstraints(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(scrim)) {
        val width = maxWidth
        Box(Modifier.matchParentSize()) {
            if (contextual) {
                Image(painterResource(if (favorites) R.drawable.karaoke_book_favorite_wave else R.drawable.karaoke_book_download_wave),
                    null, Modifier.matchParentSize(), contentScale = ContentScale.FillBounds)
                Image(painterResource(sectionArt), null,
                    Modifier.align(Alignment.CenterEnd).width(width * .55f).fillMaxHeight()
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            drawRect(Brush.horizontalGradient(0f to Color.Transparent, .34f to Color.White),
                                blendMode = BlendMode.DstIn)
                        },
                    contentScale = ContentScale.Crop, alignment = Alignment.Center)
            }
            else if (collection != null) {
                val useStage = collectionPreset(collection) == R.drawable.karaoke_book_stage &&
                    (collection.cover.type == CollectionCoverType.STAGE ||
                        collection.cover.type == CollectionCoverType.AUTO && collection.songs.none { !it.thumbnail.isNullOrBlank() })
                CollectionCoverArtwork(collection,
                    if (useStage) Modifier.align(Alignment.CenterEnd).width(width * .52f).fillMaxHeight()
                    else Modifier.matchParentSize(), hero = true)
            }
            Box(Modifier.matchParentSize().background(if (contextual) Brush.horizontalGradient(
                0f to scrim.copy(alpha = .91f), .46f to scrim.copy(alpha = .52f), .71f to Color.Transparent,
            ) else Brush.horizontalGradient(
                0f to scrim, .50f to scrim, .72f to scrim.copy(alpha = .49f), 1f to Color.Transparent,
            )))
        }
        Column(Modifier.fillMaxWidth().heightIn(min = if (contextual) 147.dp else 176.dp).padding(horizontal = 15.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.Bottom) {
            Text(title, Modifier.fillMaxWidth(.83f), color = foreground,
                style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, maxLines = 3, overflow = TextOverflow.Ellipsis)
            Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                KaraokeSingerAvatar(singer.name, singer.profilePhoto(photo), 27.dp)
                Text("${singer.name} · ${queueSongCount(collection?.songs?.size ?: songs.size)}", color = foreground,
                    style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (!collection?.description.isNullOrBlank()) Text(collection?.description.orEmpty(), Modifier.padding(top = 3.dp).fillMaxWidth(.75f),
                style = MaterialTheme.typography.bodySmall, color = foreground, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (collection != null && songs.isNotEmpty() && songs.size > 3 && songs.all { (it.duration ?: 0) > 0 }) {
                Text(formatDuration(songs.sumOf { it.duration ?: 0 } * 1000), color = foreground, style = MaterialTheme.typography.bodySmall)
            }
            FlowRow(Modifier.padding(top = 11.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                if (!guest) Button(onClick = { actions.playCollection(songs, false) }, enabled = songs.isNotEmpty(), modifier = Modifier.heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 15.dp)) {
                    BookIcon(R.drawable.karaoke_symbol_mic_external_on_filled, modifier = Modifier.size(20.dp))
                    Text("Sing all", Modifier.padding(start = 6.dp))
                }
                OutlinedButton(onClick = { actions.queue(songs) }, enabled = songs.isNotEmpty(), modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (contextual) colors.secondaryContainer.copy(alpha = .91f) else Color.Transparent,
                        contentColor = if (contextual) colors.onSecondaryContainer else foreground,
                        disabledContentColor = foreground.copy(alpha = .55f),
                    ),
                    contentPadding = PaddingValues(horizontal = 15.dp)) {
                    BookIcon(R.drawable.karaoke_symbol_playlist_add, modifier = Modifier.size(20.dp))
                    Text("Queue all", Modifier.padding(start = 6.dp))
                }
            }
        }
    }
}

@Composable
private fun BookStatusStrip(label: String, action: String?, progress: Float?, icon: Int, onAction: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(19.dp)
    Surface(color = colors.secondaryContainer, contentColor = colors.onSecondaryContainer, shape = shape,
        modifier = Modifier.border(1.dp, colors.outlineVariant, shape)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 46.dp).padding(start = 12.dp, end = 5.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (progress != null && progress < 1f) CircularProgressIndicator(progress = { progress }, modifier = Modifier.size(24.dp),
                color = colors.primary, strokeWidth = 3.dp, trackColor = colors.onSecondaryContainer.copy(alpha = .25f))
            else BookIcon(icon, modifier = Modifier.size(22.dp))
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            if (action != null) {
                VerticalDivider(Modifier.height(18.dp), color = colors.onSecondaryContainer.copy(alpha = .4f))
                TextButton(onClick = onAction, contentPadding = PaddingValues(horizontal = 6.dp)) { Text(action) }
            }
        }
    }
}

@Composable
internal fun KaraokeShelfChips(labels: List<String>, selected: String, icons: Map<String, Int>, onSelect: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val fontScale = LocalDensity.current.fontScale
    val chip: @Composable (String, Modifier, Boolean) -> Unit = { label, modifier, expand ->
        val checked = label == selected
        val icon = icons[label]?.takeIf { !checked }
        val shape = CircleShape
        Box(modifier.heightIn(min = 48.dp).clip(shape).selectable(checked, role = Role.RadioButton,
            onClick = { onSelect(label) }), contentAlignment = Alignment.Center) {
            Surface(modifier = if (expand) Modifier.fillMaxWidth() else Modifier.widthIn(min = 77.dp),
                shape = shape, color = if (checked) colors.primary else colors.secondaryContainer,
                contentColor = if (checked) colors.onPrimary else colors.onSecondaryContainer,
                border = if (checked) null else androidx.compose.foundation.BorderStroke(1.dp, colors.outlineVariant)) {
                Row(Modifier.heightIn(min = 36.dp).padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically) {
                    if (icon != null) BookIcon(icon, modifier = Modifier.size(18.dp))
                    Text(label, style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (checked) FontWeight.Bold else FontWeight.Normal)
                }
            }
        }
    }
    BoxWithConstraints(Modifier.fillMaxWidth().selectableGroup().padding(top = 2.dp)) {
        val spaceChips = maxWidth in 316.dp..560.dp && fontScale <= 1.15f && labels.size == 3
        if (spaceChips) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                labels.forEach { label -> chip(label, Modifier.weight(if (label in icons) 1.15f else .9f), true) }
            }
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) { items(labels) { chip(it, Modifier, false) } }
        }
    }
}

@Composable
internal fun BookSongRow(
    song: SongItem,
    downloaded: Boolean,
    pending: Boolean,
    favorite: Boolean,
    onOpen: () -> Unit,
    onQueue: () -> Unit,
    onMenu: () -> Unit,
    onDownload: () -> Unit,
    onSelect: (() -> Unit)? = null,
    selected: Boolean = false,
    selectable: Boolean = false,
    handle: Modifier? = null,
    transfer: String? = null,
    showFavorite: Boolean = false,
    showDownload: Boolean = false,
    showOfflineCheck: Boolean = false,
    onFavorite: () -> Unit = {},
    longPressLabel: String = "Select song",
    titleOverride: String? = null,
    subtitleOverride: String? = null,
    compact: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val credits = remember(song) { karaokeDisplay(song) }
    val shape = RoundedCornerShape(13.dp)
    val title = titleOverride ?: credits.title
    val subtitle = subtitleOverride ?: credits.artist
    Row(Modifier.fillMaxWidth().heightIn(min = if (compact) 54.dp else 68.dp).clip(shape)
        .background(if (selected) colors.primaryContainer else Color.Transparent)
        .combinedClickable(onClick = onOpen, onLongClickLabel = longPressLabel, onLongClick = onSelect)
        .padding(start = 6.dp, top = if (compact) 3.dp else 6.dp, bottom = if (compact) 3.dp else 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (selectable) Checkbox(checked = selected, onCheckedChange = { onSelect?.invoke() })
        KaraokeArtwork(song, if (compact) Modifier.size(width = 53.dp, height = 42.dp) else Modifier.size(width = 66.dp, height = 55.dp), 11.dp)
        Column(Modifier.weight(1f).padding(start = 3.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (subtitle.isNotBlank()) Text(subtitle, style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            when {
                transfer != null -> Text(transfer, style = MaterialTheme.typography.bodySmall, color = colors.error, maxLines = 2)
                pending -> KaraokeDownloadStatus("Downloading", true, false, colors.primary)
                downloaded && showDownload -> KaraokeDownloadStatus("Downloaded", false, true, colors.primary)
                showDownload && !song.isUnavailable && !song.isLive -> TextButton(onClick = onDownload, contentPadding = PaddingValues(0.dp)) {
                    BookIcon(R.drawable.karaoke_symbol_download, modifier = Modifier.size(17.dp))
                    Text("Download", Modifier.padding(start = 4.dp))
                }
            }
        }
        if (!selectable) {
            if (showFavorite) IconButton(onClick = onFavorite) {
                BookIcon(if (favorite) R.drawable.karaoke_symbol_favorite_filled else R.drawable.karaoke_symbol_favorite,
                    if (favorite) "Remove favorite" else "Add favorite",
                    tint = lerp(if (colors.surface.luminance() < .5f) Color(0xFFFF83AD) else Color(0xFFA71A56), colors.tertiary, .20f))
            }
            if (handle != null) Box(handle.size(48.dp), contentAlignment = Alignment.Center) {
                BookIcon(R.drawable.karaoke_symbol_drag_handle, "Reorder ${credits.title}")
            }
            if (downloaded && showOfflineCheck) BookIcon(R.drawable.karaoke_symbol_offline_pin, "Available offline",
                Modifier.size(23.dp),
                tint = lerp(if (colors.surface.luminance() < .5f) Color(0xFF91F1CD) else Color(0xFF006C51), colors.primary, .18f))
            IconButton(onClick = onQueue, enabled = !song.isUnavailable) {
                Surface(shape = CircleShape, color = colors.secondaryContainer, contentColor = colors.onSecondaryContainer) {
                    BookIcon(if (compact) R.drawable.karaoke_symbol_add else R.drawable.karaoke_symbol_playlist_add,
                        "Queue $title", Modifier.padding(8.dp).size(21.dp))
                }
            }
            if (!showFavorite && !compact) IconButton(onClick = onMenu) {
                BookIcon(R.drawable.karaoke_symbol_more_vert, "Options for $title", Modifier.size(21.dp))
            }
        }
    }
}

@Composable
private fun BookRecommendations(singer: KaraokeSinger, collection: KaraokeCollection, library: List<SongItem>, onAdd: (SongItem) -> Unit) {
    val connected by PlaybackNetworkStateStore.state.collectAsStateWithLifecycle()
    val ids = remember(collection.songs) { collection.songs.mapTo(mutableSetOf(), SongItem::id) }
    val artists = remember(collection.songs) {
        collection.songs.map { karaokeDisplay(it).artist }.filter { it.isNotBlank() && !it.contains("karaoke", true) }.distinct()
    }
    val genres = remember(collection.songs, singer.genres) { (collection.songs.mapNotNull(SongItem::genre) + singer.genres).distinct() }
    val targets = (artists + genres).filter(String::isNotBlank)
    var refresh by rememberSaveable(collection.id) { mutableIntStateOf(0) }
    var online by remember(collection.id) { mutableStateOf<List<SongItem>>(emptyList()) }
    var loading by remember(collection.id) { mutableStateOf(false) }
    val query = targets.getOrNull(if (targets.isEmpty()) 0 else refresh % targets.size)
    LaunchedEffect(connected.connected, query, refresh) {
        if (connected.connected && query != null) {
            loading = true
            try {
                online = searchKaraoke("$query karaoke version lyrics").songs.filter { karaokeTitle.containsMatchIn(it.title) }
            } finally {
                loading = false
            }
        } else online = emptyList()
    }
    val compatible = library.filter { karaokeDisplay(it).artist in artists || (it.genre != null && it.genre in genres) }
    val candidates = (compatible + online).filter { it.id !in ids && !it.isUnavailable }.distinctBy(SongItem::id)
    val picks = if (candidates.size > 3) {
        val offset = (refresh * 2) % candidates.size
        (candidates.drop(offset) + candidates.take(offset)).take(6)
    } else candidates
    if (picks.isEmpty() && !loading) return
    Column(Modifier.padding(top = 4.dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 45.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Suggested for this collection", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            IconButton(onClick = { refresh++ }) { BookIcon(R.drawable.karaoke_symbol_refresh, "Refresh suggestions", tint = MaterialTheme.colorScheme.primary) }
        }
        if (loading && picks.isEmpty()) CircularProgressIndicator(Modifier.padding(12.dp).size(25.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(picks, key = SongItem::id) { song ->
                val fallback = painterResource(if (song.id.hashCode() % 2 == 0) R.drawable.karaoke_book_moon else R.drawable.karaoke_book_sunset)
                Box(Modifier.width(182.dp).aspectRatio(1.82f).clip(RoundedCornerShape(15.dp))) {
                    if (song.thumbnail.isNullOrBlank()) Image(fallback, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
                    else AsyncImage(song.thumbnail, Modifier.matchParentSize(), error = fallback)
                    Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = .82f)))))
                    Text(karaokeDisplay(song).title, Modifier.align(Alignment.BottomStart).padding(9.dp), color = Color.White,
                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    IconButton(onClick = { onAdd(song) }, modifier = Modifier.align(Alignment.TopEnd)) {
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) {
                            BookIcon(R.drawable.karaoke_symbol_add, "Add ${karaokeDisplay(song).title}", Modifier.padding(4.dp).size(17.dp))
                        }
                    }
                }
            }
        }
    }
}
