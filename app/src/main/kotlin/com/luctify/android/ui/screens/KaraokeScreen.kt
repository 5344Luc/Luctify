@file:OptIn(ExperimentalLayoutApi::class)

package com.luctify.android.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.luctify.android.playback.KaraokeVideoDownloads
import com.luctify.android.playback.LocalPlayerConnection
import com.luctify.android.playback.PlayerConnection
import com.luctify.shared.listentogether.ListenTogetherManager
import com.luctify.shared.listentogether.ListenTogetherRoomRole
import com.luctify.shared.listentogether.toSongItem
import com.luctify.shared.model.KaraokeTurn
import com.luctify.shared.model.SearchFilter
import com.luctify.shared.model.SongItem
import com.luctify.shared.model.isLive
import com.luctify.shared.playback.MusicQueueEntry
import com.luctify.shared.playback.MusicQueueState
import com.luctify.shared.settings.Settings
import com.luctify.shared.state.GlobalYouTubeRepository
import com.luctify.shared.ui.icons.LuctifyIcons
import com.luctify.shared.ui.icons.SongStatusIcons
import com.luctify.shared.ui.navigation.AdaptiveWidthBreakpoint
import com.luctify.shared.youtube.playback.PlaybackNetworkStateStore
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.encodeToString
import org.koin.compose.koinInject
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

enum class KaraokeTab { SING, SEARCH, QUEUE, SONGBOOK }

private val karaokeCategories =
    linkedMapOf(
        "OPM" to "OPM karaoke minus one lyrics",
        "Bisaya" to "Bisaya Cebuano karaoke lyrics",
        "Ballads" to "ballad karaoke version lyrics",
        "Duets" to "duet karaoke version lyrics",
        "90s/Classics" to "90s classic hits karaoke version lyrics",
        "Trending" to "popular songs karaoke version lyrics",
    )

private val karaokeTitle = Regex("""\b(karaoke|videoke|minus[ -]+one|sing[ -]+along)\b""", RegexOption.IGNORE_CASE)

@Composable
internal fun KaraokeMode(
    activeTab: KaraokeTab,
    onSelectTab: (KaraokeTab) -> Unit,
    width: AdaptiveWidthBreakpoint,
    profileImageUrl: String?,
    defaultSingerName: String,
    onExitKaraoke: () -> Unit,
    roomManager: ListenTogetherManager?,
    onOpenRoom: () -> Unit,
    onOpenPlayer: () -> Unit,
    darkTheme: Boolean,
    showDock: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val settings = Settings.shared
    var books by remember {
        mutableStateOf(loadKaraokeSongbooks(settings.karaokeSongbooks, settings.savedKaraokeSongs, defaultSingerName))
    }
    fun updateBooks(updated: KaraokeSongbooks) {
        settings.karaokeSongbooks = karaokeSongbookJson.encodeToString(updated)
        books = updated
    }
    LaunchedEffect(Unit) {
        if (settings.karaokeSongbooks.isBlank()) updateBooks(books)
    }

    val singer = books.activeSinger
    val roomRole = roomManager?.role?.collectAsStateWithLifecycle()?.value
    val room = roomManager?.roomState?.collectAsStateWithLifecycle()?.value
    val roomUserId = roomManager?.userId?.collectAsStateWithLifecycle()?.value
    val guest = roomRole == ListenTogetherRoomRole.GUEST && room != null
    var showRoom by rememberSaveable { mutableStateOf(false) }
    val connection = LocalPlayerConnection.current
    val queue = connection?.queueState?.collectAsStateWithLifecycle()?.value ?: MusicQueueState()
    val playing = connection?.isPlaying?.collectAsStateWithLifecycle()?.value == true
    val currentSong = connection?.currentSong?.collectAsStateWithLifecycle()?.value
    val currentTurn = queue.entries.getOrNull(queue.currentIndex)?.song?.karaokeTurn
    var startedTurnId by rememberSaveable { mutableStateOf<String?>(null) }
    val currentTurnPlaying = playing && currentTurn != null && currentTurn.id == currentSong?.karaokeTurn?.id
    LaunchedEffect(currentTurn, currentTurnPlaying) {
        val playedSong = currentSong ?: return@LaunchedEffect
        if (currentTurnPlaying && currentTurn != null && currentTurn.id != startedTurnId) {
            startedTurnId = currentTurn.id
            updateBooks(books.updateSinger(currentTurn.singerId) {
                it.copy(history = (listOf(playedSong.asSongbookVersion()) + it.history.filterNot { song -> song.id == playedSong.id }).take(50))
            })
        }
    }
    val upcoming = if (guest && room != null) {
        room.queue.mapIndexed { index, track ->
            val song = track.toSongItem()
            val name = room.users.firstOrNull { it.userId == track.suggestedBy }?.username ?: track.suggestedBy
            MusicQueueEntry(index.toLong(), if (name.isNullOrBlank()) song else {
                song.copy(karaokeTurn = KaraokeTurn("room-preview:$index", track.suggestedBy ?: name, name))
            })
        }
    } else {
        queue.karaokeUpcoming(if (currentTurnPlaying) currentTurn?.id else startedTurnId)
    }
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val videoDownloads: KaraokeVideoDownloads = koinInject()
    val downloaded by videoDownloads.songs.collectAsStateWithLifecycle()
    val downloading by videoDownloads.pendingIds.collectAsStateWithLifecycle()
    val videoIds = downloaded.mapTo(mutableSetOf(), SongItem::id)
    var selectedShelf by rememberSaveable(singer.id) { mutableStateOf<String?>(null) }
    var showKaraokeSettings by rememberSaveable { mutableStateOf(false) }
    var category by rememberSaveable { mutableStateOf(karaokeCategories.keys.first()) }
    var pendingPlayerTurn by remember { mutableStateOf<String?>(null) }
    val playbackError = connection?.loadError?.collectAsStateWithLifecycle()?.value
    LaunchedEffect(currentSong?.karaokeTurn?.id, playing, pendingPlayerTurn, playbackError) {
        if (pendingPlayerTurn != null && currentSong?.karaokeTurn?.id == pendingPlayerTurn) {
            if (playing) {
                pendingPlayerTurn = null
                if (books.preferences.openPlayerAutomatically) onOpenPlayer()
            } else if (playbackError != null) {
                pendingPlayerTurn = null
            }
        }
    }

    var showSingers by rememberSaveable { mutableStateOf(false) }
    var showSingerEditor by rememberSaveable { mutableStateOf(false) }
    var editingSingerId by rememberSaveable { mutableStateOf<String?>(null) }
    val collectionListState = rememberLazyListState()
    var nameDialog by remember { mutableStateOf<KaraokeNameDialog?>(null) }
    var collectionSong by remember { mutableStateOf<SongItem?>(null) }
    var deleteCollection by remember { mutableStateOf<KaraokeCollection?>(null) }
    val compact = width == AdaptiveWidthBreakpoint.COMPACT
    val expanded = width >= AdaptiveWidthBreakpoint.EXPANDED
    BackHandler(activeTab == KaraokeTab.SONGBOOK && selectedShelf != null && !expanded) { selectedShelf = null }

    fun turn(song: SongItem) = song.asSongbookVersion().copy(
        karaokeTurn = KaraokeTurn(UUID.randomUUID().toString(), singer.id, singer.name),
    )

    fun downloadSongs(songs: List<SongItem>) {
        val wanted = songs.filter { !it.isUnavailable && !it.isLive && it.id !in downloading && it.id !in videoIds }
        if (wanted.isEmpty()) return
        videoDownloads.download(wanted, books.preferences.videoQuality.maxHeight) { saved, total, failure ->
            scope.launch {
                val message = when {
                    saved == 0 -> failure?.message ?: "This video is already queued for download."
                    saved < total -> "Downloaded $saved of $total videos. ${failure?.message.orEmpty()}".trim()
                    saved == 1 -> "Video downloaded."
                    else -> "$saved videos downloaded."
                }
                if (failure == null) {
                    snackbar.showSnackbar(message)
                } else {
                    snackbar.currentSnackbarData?.dismiss()
                    withTimeoutOrNull(1_200L) {
                        snackbar.showSnackbar(message, duration = SnackbarDuration.Short, withDismissAction = true)
                    }
                }
            }
        }
    }

    fun singNow(song: SongItem) {
        if (guest || connection == null || song.isUnavailable) return
        val remaining = connection.queueState.value.karaokeUpcoming(startedTurnId).mapNotNull {
            it.song.takeIf { queued -> queued.karaokeTurn != null }
        }
        val selected = turn(song)
        pendingPlayerTurn = selected.karaokeTurn?.id
        connection.playQueue(
            songs = listOf(selected) + remaining,
            queueTitle = "Karaoke",
            finite = true,
            shuffleModeEnabled = false,
            startVideo = true,
            startPlaying = true,
        )
    }

    fun reserve(song: SongItem) {
        if (song.isUnavailable) return
        if (guest) {
            roomManager?.suggestTrack(song)
            return
        }
        if (connection == null) return
        val reserved = turn(song)
        connection.addToQueue(reserved, playNext = false)
        scope.launch {
            val state = withTimeoutOrNull(3_000) {
                connection.queueState.first { queueState ->
                    queueState.entries.any { it.song.karaokeTurn == reserved.karaokeTurn }
                }
            }
            val turns = state?.karaokeUpcoming(startedTurnId).orEmpty()
            val index = turns.indexOfFirst { it.song.karaokeTurn == reserved.karaokeTurn }
            if (index < 0) {
                snackbar.showSnackbar("Couldn’t queue ${song.title}.")
                return@launch
            }
            if (snackbar.showSnackbar(
                    "${singer.name} · Queue position ${index + 1}",
                    actionLabel = "Undo",
                    duration = SnackbarDuration.Short,
                ) == SnackbarResult.ActionPerformed
            ) {
                val entry = connection.queueState.value.karaokeUpcoming(startedTurnId)
                    .firstOrNull { it.song.karaokeTurn == reserved.karaokeTurn }
                entry?.let { connection.removeQueueEntry(it.key) }
            }
        }
    }

    val songRow: KaraokeSongContent = { song, collection, style ->
        KaraokeSongRow(
            song = song,
            style = style,
            favorite = singer.favorites.any { it.id == song.id },
            queued = upcoming.any { it.song.id == song.id && it.song.karaokeTurn?.singerId == singer.id },
            onSing = if (guest) null else { { singNow(song) } },
            onQueue = { reserve(song) },
            onFavorite = { updateBooks(books.updateSinger(singer.id) { it.copy(favorites = it.favorites.toggleSong(song)) }) },
            onCollection = { collectionSong = song },
            downloaded = song.id in videoIds,
            downloading = song.id in downloading,
            onDownload = if (song.isUnavailable || song.isLive || song.id in videoIds) null
            else { { downloadSongs(listOf(song)) } },
            onRemove = collection?.let { selected ->
                {
                    updateBooks(books.updateSinger(singer.id) { profile ->
                        profile.copy(collections = profile.collections.map {
                            if (it.id == selected.id) it.copy(songs = it.songs.filterNot { version -> version.id == song.id }) else it
                        })
                    })
                }
            },
        )
    }
    fun playTurn(entry: MusicQueueEntry) {
        if (guest) return
        val first = upcoming.firstOrNull() ?: return
        if (connection != null && (first.key == entry.key || connection.moveQueueEntry(entry.key, first.key, null))) {
            pendingPlayerTurn = entry.song.karaokeTurn?.id
            connection.selectQueueEntry(entry.key, startPlaying = true)
        }
    }

    val playbackState = connection?.playbackState?.collectAsStateWithLifecycle()?.value
    val nextTurn = upcoming.firstOrNull()
    val roomIsIdle = currentSong == null || playbackState == PlayerConnection.PlaybackState.ENDED
    LaunchedEffect(roomRole, roomIsIdle, nextTurn?.song?.karaokeTurn?.id) {
        if (roomRole == ListenTogetherRoomRole.HOST && roomManager?.isKaraokeRoom == true && roomIsIdle &&
            nextTurn?.song?.karaokeTurn?.singerId?.startsWith("room:") == true
        ) {
            playTurn(nextTurn)
        }
    }

    fun moveTurn(from: MusicQueueEntry, to: MusicQueueEntry) {
        if (guest) return
        val firstPending = upcoming.firstOrNull()?.takeIf { it.key == queue.entries.getOrNull(queue.currentIndex)?.key }
        if (connection?.moveQueueEntry(from.key, to.key, null) == true && firstPending != null) {
            if (to.key == firstPending.key) connection.selectQueueEntry(from.key, startPlaying = false)
            else if (from.key == firstPending.key) connection.selectQueueEntry(to.key, startPlaying = false)
        }
    }

    val avatar = singer.profilePhoto(profileImageUrl)
    val addSongs = { onSelectTab(KaraokeTab.SEARCH) }
    val dock: (@Composable () -> Unit)? =
        if (!guest && showDock && activeTab != KaraokeTab.QUEUE && currentSong != null && connection != null) {
            { KaraokeDock(currentSong, connection, expanded, playing, onOpenPlayer) }
        } else {
            null
        }

    KaraokeTheme(currentSong?.thumbnail, dark = darkTheme) {
        KaraokeScaffold(
            tab = activeTab,
            onSelectTab = onSelectTab,
            compact = compact,
            railAboveDock = !compact && !expanded && activeTab == KaraokeTab.SING,
            queueCount = upcoming.size,
            dock = dock,
            modifier = modifier,
        ) {
            Column(Modifier.fillMaxSize()) {
                KaraokeTitleBar(
                    singer, avatar, singerMenuExpanded = showSingers,
                    onSwitch = { showSingers = !showSingers },
                    members = room?.users.orEmpty(), hasRoom = room != null, localMemberId = roomUserId,
                    onRoom = {
                        onOpenRoom()
                        showRoom = true
                    },
                ) {
                    KaraokeSingerMenu(
                        showSingers, onDismiss = { showSingers = false }, books.singers, singer, profileImageUrl,
                        onSelect = { candidate ->
                            showSingers = false
                            if (candidate.id != singer.id) {
                                selectedShelf = null
                                updateBooks(books.copy(activeSingerId = candidate.id))
                            }
                        },
                        onEdit = { candidate ->
                            showSingers = false
                            editingSingerId = candidate.id
                            showSingerEditor = true
                        },
                        onCreate = {
                            showSingers = false
                            editingSingerId = null
                            showSingerEditor = true
                        },
                        onSettings = {
                            showSingers = false
                            showKaraokeSettings = true
                        },
                    )
                }
                if (activeTab == KaraokeTab.SING) KaraokeCategories(category) { category = it }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when (activeTab) {
                        KaraokeTab.SING -> Row(Modifier.fillMaxSize()) {
                            Box(Modifier.weight(if (expanded) 1.56f else 1f)) {
                                KaraokeSing(
                                    singer = singer,
                                    category = category,
                                    next = upcoming.firstOrNull().takeUnless { expanded },
                                    compact = compact,
                                    onQueue = { onSelectTab(KaraokeTab.QUEUE) },
                                    onGenres = { genres ->
                                        updateBooks(books.updateSinger(singer.id) {
                                            it.copy(genres = genres, genrePromptSeen = true)
                                        })
                                    },
                                    songRow = songRow,
                                )
                            }
                            if (expanded) {
                                Surface(
                                    modifier = Modifier.weight(1f).fillMaxHeight().padding(end = 18.dp, bottom = 8.dp, top = 8.dp),
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                ) {
                                    KaraokeTurns(upcoming, ::playTurn, { connection?.removeQueueEntry(it.key) }, ::moveTurn,
                                        compactPanel = true, editable = !guest)
                                }
                            }
                        }
                        KaraokeTab.SEARCH -> KaraokeSearch(songRow)
                        KaraokeTab.QUEUE -> KaraokeQueue(
                            expanded = expanded,
                            entries = upcoming,
                            editable = !guest,
                            nowPlaying = { modifier, large ->
                                if (guest) KaraokeHostPlayback(room?.currentTrack?.toSongItem(), modifier, isPlaying = room?.isPlaying == true)
                                else KaraokeNowPlaying(currentSong, connection, playing, large, onOpenPlayer, modifier)
                            },
                            onPlay = ::playTurn,
                            onRemove = { connection?.removeQueueEntry(it.key) },
                            onMove = ::moveTurn,
                            onAddSongs = addSongs,
                        )
                        KaraokeTab.SONGBOOK -> KaraokeSongbook(
                            singer = singer,
                            downloaded = downloaded,
                            downloadedIds = videoIds,
                            selectedShelf = selectedShelf,
                            onSelectShelf = { selectedShelf = it },
                            expanded = expanded,
                            listState = collectionListState,
                            downloading = downloading,
                            onDownloadSongs = ::downloadSongs,
                            onCreate = { nameDialog = KaraokeNameDialog("New collection") },
                            onRename = { nameDialog = KaraokeNameDialog("Rename collection", it) },
                            onDelete = { deleteCollection = it },
                            songRow = songRow,
                        )
                    }
                    SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(horizontal = 12.dp))
                }
            }
        }

        if (showRoom && roomManager != null) {
            KaraokeRoomDialog(roomManager, singer.name, avatar, onDismiss = { showRoom = false })
        }

        if (showKaraokeSettings) {
            KaraokeSettingsDialog(
                preferences = books.preferences,
                onUpdate = { updateBooks(books.copy(preferences = it)) },
                onDismiss = { showKaraokeSettings = false },
                onExit = onExitKaraoke,
            )
        }

        if (showSingerEditor) {
            val editing = books.singers.firstOrNull { it.id == editingSingerId }
            KaraokeSingerEditor(editing, profileImageUrl.takeIf { editing?.id == "default" },
                onDismiss = { showSingerEditor = false }, onSave = { updated ->
                    if (editing == null) {
                        selectedShelf = null
                        updateBooks(books.copy(singers = books.singers + updated, activeSingerId = updated.id))
                    } else {
                        updateBooks(books.updateSinger(updated.id) { updated })
                        if (editing.photoUri != updated.photoUri) removeReplacedSingerPhoto(context, editing.photoUri)
                    }
                    showSingerEditor = false
                },
            )
        }

        nameDialog?.let { dialog ->
            KaraokeNameField(dialog, onDismiss = { nameDialog = null }) { name ->
                val id = UUID.randomUUID().toString()
                when {
                    dialog.collection != null -> updateBooks(books.updateSinger(singer.id) { profile ->
                        profile.copy(collections = profile.collections.map {
                            if (it.id == dialog.collection.id) it.copy(name = name) else it
                        })
                    })
                    else -> updateBooks(books.updateSinger(singer.id) {
                        it.copy(collections = it.collections + KaraokeCollection(id, name, listOfNotNull(dialog.song?.asSongbookVersion())))
                    })
                }
                nameDialog = null
            }
        }

        collectionSong?.let { song ->
            AlertDialog(
                onDismissRequest = { collectionSong = null },
                title = { Text("Add to collection") },
                text = {
                    if (singer.collections.isEmpty()) Text("Create a collection to add ${song.title}.")
                    else LazyColumn(Modifier.heightIn(max = 320.dp)) {
                        items(singer.collections, key = KaraokeCollection::id) { collection ->
                            val added = collection.songs.any { it.id == song.id }
                            TextButton(enabled = !added, onClick = {
                                updateBooks(books.updateSinger(singer.id) { profile ->
                                    profile.copy(collections = profile.collections.map {
                                        if (it.id == collection.id) it.copy(songs = it.songs + song.asSongbookVersion()) else it
                                    })
                                })
                                collectionSong = null
                            }) { Text(if (added) "${collection.name} (added)" else collection.name) }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = {
                    collectionSong = null
                    nameDialog = KaraokeNameDialog("New collection", song = song)
                }) { Text("New collection") } },
                dismissButton = { TextButton(onClick = { collectionSong = null }) { Text("Close") } },
            )
        }

        deleteCollection?.let { collection ->
            AlertDialog(
                onDismissRequest = { deleteCollection = null },
                title = { Text("Delete collection?") },
                text = { Text(collection.name) },
                confirmButton = { TextButton(onClick = {
                    updateBooks(books.updateSinger(singer.id) { profile ->
                        profile.copy(collections = profile.collections.filterNot { it.id == collection.id })
                    })
                    if (selectedShelf == collection.id) selectedShelf = null
                    deleteCollection = null
                }) { Text("Delete") } },
                dismissButton = { TextButton(onClick = { deleteCollection = null }) { Text("Cancel") } },
            )
        }
    }
}

private enum class KaraokeSongStyle { FEATURED, FEATURED_COMPACT, RECOMMENDATION, LIST }
private typealias KaraokeSongContent = @Composable (SongItem, KaraokeCollection?, KaraokeSongStyle) -> Unit

private data class KaraokeBrowseResult(val songs: List<SongItem> = emptyList(), val failed: Boolean = false)

private suspend fun searchKaraoke(query: String): KaraokeBrowseResult =
    withTimeoutOrNull(15_000) {
        withContext(Dispatchers.IO) {
            try {
                val page = GlobalYouTubeRepository.instance.searchFiltered(
                    query = query,
                    filter = SearchFilter.VIDEO,
                    recordSearchHistory = false,
                    allowOfflineFallback = false,
                )
                KaraokeBrowseResult(page.items.filterIsInstance<SongItem>().distinctBy(SongItem::id))
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                KaraokeBrowseResult(failed = true)
            }
        }
    } ?: KaraokeBrowseResult(failed = true)

@Composable
private fun KaraokeSing(
    singer: KaraokeSinger,
    category: String,
    next: MusicQueueEntry?,
    compact: Boolean,
    onQueue: () -> Unit,
    onGenres: (Set<String>) -> Unit,
    songRow: KaraokeSongContent,
) {
    val savedGenre = singer.genres.firstOrNull()?.let { if (it == "OPM Videoke") "OPM" else it }
    val network by PlaybackNetworkStateStore.state.collectAsStateWithLifecycle()
    var retry by remember { mutableStateOf(0) }
    var showHistory by rememberSaveable(singer.id) { mutableStateOf(false) }
    var choices by rememberSaveable(singer.id) { mutableStateOf(arrayListOf<String>()) }
    var browsing by remember { mutableStateOf<KaraokeBrowseResult?>(null) }
    val favoriteArtist = singer.favorites.firstOrNull()?.artists?.firstOrNull()?.name?.takeIf {
        it.isNotBlank() && !it.equals("Unknown", ignoreCase = true) && !it.equals("Unknown artist", ignoreCase = true)
    }
    val recommendation = karaokeCategories[savedGenre] ?: favoriteArtist?.let { "$it karaoke version" }
    var recommendations by remember { mutableStateOf<KaraokeBrowseResult?>(null) }
    LaunchedEffect(category, retry, network.connected) {
        browsing = null
        if (network.connected) {
            val result = searchKaraoke(karaokeCategories.getValue(category))
            browsing = if (result.songs.isEmpty() && category == karaokeCategories.keys.first()) {
                val broad = searchKaraoke("karaoke with lyrics")
                if (broad.songs.isNotEmpty()) broad else result.copy(failed = result.failed || broad.failed)
            } else {
                result
            }
        }
    }
    LaunchedEffect(singer.id, recommendation, network.connected) {
        recommendations = null
        if (recommendation != null && network.connected) recommendations = searchKaraoke(recommendation)
    }
    val suggested = recommendations?.songs.orEmpty()
        .filter { song -> singer.favorites.none { it.id == song.id } && singer.history.none { it.id == song.id } }
        .take(2)
    val colors = MaterialTheme.colorScheme

    Column(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 20.dp, top = 8.dp, end = 20.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            if (singer.history.isNotEmpty()) {
                item("history-heading") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        KaraokeHeading("Sing again", Modifier.weight(1f))
                        if (singer.history.size > 1) {
                            TextButton(onClick = { showHistory = !showHistory }) { Text(if (showHistory) "Show less" else "History") }
                        }
                    }
                }
                item("history-feature") {
                    songRow(singer.history.first(), null, if (compact) KaraokeSongStyle.FEATURED_COMPACT else KaraokeSongStyle.FEATURED)
                }
                if (showHistory) {
                    items(singer.history.drop(1), key = { "history-${it.id}" }) { songRow(it, null, KaraokeSongStyle.LIST) }
                }
            }
            if (suggested.isNotEmpty()) {
                item("recommended-heading") {
                    Column(Modifier.padding(top = 6.dp)) {
                        KaraokeHeading("For ${singer.name}")
                        Text(
                            if (savedGenre != null) "Based on your $savedGenre choices" else "Because you saved songs by $favoriteArtist",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
                items(suggested, key = { "recommended-${it.id}" }) { songRow(it, null, KaraokeSongStyle.RECOMMENDATION) }
            }
            val result = browsing
            when {
                !network.connected -> item("offline") { Text("Connect to the internet to browse karaoke videos. Saved videos are in Songbook.") }
                result == null -> item("loading") { KaraokeLoading() }
                result.failed -> item("failed") {
                    Column {
                        Text("Karaoke videos couldn’t load.")
                        TextButton(onClick = { retry++ }) { Text("Retry") }
                    }
                }
                result.songs.isEmpty() -> item("empty") { Text("No karaoke versions found in this category.") }
                else -> items(result.songs, key = { "browse-${it.id}" }) { songRow(it, null, KaraokeSongStyle.LIST) }
            }
            if (!singer.genrePromptSeen) {
                item("genre-prompt") {
                    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Pick your favorite genres", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(karaokeCategories.keys.filterNot { it == "Trending" }) { label ->
                                KaraokeCategoryPill(label, label in choices) {
                                    choices = ArrayList(if (label in choices) choices - label else choices + label)
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { onGenres(emptySet()) }) { Text("Skip") }
                            Button(enabled = choices.isNotEmpty(), onClick = { onGenres(choices.toSet()) }) { Text("Save genres") }
                        }
                    }
                }
            }
        }
        if (next != null) {
            Surface(
                onClick = onQueue,
                shape = RoundedCornerShape(16.dp),
                color = colors.surfaceContainer,
                contentColor = colors.onSurface,
                border = BorderStroke(1.dp, colors.outlineVariant),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).heightIn(min = 62.dp),
            ) {
                Row(
                    Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(LuctifyIcons.AutoMirrored.Filled.List, contentDescription = null)
                    Column(Modifier.weight(1f)) {
                        Text(next.song.karaokeTurn?.let { "Up next · ${it.singerName}" } ?: "Up next",
                            style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(next.song.title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Icon(LuctifyIcons.Outlined.ChevronRight, contentDescription = null)
                }
            }
        }
    }
}

@Composable
private fun KaraokeCategories(category: String, onSelect: (String) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(karaokeCategories.keys.toList()) { label ->
            KaraokeCategoryPill(label, label == category) { onSelect(label) }
        }
    }
}

@Composable
private fun KaraokeCategoryPill(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier.heightIn(min = 48.dp).clip(CircleShape).selectable(selected, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = if (selected) colors.primaryContainer else colors.secondaryContainer,
            contentColor = if (selected) colors.onPrimaryContainer else colors.onSecondaryContainer,
        ) {
            Text(label, Modifier.padding(horizontal = 15.dp, vertical = 9.dp), style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
        }
    }
}

@Composable
private fun KaraokeSearch(songRow: KaraokeSongContent) {
    var query by rememberSaveable { mutableStateOf("") }
    var submitted by rememberSaveable { mutableStateOf("") }
    var attempt by remember { mutableStateOf(0) }
    var result by remember { mutableStateOf<KaraokeBrowseResult?>(null) }
    val keyboard = LocalSoftwareKeyboardController.current
    fun submit() {
        if (query.isBlank()) return
        keyboard?.hide()
        submitted = query.trim()
        attempt++
    }
    LaunchedEffect(submitted, attempt) {
        if (submitted.isNotBlank()) {
            result = null
            val searchTerm = if (karaokeTitle.containsMatchIn(submitted) || submitted.contains("instrumental", true)) submitted else "$submitted karaoke"
            result = searchKaraoke(searchTerm)
        }
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item("search") {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Song or artist") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { submit() }),
                trailingIcon = {
                    IconButton(onClick = ::submit, enabled = query.isNotBlank()) {
                        Icon(LuctifyIcons.Outlined.Search, contentDescription = "Search karaoke")
                    }
                },
            )
        }
        val found = result
        when {
            submitted.isBlank() -> Unit
            found == null -> item("loading") { KaraokeLoading() }
            found.failed -> item("failed") { Text("Search is unavailable. Try again when you’re connected.") }
            found.songs.isEmpty() -> item("empty") { Text("No karaoke versions found.") }
            else -> items(found.songs, key = SongItem::id) { songRow(it, null, KaraokeSongStyle.LIST) }
        }
    }
}

@Composable
private fun KaraokeQueue(
    expanded: Boolean,
    entries: List<MusicQueueEntry>,
    editable: Boolean,
    nowPlaying: @Composable (Modifier, Boolean) -> Unit,
    onPlay: (MusicQueueEntry) -> Unit,
    onRemove: (MusicQueueEntry) -> Unit,
    onMove: (MusicQueueEntry, MusicQueueEntry) -> Unit,
    onAddSongs: () -> Unit,
) {
    if (expanded) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            LazyColumn(
                Modifier.weight(0.93f),
                contentPadding = PaddingValues(top = 10.dp, bottom = 12.dp),
            ) {
                item { nowPlaying(Modifier.fillMaxWidth(), true) }
            }
            Box(Modifier.weight(1.07f)) {
                KaraokeTurns(entries, onPlay, onRemove, onMove, onAddSongs = onAddSongs, editable = editable)
            }
        }
    } else {
        KaraokeTurns(
            entries, onPlay, onRemove, onMove,
            leading = { nowPlaying(Modifier.padding(bottom = 14.dp), false) },
            onAddSongs = onAddSongs,
            editable = editable,
        )
    }
}

@Composable
private fun KaraokeTurns(
    entries: List<MusicQueueEntry>,
    onPlay: (MusicQueueEntry) -> Unit,
    onRemove: (MusicQueueEntry) -> Unit,
    onMove: (MusicQueueEntry, MusicQueueEntry) -> Unit,
    compactPanel: Boolean = false,
    editable: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
    onAddSongs: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val list = rememberLazyListState()
    val reorder = rememberReorderableLazyListState(list) { from, to ->
        val dragged = entries.firstOrNull { it.key == from.key }
        val target = entries.firstOrNull { it.key == to.key }
        if (dragged != null && target != null) onMove(dragged, target)
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        state = list,
        contentPadding = PaddingValues(start = if (compactPanel || leading != null) 12.dp else 0.dp,
            top = 10.dp, end = if (compactPanel || leading != null) 12.dp else 0.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (leading != null) item("now-playing") { leading() }
        item("heading") { KaraokeHeading("Singer turns", Modifier.padding(horizontal = 8.dp, vertical = 2.dp)) }
        if (entries.isEmpty()) item("empty") {
            Text("Use + Queue on a song to reserve a turn.", Modifier.padding(horizontal = 8.dp),
                color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
        itemsIndexed(entries, key = { _, entry -> entry.key }) { index, entry ->
            ReorderableItem(reorder, key = entry.key, enabled = editable) { dragging ->
                var menu by remember { mutableStateOf(false) }
                Surface(
                    shape = RoundedCornerShape(19.dp),
                    color = if (compactPanel) colors.surface else colors.surfaceContainerLow,
                    contentColor = colors.onSurface,
                    border = if (compactPanel) null else BorderStroke(1.dp, colors.outlineVariant),
                    shadowElevation = if (dragging) 4.dp else 0.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        Modifier.padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier.size(34.dp).clip(if (compactPanel) CircleShape else RoundedCornerShape(9.dp))
                                .background(if (compactPanel) colors.primaryContainer else colors.secondaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                (index + 1).toString(),
                                color = if (compactPanel) colors.onPrimaryContainer else colors.onSecondaryContainer,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        if (!compactPanel) KaraokeArtwork(entry.song, Modifier.size(54.dp), 10.dp)
                        Column(Modifier.weight(1f)) {
                            Text(entry.song.karaokeTurn?.singerName ?: "Unassigned", style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(entry.song.title, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        if (index == 0 && !compactPanel) {
                            Surface(shape = CircleShape, color = colors.secondaryContainer, contentColor = colors.onSecondaryContainer) {
                                Text("Up next", Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        if (editable) Box(
                            Modifier.size(48.dp).draggableHandle(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(LuctifyIcons.Outlined.DragHandle, contentDescription = "Drag to reorder turn ${index + 1}")
                        }
                        if (editable && !compactPanel) {
                            Box {
                                IconButton(onClick = { menu = true }, modifier = Modifier.size(40.dp)) {
                                    Icon(LuctifyIcons.Outlined.MoreVert, contentDescription = "Actions for turn ${index + 1}")
                                }
                                KaraokeTurnMenu(menu, { menu = false }, entry, index, entries, onPlay, onMove, onRemove)
                            }
                        }
                    }
                }
            }
        }
        if (onAddSongs != null) item("add") {
            OutlinedButton(
                onClick = onAddSongs,
                border = BorderStroke(1.dp, colors.outline),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = colors.secondaryContainer,
                    contentColor = colors.onSecondaryContainer,
                ),
                modifier = Modifier.padding(start = 8.dp),
            ) {
                Icon(LuctifyIcons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("Add songs", Modifier.padding(start = 6.dp), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun KaraokeTurnMenu(
    open: Boolean,
    onDismiss: () -> Unit,
    entry: MusicQueueEntry,
    index: Int,
    entries: List<MusicQueueEntry>,
    onPlay: (MusicQueueEntry) -> Unit,
    onMove: (MusicQueueEntry, MusicQueueEntry) -> Unit,
    onRemove: (MusicQueueEntry) -> Unit,
) {
    DropdownMenu(expanded = open, onDismissRequest = onDismiss) {
        DropdownMenuItem(text = { Text("Sing now") }, onClick = {
            onDismiss()
            onPlay(entry)
        })
        entries.getOrNull(index - 1)?.let { previous ->
            DropdownMenuItem(text = { Text("Move up") }, onClick = {
                onDismiss()
                onMove(entry, previous)
            })
        }
        entries.getOrNull(index + 1)?.let { next ->
            DropdownMenuItem(text = { Text("Move down") }, onClick = {
                onDismiss()
                onMove(entry, next)
            })
        }
        DropdownMenuItem(text = { Text("Remove from queue") }, onClick = {
            onDismiss()
            onRemove(entry)
        })
    }
}

private const val FAVORITES = "favorites"
private const val DOWNLOADED = "downloaded"

@Composable
private fun KaraokeSongbook(
    singer: KaraokeSinger,
    downloaded: List<SongItem>,
    downloadedIds: Set<String>,
    selectedShelf: String?,
    onSelectShelf: (String?) -> Unit,
    expanded: Boolean,
    listState: LazyListState,
    downloading: Set<String>,
    onDownloadSongs: (List<SongItem>) -> Unit,
    onCreate: () -> Unit,
    onRename: (KaraokeCollection) -> Unit,
    onDelete: (KaraokeCollection) -> Unit,
    songRow: KaraokeSongContent,
) {
    val shelf = selectedShelf ?: singer.collections.firstOrNull()?.id.takeIf { expanded }
    val collection = singer.collections.firstOrNull { it.id == shelf }
    val title = when (shelf) {
        FAVORITES -> "Favorites"
        DOWNLOADED -> "Downloaded"
        else -> collection?.name
    }
    val songs = when (shelf) {
        FAVORITES -> singer.favorites
        DOWNLOADED -> downloaded
        else -> collection?.songs.orEmpty()
    }
    val colors = MaterialTheme.colorScheme

    Row(Modifier.fillMaxSize()) {
        if (expanded || title == null) {
            Column(Modifier.weight(if (expanded) 0.9f else 1f)) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    state = listState,
                    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 12.dp),
                ) {
                    item("shelves") {
                        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            SongbookTile("Favorites", LuctifyIcons.Outlined.FavoriteBorder, shelf == FAVORITES,
                                { onSelectShelf(FAVORITES) }, Modifier.weight(1f))
                            SongbookTile("Downloaded", LuctifyIcons.Outlined.Download, shelf == DOWNLOADED,
                                { onSelectShelf(DOWNLOADED) }, Modifier.weight(1f))
                        }
                    }
                    item("collections-heading") {
                        Row(
                            Modifier.fillMaxWidth().padding(top = 21.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("My Collections", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold)
                            TextButton(onClick = onCreate, contentPadding = PaddingValues(horizontal = 4.dp)) {
                                Text("+ New collection", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    if (singer.collections.isEmpty()) item("empty") {
                        Text("Your collections will appear here.", Modifier.padding(vertical = 12.dp),
                            style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                    }
                    itemsIndexed(singer.collections, key = { _, item -> item.id }) { index, item ->
                        var manage by remember { mutableStateOf(false) }
                        val selectedColor = if (item.id == shelf) colors.onPrimaryContainer else colors.onSurface
                        Box {
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                                    .background(if (item.id == shelf) colors.primaryContainer else Color.Transparent)
                                    .combinedClickable(
                                        onClick = { onSelectShelf(item.id) },
                                        onLongClick = { manage = true },
                                        onLongClickLabel = "Manage collection",
                                    ).padding(horizontal = 4.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                KaraokeArtwork(item.songs.firstOrNull(), Modifier.size(width = 76.dp, height = 68.dp))
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(item.name, style = MaterialTheme.typography.titleMedium,
                                        color = selectedColor, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    if (item.songs.isNotEmpty()) {
                                        KaraokeCollectionDownloadStatus(item.songs, downloadedIds, downloading, selectedColor)
                                    }
                                }
                                Icon(LuctifyIcons.Outlined.ChevronRight, contentDescription = null,
                                    tint = selectedColor, modifier = Modifier.padding(end = 4.dp))
                            }
                            SongbookCollectionMenu(manage, { manage = false }, item, onRename, onDelete)
                        }
                        if (index < singer.collections.lastIndex && item.id != shelf) {
                            HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.60f))
                        }
                    }
                }
            }
        }
        if (expanded) {
            VerticalDivider(Modifier.fillMaxHeight().padding(top = 18.dp, bottom = 12.dp), color = colors.outlineVariant)
        }
        if (expanded || title != null) {
            Column(Modifier.weight(if (expanded) 1.1f else 1f)) {
                key(shelf) {
                    LazyColumn(
                        Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = if (expanded) 26.dp else 18.dp, end = 18.dp,
                            top = if (expanded) 29.dp else 8.dp, bottom = 12.dp,
                        ),
                    ) {
                        item("heading") {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                if (!expanded) {
                                    IconButton(onClick = { onSelectShelf(null) }) {
                                        Icon(LuctifyIcons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Songbook")
                                    }
                                }
                                Column(Modifier.weight(1f).padding(bottom = 12.dp)) {
                                    Text(title ?: "Songbook", style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    if (title != null) {
                                        Text(if (songs.size == 1) "1 song" else "${songs.size} songs",
                                            Modifier.padding(top = 6.dp), color = colors.onSurfaceVariant)
                                    }
                                }
                                if (collection != null) {
                                    var manage by remember { mutableStateOf(false) }
                                    Box {
                                        IconButton(onClick = { manage = true }) {
                                            Icon(LuctifyIcons.Outlined.MoreVert, contentDescription = "Manage ${collection.name}")
                                        }
                                        SongbookCollectionMenu(manage, { manage = false }, collection, onRename, onDelete)
                                    }
                                }
                            }
                        }
                        if (collection != null && songs.isNotEmpty()) {
                            item("download-collection") {
                                val canDownload = songs.any { song ->
                                    !song.isUnavailable && !song.isLive && song.id !in downloading && song.id !in downloadedIds
                                }
                                Column(
                                    modifier = Modifier.padding(bottom = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    KaraokeCollectionDownloadStatus(songs, downloadedIds, downloading, colors.onSurfaceVariant)
                                    if (canDownload) {
                                        OutlinedButton(onClick = { onDownloadSongs(songs) }) {
                                            Icon(LuctifyIcons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Text("Download videos", Modifier.padding(start = 8.dp))
                                        }
                                    }
                                }
                            }
                        }
                        if (songs.isEmpty()) {
                            item("empty") {
                                Text(when (shelf) {
                                    FAVORITES -> "Mark a karaoke version as a Favorite to find it here."
                                    DOWNLOADED -> "No karaoke versions are available offline on this device."
                                    null -> "Choose Favorites, Downloaded, or a collection."
                                    else -> "Use Add to collection from a song’s menu."
                                }, color = colors.onSurfaceVariant)
                            }
                        }
                        itemsIndexed(songs, key = { _, song -> song.id }) { index, song ->
                            songRow(song, collection, KaraokeSongStyle.LIST)
                            if (index < songs.lastIndex) HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.60f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KaraokeCollectionDownloadStatus(songs: List<SongItem>, savedIds: Set<String>, pendingIds: Set<String>, color: Color) {
    val saved = songs.count { it.id in savedIds }
    val pending = songs.any { it.id !in savedIds && it.id in pendingIds }
    val label = if (pending) "Downloading · $saved/${songs.size} saved" else "$saved of ${songs.size} downloaded"
    KaraokeDownloadStatus(label, pending, saved == songs.size, color)
}

@Composable
private fun KaraokeDownloadStatus(label: String, pending: Boolean, saved: Boolean, color: Color) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (pending) {
            CircularProgressIndicator(Modifier.size(12.dp), color = color, strokeWidth = 1.5.dp)
        } else {
            Icon(
                if (saved) SongStatusIcons.Downloaded else LuctifyIcons.Outlined.Download,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = color,
            )
        }
        Text(label, style = MaterialTheme.typography.labelSmall, color = color)
    }
}

@Composable
private fun SongbookCollectionMenu(
    open: Boolean,
    onDismiss: () -> Unit,
    collection: KaraokeCollection,
    onRename: (KaraokeCollection) -> Unit,
    onDelete: (KaraokeCollection) -> Unit,
) {
    DropdownMenu(expanded = open, onDismissRequest = onDismiss) {
        DropdownMenuItem(text = { Text("Rename") }, onClick = {
            onDismiss()
            onRename(collection)
        })
        DropdownMenuItem(text = { Text("Delete") }, onClick = {
            onDismiss()
            onDelete(collection)
        })
    }
}

@Composable
private fun SongbookTile(name: String, icon: ImageVector, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 88.dp),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) colors.primaryContainer else colors.secondaryContainer,
        contentColor = if (selected) colors.onPrimaryContainer else colors.onSecondaryContainer,
    ) {
        Column(
            Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterVertically),
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(30.dp))
            Text(name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun KaraokeSongRow(
    song: SongItem,
    style: KaraokeSongStyle,
    favorite: Boolean,
    queued: Boolean,
    onSing: (() -> Unit)?,
    onQueue: () -> Unit,
    onFavorite: () -> Unit,
    onCollection: () -> Unit,
    downloaded: Boolean,
    downloading: Boolean,
    onDownload: (() -> Unit)?,
    onRemove: (() -> Unit)?,
) {
    var menu by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val featured = style == KaraokeSongStyle.FEATURED || style == KaraokeSongStyle.FEATURED_COMPACT
    val compactFeature = style == KaraokeSongStyle.FEATURED_COMPACT
    val recommended = style == KaraokeSongStyle.RECOMMENDATION
    val onSongTap = onSing ?: onQueue
    val songTapLabel = if (onSing != null) "Sing now" else "Queue on host"
    Surface(
        shape = RoundedCornerShape(if (featured) 21.dp else 0.dp),
        color = if (featured) colors.surfaceContainerLow else Color.Transparent,
        contentColor = colors.onSurface,
        border = if (featured) BorderStroke(1.dp, colors.outlineVariant) else null,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(horizontal = if (featured) 6.dp else 0.dp, vertical = if (recommended) 3.dp else 8.dp),
            horizontalArrangement = Arrangement.spacedBy(if (compactFeature) 10.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val cover = when {
                compactFeature -> Modifier.size(width = 111.dp, height = 125.dp)
                featured -> Modifier.size(width = 150.dp, height = 144.dp)
                recommended -> Modifier.size(width = 72.dp, height = 68.dp)
                else -> Modifier.size(76.dp)
            }
            KaraokeArtwork(
                song,
                cover.combinedClickable(enabled = !song.isUnavailable, onClickLabel = songTapLabel, onClick = onSongTap,
                    onLongClickLabel = "Song actions", onLongClick = { menu = true }),
                if (featured) 15.dp else 11.dp,
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Column(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).combinedClickable(
                        enabled = !song.isUnavailable, onClickLabel = songTapLabel, onClick = onSongTap,
                        onLongClickLabel = "Song actions", onLongClick = { menu = true },
                    ),
                ) {
                    Text(
                        song.title,
                        style = if (featured && !compactFeature) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    KaraokeArtist(song)
                    when {
                        downloaded -> KaraokeDownloadStatus("Downloaded", false, true, colors.primary)
                        downloading -> KaraokeDownloadStatus("Downloading…", true, false, colors.primary)
                        style == KaraokeSongStyle.LIST && onDownload != null ->
                            KaraokeDownloadStatus("Not downloaded", false, false, colors.onSurfaceVariant)
                    }
                    if (song.isUnavailable) Text("Unavailable", style = MaterialTheme.typography.bodySmall)
                }
                if (featured) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (onSing != null) Button(
                            onClick = onSing, enabled = !song.isUnavailable,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = if (compactFeature) 7.dp else 14.dp),
                        ) {
                            Icon(LuctifyIcons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("Sing now", Modifier.padding(start = 4.dp), style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = onQueue, enabled = !song.isUnavailable,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, colors.outline),
                            contentPadding = PaddingValues(horizontal = if (compactFeature) 7.dp else 14.dp),
                        ) {
                            Icon(LuctifyIcons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("Queue", Modifier.padding(start = 4.dp), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
            Box {
                if (recommended) {
                    IconButton(onClick = { if (queued) menu = true else onQueue() }, enabled = !song.isUnavailable) {
                        Box(
                            Modifier.size(37.dp).clip(CircleShape)
                                .background(if (queued) colors.primaryContainer else colors.secondaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                if (queued) LuctifyIcons.Filled.Check else LuctifyIcons.Filled.Add,
                                contentDescription = if (queued) "${song.title} is queued. Show actions" else "Queue ${song.title}",
                                tint = if (queued) colors.onPrimaryContainer else colors.onSecondaryContainer,
                            )
                        }
                    }
                } else if (!featured) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        FilledTonalButton(
                            onClick = onQueue, enabled = !song.isUnavailable,
                            contentPadding = PaddingValues(horizontal = 12.dp),
                        ) {
                            Text("+ Queue", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                        IconButton(onClick = { menu = true }, modifier = Modifier.size(40.dp)) {
                            Icon(LuctifyIcons.Outlined.MoreVert, contentDescription = "Actions for ${song.title}")
                        }
                    }
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    if (onSing != null) DropdownMenuItem(text = { Text("Sing now") }, enabled = !song.isUnavailable, onClick = {
                        menu = false
                        onSing()
                    })
                    if (featured || recommended) DropdownMenuItem(text = { Text("+ Queue") }, enabled = !song.isUnavailable, onClick = {
                        menu = false
                        onQueue()
                    })
                    DropdownMenuItem(text = { Text(if (favorite) "Remove Favorite" else "Favorite") }, onClick = {
                        menu = false
                        onFavorite()
                    })
                    DropdownMenuItem(text = { Text("Add to collection") }, onClick = {
                        menu = false
                        onCollection()
                    })
                    if (onDownload != null) DropdownMenuItem(text = { Text(if (downloading) "Downloading…" else "Download video") },
                        enabled = !downloading, onClick = {
                        menu = false
                        onDownload()
                    })
                    if (onRemove != null) DropdownMenuItem(text = { Text("Remove from collection") }, onClick = {
                        menu = false
                        onRemove()
                    })
                }
            }
        }
    }
}

private data class KaraokeNameDialog(
    val title: String,
    val collection: KaraokeCollection? = null,
    val song: SongItem? = null,
)

@Composable
private fun KaraokeNameField(dialog: KaraokeNameDialog, onDismiss: () -> Unit, onSubmit: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf(dialog.collection?.name.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(dialog.title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                label = { Text("Collection name") },
            )
        },
        confirmButton = { TextButton(enabled = name.isNotBlank(), onClick = { onSubmit(name.trim()) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun KaraokeHeading(title: String, modifier: Modifier = Modifier) {
    Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = modifier)
}

@Composable
private fun KaraokeLoading() {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
        Text("Loading karaoke videos", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
