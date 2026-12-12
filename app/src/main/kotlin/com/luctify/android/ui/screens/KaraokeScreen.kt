@file:OptIn(ExperimentalLayoutApi::class)

package com.luctify.android.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.core.content.ContextCompat
import com.luctify.android.R
import com.luctify.android.playback.KaraokeVideoDownloads
import com.luctify.android.playback.LocalPlayerConnection
import com.luctify.android.playback.PlayerConnection
import com.luctify.android.ui.component.AdaptiveModalBottomSheet
import com.luctify.shared.listentogether.ListenTogetherManager
import com.luctify.shared.listentogether.ListenTogetherRoomRole
import com.luctify.shared.listentogether.network.TrackInfo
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
import com.luctify.shared.ui.haptics.HapticEvent
import com.luctify.shared.ui.haptics.rememberMetrolistHaptics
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

internal val karaokeTitle = Regex("""\b(karaoke|videoke|minus[ -]+one|sing[ -]+along)\b""", RegexOption.IGNORE_CASE)

@OptIn(ExperimentalMaterial3Api::class)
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
    val guest = roomRole == ListenTogetherRoomRole.GUEST
    var showRoom by rememberSaveable { mutableStateOf(false) }
    val connection = LocalPlayerConnection.current
    val queue = connection?.queueState?.collectAsStateWithLifecycle()?.value ?: MusicQueueState()
    val playing = connection?.isPlaying?.collectAsStateWithLifecycle()?.value == true
    val connected = connection?.isConnected?.collectAsStateWithLifecycle()?.value == true
    val currentSong = connection?.currentSong?.collectAsStateWithLifecycle()?.value
    LaunchedEffect(activeTab, guest, currentSong?.id, connected) {
        if ((activeTab == KaraokeTab.QUEUE || activeTab == KaraokeTab.SONGBOOK) && !guest && currentSong != null && !connected) {
            // The cold-start player preview has a song and position, but only the service publishes queue entry keys.
            connection?.ensureConnected()
        }
    }
    val currentTurn = queue.entries.getOrNull(queue.currentIndex)?.song?.karaokeTurn
    var startedTurnId by rememberSaveable { mutableStateOf<String?>(null) }
    val currentTurnPlaying = playing && currentTurn != null && currentTurn.id == currentSong?.karaokeTurn?.id
    LaunchedEffect(currentTurn?.id, currentSong?.karaokeTurn?.id) {
        if (startedTurnId == null && currentTurn != null && currentTurn.id == currentSong?.karaokeTurn?.id &&
            !currentTurnPlaying && (connection?.currentPosition?.value ?: 0) > 0
        ) startedTurnId = currentTurn.id
    }
    LaunchedEffect(currentTurn, currentTurnPlaying) {
        val playedSong = currentSong ?: return@LaunchedEffect
        if (currentTurnPlaying && currentTurn != null && currentTurn.id != startedTurnId) {
            startedTurnId = currentTurn.id
            val performers = currentTurn.singerIds()
            updateBooks(books.copy(singers = books.singers.map { profile ->
                if (profile.id in performers) {
                    profile.copy(history = (listOf(playedSong.asSongbookVersion()) +
                        profile.history.filterNot { it.id == playedSong.id }).take(50))
                } else profile
            }))
        }
    }
    fun TrackInfo.asGuestSong(occurrence: Int): SongItem {
        val owner = suggestedBy?.takeIf(String::isNotBlank) ?: return toSongItem()
        val name = room?.users?.firstOrNull { it.userId == owner }?.username ?: owner
        return toSongItem().copy(karaokeTurn = KaraokeTurn("room:${room?.roomCode}:$id:$owner:$occurrence", owner, name))
    }
    val upcoming = if (guest) {
        val occurrences = mutableMapOf<Pair<String, String?>, Int>()
        room?.queue.orEmpty().map { track ->
            val identity = track.id to track.suggestedBy
            val occurrence = occurrences.getOrDefault(identity, 0)
            occurrences[identity] = occurrence + 1
            val key = UUID.nameUUIDFromBytes("${room?.roomCode}|${track.id}|${track.suggestedBy}|$occurrence".toByteArray())
            MusicQueueEntry(key.mostSignificantBits, track.asGuestSong(occurrence))
        }
    } else {
        queue.karaokeUpcoming(if (currentTurnPlaying) currentTurn?.id else startedTurnId)
    }
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val videoDownloads: KaraokeVideoDownloads = koinInject()
    val downloaded by videoDownloads.songs.collectAsStateWithLifecycle()
    val downloading by videoDownloads.pendingIds.collectAsStateWithLifecycle()
    val transfers by videoDownloads.downloadTransfers.collectAsStateWithLifecycle()
    val storageBytes by videoDownloads.storageBytes.collectAsStateWithLifecycle()
    val downloadSizes by videoDownloads.completedSizes.collectAsStateWithLifecycle()
    val videoIds = downloaded.mapTo(mutableSetOf(), SongItem::id)
    var selectedShelf by rememberSaveable(singer.id) { mutableStateOf<String?>(null) }
    var showKaraokeSettings by rememberSaveable { mutableStateOf(false) }
    var showDownloadSettings by rememberSaveable { mutableStateOf(false) }
    var mobileDownloadSongs by remember { mutableStateOf<List<SongItem>?>(null) }
    LaunchedEffect(activeTab, selectedShelf) {
        if (activeTab == KaraokeTab.SONGBOOK && selectedShelf == SONGBOOK_DOWNLOADED) videoDownloads.validateCatalog()
    }
    var showUpcoming by rememberSaveable { mutableStateOf(false) }
    val pendingReservations = remember { mutableStateMapOf<Pair<String, String>, Unit>() }
    val haptics = rememberMetrolistHaptics()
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
    var bookQueueRequest by remember { mutableStateOf<List<SongItem>?>(null) }
    var bookPlayRequest by remember { mutableStateOf<List<SongItem>?>(null) }
    var bookQuickActions by rememberSaveable { mutableStateOf(false) }
    val queueListState = rememberLazyListState()
    var queuePanel by rememberSaveable { mutableStateOf<KaraokeQueuePanel?>(null) }
    var queueEntryKey by rememberSaveable { mutableStateOf<Long?>(null) }
    var queueFocus by rememberSaveable { mutableStateOf<Long?>(null) }
    var queueSearchSingerId by rememberSaveable { mutableStateOf<String?>(null) }
    var duplicateRequest by remember { mutableStateOf<KaraokeQueueRequest?>(null) }
    var searchSongActions by remember(singer.id) { mutableStateOf<SongItem?>(null) }
    var searchRemoveDownload by remember { mutableStateOf<String?>(null) }
    val searchState = rememberSaveableStateHolder()
    var queueConfirmation by remember { mutableStateOf<KaraokeQueueConfirmation?>(null) }
    val requestNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(activeTab) {
        if (activeTab != KaraokeTab.SEARCH) queueSearchSingerId = null
    }
    val compact = width == AdaptiveWidthBreakpoint.COMPACT
    val expanded = width >= AdaptiveWidthBreakpoint.EXPANDED
    BackHandler(activeTab == KaraokeTab.SONGBOOK && selectedShelf != null) { selectedShelf = null }

    fun turn(song: SongItem, performer: KaraokeSinger = singer) = song.asSongbookVersion().copy(
        karaokeTurn = KaraokeTurn(UUID.randomUUID().toString(), performer.id, performer.name),
    )

    fun removeDownloadedSongs(ids: Set<String>) {
        scope.launch {
            val protected = connection?.currentSong?.value?.id
            val removed = videoDownloads.remove(ids - setOfNotNull(protected)) { it == connection?.currentSong?.value?.id }
            val message = when {
                protected in ids && removed.isEmpty() -> "This download is in use. Play a different song before removing it."
                protected in ids -> "Removed ${queueSongCount(removed.size)}. The current song was kept."
                else -> "Removed downloaded media for ${queueSongCount(removed.size)}."
            }
            snackbar.showSnackbar(message)
        }
    }

    fun downloadSongs(songs: List<SongItem>, mobileConfirmed: Boolean = false) {
        val wanted = songs.filter { !it.isUnavailable && !it.isLive && it.id !in downloading && it.id !in videoIds }
        if (wanted.isEmpty()) return
        val connectivity = context.getSystemService(ConnectivityManager::class.java)
        val network = connectivity?.getNetworkCapabilities(connectivity.activeNetwork)
        if (books.preferences.wifiOnlyDownloads && network?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) != true) {
            scope.launch { snackbar.showSnackbar("Connect to Wi-Fi to download karaoke videos.") }
            return
        }
        if (books.preferences.askBeforeMobileDownloads && !mobileConfirmed && network?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true) {
            mobileDownloadSongs = wanted
            return
        }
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

    fun toggleFavorite(song: SongItem) {
        val singerId = singer.id
        val oldIndex = books.activeSinger.favorites.indexOfFirst { it.id == song.id }
        updateBooks(books.updateSinger(singerId) { it.copy(favorites = it.favorites.toggleSong(song)) })
        if (oldIndex < 0) {
            val connectivity = context.getSystemService(ConnectivityManager::class.java)
            val network = connectivity?.getNetworkCapabilities(connectivity.activeNetwork)
            if (singer.autoDownloadFavorites && network?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) == true) {
                downloadSongs(listOf(song))
            }
        } else scope.launch {
            if (snackbar.showSnackbar("Removed from Favorites", actionLabel = "Undo", duration = SnackbarDuration.Short) ==
                SnackbarResult.ActionPerformed
            ) updateBooks(books.updateSinger(singerId) { owner ->
                if (owner.favorites.any { it.id == song.id }) owner else owner.copy(
                    favorites = owner.favorites.toMutableList().apply { add(oldIndex.coerceAtMost(size), song.asSongbookVersion()) },
                )
            })
        }
    }

    fun singSongs(songs: List<SongItem>) {
        if (guest || connection == null) return
        val selected = songs.filterNot(SongItem::isUnavailable).map { turn(it) }
        if (selected.isEmpty()) return
        val remaining = connection.queueState.value.karaokeUpcoming(startedTurnId).mapNotNull {
            it.song.takeIf { queued -> queued.karaokeTurn != null }
        }
        pendingPlayerTurn = selected.first().karaokeTurn?.id
        connection.playQueue(
            songs = selected + remaining,
            queueTitle = "Karaoke",
            finite = true,
            shuffleModeEnabled = false,
            startVideo = true,
            startPlaying = true,
        )
    }

    fun singNow(song: SongItem) = singSongs(listOf(song))

    fun saveBookCollection(collection: KaraokeCollection) {
        val owner = books.activeSinger
        val before = owner.collections.firstOrNull { it.id == collection.id }
        updateBooks(books.updateSinger(owner.id) { profile ->
            profile.copy(collections = if (before == null) profile.collections + collection
                else profile.collections.map { if (it.id == collection.id) collection else it })
        })
        val oldIds = before?.songs.orEmpty().mapTo(mutableSetOf(), SongItem::id)
        if (collection.autoDownload) {
            val manager = context.getSystemService(ConnectivityManager::class.java)
            val network = manager?.getNetworkCapabilities(manager.activeNetwork)
            if (network?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) == true &&
                network.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            ) downloadSongs(collection.songs.filterNot { it.id in oldIds })
        }
    }

    fun addBookSongs(collection: KaraokeCollection, songs: List<SongItem>) {
        val live = books.activeSinger.collections.firstOrNull { it.id == collection.id } ?: return
        val updated = live.withAddedSongs(songs, System.currentTimeMillis())
        val count = updated.songs.size - live.songs.size
        if (count == 0) return
        saveBookCollection(updated)
        scope.launch { snackbar.showSnackbar("Added ${queueSongCount(count)} to ${updated.name}.") }
    }

    fun deleteBookCollections(ids: Set<String>) {
        val owner = books.activeSinger
        val removed = owner.collections.withIndex().filter { it.value.id in ids }
        if (removed.isEmpty()) return
        updateBooks(books.updateSinger(owner.id) { profile -> profile.copy(collections = profile.collections.filterNot { it.id in ids }) })
        scope.launch {
            val result = snackbar.showSnackbar(
                if (removed.size == 1) "Deleted ${removed.single().value.name}." else "Deleted ${removed.size} collections.",
                actionLabel = "Undo", duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) updateBooks(books.updateSinger(owner.id) { profile ->
                val restored = profile.collections.toMutableList()
                removed.forEach { (index, collection) ->
                    if (restored.none { it.id == collection.id }) restored.add(index.coerceAtMost(restored.size), collection)
                }
                profile.copy(collections = restored)
            })
        }
    }

    fun removeBookSongs(collection: KaraokeCollection, ids: Set<String>) {
        val owner = books.activeSinger
        val live = owner.collections.firstOrNull { it.id == collection.id } ?: return
        val removed = live.songs.withIndex().filter { it.value.id in ids }
        if (removed.isEmpty()) return
        saveBookCollection(live.copy(songs = live.songs.filterNot { it.id in ids }, updatedAt = System.currentTimeMillis()))
        scope.launch {
            if (snackbar.showSnackbar("Removed ${queueSongCount(removed.size)} from ${live.name}.",
                    actionLabel = "Undo", duration = SnackbarDuration.Short) == SnackbarResult.ActionPerformed
            ) updateBooks(books.updateSinger(owner.id) { profile ->
                profile.copy(collections = profile.collections.map { current ->
                    if (current.id != live.id) current else {
                        val restored = current.songs.toMutableList()
                        removed.forEach { (index, song) ->
                            if (restored.none { it.id == song.id }) restored.add(index.coerceAtMost(restored.size), song)
                        }
                        current.copy(songs = restored, updatedAt = System.currentTimeMillis())
                    }
                })
            })
        }
    }

    fun queueBookSongs(requested: List<SongItem>, skipDuplicates: Boolean) {
        val existing = if (guest) room?.queue.orEmpty().mapTo(mutableSetOf()) { it.id }
            else connection?.queueState?.value?.karaokeUpcoming(startedTurnId).orEmpty().mapTo(mutableSetOf()) { it.song.id }
        val songs = requested.newQueueVersions(existing, skipDuplicates)
        if (songs.isEmpty()) {
            scope.launch { snackbar.showSnackbar("No songs added · ${requested.size} skipped.") }
            return
        }
        if (guest) {
            songs.distinctBy(SongItem::id).forEach { roomManager?.suggestTrack(it) }
            scope.launch { snackbar.showSnackbar("Sent ${queueSongCount(songs.distinctBy(SongItem::id).size)} to the host for review.") }
        } else if (connection != null) {
            val reserved = songs.map { turn(it) }
            val ids = reserved.mapTo(mutableSetOf()) { it.karaokeTurn?.id }
            fun countAccepted(state: MusicQueueState) = state.entries.count { it.song.karaokeTurn?.id in ids }
            connection.addToQueue(reserved, playNext = false)
            scope.launch {
                val state = withTimeoutOrNull(3000) { connection.queueState.first { countAccepted(it) == reserved.size } }
                    ?: connection.queueState.value
                val count = countAccepted(state)
                val skipped = requested.size - count
                snackbar.showSnackbar("${queueSongCount(count)} added to queue${if (skipped > 0) " · $skipped skipped" else ""}.")
            }
        }
    }

    fun requestBookQueue(songs: List<SongItem>) {
        if (songs.isEmpty()) return
        if (songs.groupingBy(SongItem::id).eachCount().any { it.value > 1 } ||
            upcoming.any { entry -> songs.any { it.id == entry.song.id } }
        ) bookQueueRequest = songs
        else queueBookSongs(songs, skipDuplicates = false)
    }

    val queueSingerId = if (guest) roomUserId else singer.id
    val queuedForSinger = if (queueSingerId == null) emptySet() else upcoming.filter {
        it.song.isSungBy(queueSingerId)
    }.mapTo(mutableSetOf()) { it.song.id }
    val singQueuedIds = queuedForSinger + pendingReservations.keys.filter { it.first == singer.id }.map { it.second }

    fun reserve(song: SongItem, fromSing: Boolean = false, performer: KaraokeSinger = singer, playNext: Boolean = false) {
        if (song.isUnavailable) return
        val reservation = singer.id to song.id
        if (fromSing) {
            val alreadyQueued = if (guest) {
                roomUserId != null &&
                    roomManager?.roomState?.value?.queue?.any { it.id == song.id && it.suggestedBy == roomUserId } == true
            } else {
                connection?.queueState?.value?.karaokeUpcoming(startedTurnId)?.any {
                    it.song.id == song.id && it.song.isSungBy(singer.id)
                } == true
            }
            if (alreadyQueued || reservation in pendingReservations || (!guest && connection == null)) return
            pendingReservations[reservation] = Unit
            haptics.perform(HapticEvent.CONFIRM)
        }
        if (guest) {
            roomManager?.suggestTrack(song)
            if (fromSing) scope.launch {
                val accepted = try {
                    withTimeoutOrNull(3_000) {
                        roomManager?.roomState?.first { state ->
                            roomUserId != null && state?.queue?.any { it.id == song.id && it.suggestedBy == roomUserId } == true
                        }
                    } != null
                } finally {
                    pendingReservations.remove(reservation)
                }
                if (!accepted) snackbar.showSnackbar("Song suggestion pending.")
            }
            return
        }
        if (connection == null) return
        val reserved = turn(song, performer)
        connection.addToQueue(reserved, playNext = playNext)
        scope.launch {
            val state = withTimeoutOrNull(3_000) {
                connection.queueState.first { queueState ->
                    queueState.entries.any { it.song.karaokeTurn == reserved.karaokeTurn }
                }
            }
            val turns = state?.karaokeUpcoming(startedTurnId).orEmpty()
            val index = turns.indexOfFirst { it.song.karaokeTurn == reserved.karaokeTurn }
            if (fromSing) pendingReservations.remove(reservation)
            if (index < 0) {
                snackbar.showSnackbar("Couldn’t queue ${song.title}.")
                return@launch
            }
            if (snackbar.showSnackbar(
                    "${performer.name} · Queue position ${index + 1}",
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

    fun requestQueueSong(song: SongItem, performer: KaraokeSinger, playNext: Boolean = false) {
        if (upcoming.any { it.song.id == song.id }) duplicateRequest = KaraokeQueueRequest(song, performer, playNext)
        else reserve(song, performer = performer, playNext = playNext)
    }

    val songRow: KaraokeSongContent = { song, collection, style, onPlay ->
        val fromSing = style == KaraokeSongStyle.RECOMMENDATION
        KaraokeSongRow(
            song = song,
            style = style,
            favorite = singer.favorites.any { it.id == song.id },
            queued = if (fromSing) song.id in singQueuedIds else upcoming.any {
                it.song.id == song.id && it.song.karaokeTurn?.singerId == singer.id
            },
            onSing = if (guest) null else { { onPlay?.invoke(); singNow(song) } },
            onQueue = {
                val target = books.singers.firstOrNull { it.id == queueSearchSingerId }
                if (fromSing) reserve(song, fromSing = true)
                else requestQueueSong(song, target ?: singer)
            },
            onFavorite = { toggleFavorite(song) },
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

    fun reorderUpcoming(mode: KaraokeQueueMode) {
        if (guest || connection == null || mode == KaraokeQueueMode.STANDARD) return
        val live = connection.queueState.value
        val waiting = live.karaokeUpcoming(startedTurnId)
        val current = live.entries.getOrNull(live.currentIndex)
        val activeTurn = current?.song?.karaokeTurn?.takeUnless { current.key == waiting.firstOrNull()?.key }
        val reordered = when (mode) {
            KaraokeQueueMode.FAIR_ROTATION -> fairKaraokeOrder(waiting, activeTurn)
            KaraokeQueueMode.SHUFFLE -> waiting.shuffled()
            KaraokeQueueMode.STANDARD -> waiting
        }
        if (waiting == reordered) return
        val order = live.withUpcomingOrder(waiting, reordered) ?: return
        if (connection.reorderQueueEntries(order) && current?.key == waiting.firstOrNull()?.key && current?.key != reordered.first().key) {
            connection.selectQueueEntry(reordered.first().key, startPlaying = false)
        }
    }

    val upcomingKeys = upcoming.mapTo(mutableSetOf(), MusicQueueEntry::key)
    var previousUpcomingKeys by remember { mutableStateOf(upcomingKeys.toSet()) }
    LaunchedEffect(upcomingKeys, books.preferences.queueMode, guest) {
        val added = (upcomingKeys - previousUpcomingKeys).isNotEmpty()
        previousUpcomingKeys = upcomingKeys
        if (!guest && added && books.preferences.queueMode == KaraokeQueueMode.FAIR_ROTATION) {
            reorderUpcoming(KaraokeQueueMode.FAIR_ROTATION)
        }
    }

    fun removeQueueTurns(keys: Set<Long>, completed: Boolean = false) {
        if (guest || connection == null) return
        val live = connection.queueState.value
        val candidates = if (completed) live.entries.take(live.currentIndex.coerceAtLeast(0)) else live.karaokeUpcoming(startedTurnId)
        val allowed = candidates.mapTo(mutableSetOf(), MusicQueueEntry::key).intersect(keys)
        if (allowed.isEmpty() || connection.removeQueueEntries(allowed) == null) return
        val removals = connection.pendingQueueRemovals()
        scope.launch {
            val result = snackbar.showSnackbar(
                "Removed ${queueSongCount(allowed.size)}", actionLabel = "Undo", duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) connection.restoreQueueItems(removals)
            else connection.discardQueueUndo(removals)
        }
    }

    fun assignQueueTurn(entry: MusicQueueEntry, performer: KaraokeSinger?, partner: KaraokeSinger? = null) {
        if (guest || connection == null) return
        val live = connection.queueState.value.karaokeUpcoming(startedTurnId).firstOrNull { it.key == entry.key } ?: return
        val assignment = live.song.karaokeTurn.assignSinger(performer, partner, UUID.randomUUID().toString())
        connection.moveQueueEntry(live.key, live.key, live.song.copy(karaokeTurn = assignment))
    }

    val avatar = singer.profilePhoto(profileImageUrl)
    val addSongs = { onSelectTab(KaraokeTab.SEARCH) }
    val hasNext = queue.currentIndex in 0 until queue.entries.lastIndex
    val queueSong = if (guest) room?.currentTrack?.asGuestSong(0) else currentSong.takeIf {
        playbackState != PlayerConnection.PlaybackState.ENDED &&
            (currentTurn == null || currentTurn.id == startedTurnId || currentTurnPlaying)
    }
    val queuePlayback = KaraokeQueuePlayback(
        song = queueSong,
        singerName = queueSong?.queueSingerName()?.takeIf(String::isNotBlank),
        playing = if (guest) room?.isPlaying == true else playing,
        connection = connection.takeUnless { guest },
        remotePositionMs = room?.position ?: 0L,
        remoteDurationMs = room?.currentTrack?.duration ?: 0L,
        onOpen = onOpenPlayer.takeUnless { guest },
        onToggle = connection?.let { player -> player::togglePlayPause }?.takeUnless { guest },
        onSkip = connection?.let { player -> player::skipToNext }?.takeIf { !guest && hasNext },
    )
    val dock: (@Composable () -> Unit)? =
        if (!guest && showDock && activeTab != KaraokeTab.QUEUE && currentSong != null && connection != null) {
            {
                KaraokeMiniPlayer(currentSong, connection, playing, hasNext, onOpenPlayer,
                    onUpcoming = {
                        if (activeTab == KaraokeTab.SING) showUpcoming = true else bookQuickActions = true
                    },
                    onSwipeUp = activeTab != KaraokeTab.SING,
                )
            }
        } else {
            null
        }

    KaraokeTheme(currentSong?.thumbnail, dark = darkTheme, inheritAppTheme = true) {
        KaraokeTurnReminderEffect(singer, queueSingerId, queueSong, upcoming.firstOrNull(), snackbar) { turnId ->
            updateBooks(books.updateSinger(singer.id) { it.copy(remindedTurns = (it.remindedTurns + turnId).takeLast(64)) })
        }
        KaraokeScaffold(
            tab = activeTab,
            onSelectTab = onSelectTab,
            compact = compact,
            railAboveDock = !compact,
            queueCount = upcoming.size,
            dock = dock,
            modifier = modifier,
        ) {
            Column(Modifier.fillMaxSize()) {
                if (activeTab != KaraokeTab.SONGBOOK || selectedShelf == null) KaraokeTitleBar(
                    singer, avatar, singerMenuExpanded = showSingers, singDashboard = activeTab != KaraokeTab.SEARCH,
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
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when (activeTab) {
                        KaraokeTab.SING -> {
                            key(singer.id) {
                                KaraokeSing(
                                    singer = singer,
                                    downloaded = downloaded,
                                    downloadedIds = videoIds,
                                    queuedIds = singQueuedIds,
                                    guest = guest,
                                    snackbar = snackbar,
                                    onSingerUpdate = { updateBooks(books.updateSinger(singer.id, it)) },
                                    onFind = addSongs,
                                    onSing = ::singNow,
                                    onSingAll = ::singSongs,
                                    onQueue = { reserve(it, fromSing = true) },
                                    songRow = { song, onPlay -> songRow(song, null, KaraokeSongStyle.RECOMMENDATION, onPlay) },
                                )
                            }
                        }
                        KaraokeTab.SEARCH -> searchState.SaveableStateProvider(singer.id) {
                            KaraokeSearch(
                                singer, downloaded, singQueuedIds, downloading, guest,
                                onHistoryChange = { updateBooks(books.updateSinger(singer.id, it)) },
                                onPlay = ::singNow,
                                onQueue = { requestQueueSong(it, books.singers.firstOrNull { profile -> profile.id == queueSearchSingerId } ?: singer) },
                                onActions = { searchSongActions = it },
                            )
                        }
                        KaraokeTab.QUEUE -> KaraokeQueueScreen(
                            playback = queuePlayback,
                            entries = upcoming,
                            singer = singer,
                            singerId = queueSingerId,
                            singers = books.singers.associateBy(KaraokeSinger::id) + listOfNotNull(queueSingerId?.let { it to singer }),
                            defaultPhoto = profileImageUrl,
                            preferences = books.preferences,
                            downloadedIds = videoIds,
                            editable = !guest && connected,
                            restoring = !guest && !connected && currentSong != null,
                            listState = queueListState,
                            focusEntry = queueFocus,
                            onFocusHandled = { queueFocus = null },
                            onAdd = { queuePanel = KaraokeQueuePanel.ADD },
                            onSongbook = { onSelectTab(KaraokeTab.SONGBOOK) },
                            onReminder = {
                                val enable = !singer.turnReminder
                                updateBooks(books.updateSinger(singer.id) { it.copy(turnReminder = enable) })
                                if (enable && Build.VERSION.SDK_INT >= 33 &&
                                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                ) requestNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                            },
                            onManage = { queuePanel = KaraokeQueuePanel.MANAGE },
                            onEntry = { queueEntryKey = it.key; queuePanel = KaraokeQueuePanel.ENTRY },
                            onAssign = { queueEntryKey = it.key; queuePanel = KaraokeQueuePanel.ASSIGN },
                            onMove = ::moveTurn,
                        )
                        KaraokeTab.SONGBOOK -> key(singer.id) {
                            KaraokeSongbook(singer, profileImageUrl, selectedShelf, { selectedShelf = it }, downloaded,
                                downloading, transfers, storageBytes, downloadSizes, upcoming.map { it.song }, guest, collectionListState,
                                KaraokeBookActions(
                                    updateSinger = { updateBooks(books.updateSinger(singer.id, it)) },
                                    saveCollection = ::saveBookCollection,
                                    addSongs = ::addBookSongs,
                                    removeSongs = ::removeBookSongs,
                                    deleteCollections = ::deleteBookCollections,
                                    play = ::singSongs,
                                    playCollection = { songs, shuffle ->
                                        val order = if (shuffle) songs.shuffled() else songs
                                        if (!guest && order.isNotEmpty()) {
                                            if (currentSong != null || upcoming.isNotEmpty()) bookPlayRequest = order
                                            else singSongs(order)
                                        }
                                    },
                                    queue = ::requestBookQueue,
                                    download = { downloadSongs(it) },
                                    removeDownloads = ::removeDownloadedSongs,
                                    dismissFailed = videoDownloads::dismissFailures,
                                    toggleFavorite = ::toggleFavorite,
                                    playNext = { requestQueueSong(it, singer, playNext = true) },
                                    downloadSettings = { showDownloadSettings = true },
                                    saveSong = { collectionSong = it },
                                    find = addSongs,
                                ))
                        }
                    }
                    SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(horizontal = 12.dp))
                }
            }
        }

        if (activeTab == KaraokeTab.SEARCH) searchSongActions?.let { song ->
            val performer = books.singers.firstOrNull { it.id == queueSearchSingerId } ?: singer
            BookSongActionsSheet(song, song.id in videoIds, singer.favorites.any { it.id == song.id }, guest,
                dismiss = { searchSongActions = null },
                onPlay = { searchSongActions = null; singNow(song) },
                onQueue = { searchSongActions = null; requestQueueSong(song, performer) },
                onFavorite = { searchSongActions = null; toggleFavorite(song) },
                onSave = { searchSongActions = null; collectionSong = song },
                onDownload = { searchSongActions = null; downloadSongs(listOf(song)) },
                onRemoveDownload = { searchSongActions = null; searchRemoveDownload = song.id },
                onRemoveSong = null, onMoveUp = null, onMoveDown = null,
                onPlayNext = { searchSongActions = null; requestQueueSong(song, performer, playNext = true) },
            )
        }
        searchRemoveDownload?.let { id ->
            QueueConfirmation("Remove downloaded media?", "This song will require a connection for every singer. Favorites and collections will remain.",
                "Remove", { searchRemoveDownload = null }) {
                searchRemoveDownload = null
                removeDownloadedSongs(setOf(id))
            }
        }

        if (activeTab == KaraokeTab.QUEUE) {
            val dismiss = { queuePanel = null }
            val entry = upcoming.firstOrNull { it.key == queueEntryKey }
            val savedQueues = singer.collections.filter { it.savedQueue.isNotEmpty() }
            when (queuePanel) {
                KaraokeQueuePanel.ADD -> QueueAddSongSheet(singer, books.singers, downloaded, guest, dismiss,
                    onSearch = { performer ->
                        queueSearchSingerId = performer.id
                        dismiss()
                        addSongs()
                    },
                    onAdd = { song, performer -> dismiss(); requestQueueSong(song, performer) },
                )
                KaraokeQueuePanel.ENTRY -> if (entry != null) {
                    val entryIndex = upcoming.indexOf(entry)
                    QueueEntrySheet(entry, entryIndex, upcoming.size, !guest && connection != null,
                        favorite = singer.favorites.any { it.id == entry.song.id },
                        canDownload = !entry.song.isUnavailable && !entry.song.isLive && entry.song.id !in videoIds && entry.song.id !in downloading,
                        hasPartner = books.singers.any { it.id != entry.song.karaokeTurn?.singerId } &&
                            books.singers.any { it.id == entry.song.karaokeTurn?.singerId },
                        onDismiss = dismiss,
                        onPlay = { dismiss(); playTurn(entry) },
                        onMove = { position -> upcoming.getOrNull(position)?.let { moveTurn(entry, it) }; dismiss() },
                        onSinger = { queuePanel = KaraokeQueuePanel.ASSIGN },
                        onPartner = { queuePanel = KaraokeQueuePanel.DUET },
                        onFavorite = {
                            updateBooks(books.updateSinger(singer.id) { it.copy(favorites = it.favorites.toggleSong(entry.song)) })
                            dismiss()
                        },
                        onSave = { dismiss(); collectionSong = entry.song },
                        onDownload = { dismiss(); downloadSongs(listOf(entry.song)) },
                        onRemove = { dismiss(); removeQueueTurns(setOf(entry.key)) },
                    )
                }
                KaraokeQueuePanel.ASSIGN, KaraokeQueuePanel.DUET -> if (entry != null && !guest) {
                    val primary = books.singers.firstOrNull { it.id == entry.song.karaokeTurn?.singerId }
                    val duet = queuePanel == KaraokeQueuePanel.DUET
                    val currentPartner = books.singers.firstOrNull { it.id == entry.song.karaokeTurn?.partnerId }
                    QueueSingerSheet(if (duet) "Choose a duet partner" else "Assign singer",
                        books.singers.filter { !duet || it.id != primary?.id }, profileImageUrl,
                        if (duet) currentPartner?.id else primary?.id, true, dismiss) { chosen ->
                        if (duet) assignQueueTurn(entry, primary, chosen)
                        else assignQueueTurn(entry, chosen, currentPartner)
                        dismiss()
                    }
                }
                KaraokeQueuePanel.ASSIGN_ALL -> if (!guest) {
                    QueueSingerSheet("Assign unassigned songs", books.singers, profileImageUrl, singer.id, false, dismiss) { performer ->
                        if (performer != null) upcoming.filter { it.song.karaokeTurn.singerIds().isEmpty() }.forEach {
                            assignQueueTurn(it, performer)
                        }
                        dismiss()
                    }
                }
                KaraokeQueuePanel.RESTORE -> if (!guest) QueueRestoreSheet(savedQueues, dismiss) { collection ->
                    dismiss()
                    queueConfirmation = KaraokeQueueConfirmation("Restore ${collection.name}?",
                        "Add the saved requests after the songs already waiting.", "Restore") {
                        if (!guest) connection?.addToQueue(collection.savedQueue.map { song ->
                            val saved = song.karaokeTurn
                            song.copy(karaokeTurn = saved?.copy(id = UUID.randomUUID().toString())
                                ?: KaraokeTurn(UUID.randomUUID().toString(), "", ""))
                        })
                    }
                }
                KaraokeQueuePanel.MANAGE -> QueueManagementSheet(upcoming, books.preferences, !guest && connection != null,
                    group = books.preferences.queueLayout.isGroup(upcoming, queueSong, queueSingerId),
                    hasSavedQueues = savedQueues.isNotEmpty(),
                    onDismiss = dismiss,
                    onMode = { mode ->
                        val action = {
                            if (!guest) {
                                updateBooks(books.copy(preferences = books.preferences.copy(queueMode = mode)))
                                reorderUpcoming(mode)
                            }
                        }
                        if (upcoming.size > 1 && mode != KaraokeQueueMode.STANDARD) {
                            dismiss()
                            queueConfirmation = KaraokeQueueConfirmation("Use ${mode.label}?",
                                if (mode == KaraokeQueueMode.FAIR_ROTATION) "Alternate singers where possible while keeping each singer’s requests in order."
                                else "Randomize the upcoming songs while the current song keeps playing.", "Apply", action)
                        } else action()
                    },
                    onReshuffle = { dismiss(); reorderUpcoming(KaraokeQueueMode.SHUFFLE) },
                    onDisplay = { updateBooks(books.copy(preferences = it(books.preferences))) },
                    onManageSingers = { dismiss(); showSingers = true },
                    onAssign = { queuePanel = KaraokeQueuePanel.ASSIGN_ALL },
                    onSave = {
                        dismiss()
                        nameDialog = KaraokeNameDialog("Save queue as collection", savedQueue = upcoming.map { it.song })
                    },
                    onRestore = { queuePanel = KaraokeQueuePanel.RESTORE },
                    onRemoveDuplicates = {
                        val seen = mutableSetOf<Pair<String, Set<String>>>()
                        val keys = upcoming.filterNot { seen.add(it.song.id to it.song.karaokeTurn.singerIds()) }.mapTo(mutableSetOf(), MusicQueueEntry::key)
                        dismiss()
                        queueConfirmation = KaraokeQueueConfirmation("Remove duplicate requests?",
                            "Keep the first request for each version and singer assignment.", "Remove") { removeQueueTurns(keys) }
                    },
                    onClearCompleted = if (queue.currentIndex > 0) {
                        {
                            val keys = queue.entries.take(queue.currentIndex).mapTo(mutableSetOf(), MusicQueueEntry::key)
                            dismiss()
                            queueConfirmation = KaraokeQueueConfirmation("Clear completed entries?", "Remove songs before the current position.", "Clear") {
                                removeQueueTurns(keys, completed = true)
                            }
                        }
                    } else null,
                    onClear = {
                        val keys = upcoming.mapTo(mutableSetOf(), MusicQueueEntry::key)
                        dismiss()
                        queueConfirmation = KaraokeQueueConfirmation("Clear upcoming queue?",
                            "Remove all waiting requests. The current performance will continue.", "Clear") { removeQueueTurns(keys) }
                    },
                )
                null -> Unit
            }
        }

        duplicateRequest?.let { request ->
            val index = upcoming.indexOfFirst { it.song.id == request.song.id }
            AlertDialog(
                onDismissRequest = { duplicateRequest = null },
                title = { Text("Already in queue") },
                text = { Text(if (index >= 0) "This karaoke version is queued at position ${index + 1}." else "Add a request for this karaoke version?") },
                confirmButton = { TextButton(onClick = {
                    duplicateRequest = null
                    reserve(request.song, performer = request.singer, playNext = request.playNext)
                }) { Text("Add again") } },
                dismissButton = {
                    Row {
                        TextButton(onClick = { duplicateRequest = null }) { Text("Cancel") }
                        if (index >= 0) TextButton(onClick = {
                            queueFocus = upcoming[index].key
                            duplicateRequest = null
                            onSelectTab(KaraokeTab.QUEUE)
                        }) { Text("View in queue") }
                    }
                },
            )
        }
        queueConfirmation?.let { confirmation ->
            QueueConfirmation(confirmation.title, confirmation.body, confirmation.label, { queueConfirmation = null }) {
                queueConfirmation = null
                confirmation.onConfirm()
            }
        }

        if (showUpcoming && activeTab == KaraokeTab.SING) {
            AdaptiveModalBottomSheet(onDismissRequest = { showUpcoming = false }) {
                Text("Up next", Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.headlineSmall)
                KaraokeTurns(upcoming, onPlay = { entry ->
                    showUpcoming = false
                    playTurn(entry)
                }, onRemove = { connection?.removeQueueEntry(it.key) }, onMove = ::moveTurn,
                    compactPanel = true, editable = !guest, modifier = Modifier.heightIn(max = 440.dp))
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

        if (showDownloadSettings) KaraokeDownloadSettingsDialog(singer, books.preferences,
            updateSinger = { updated -> updateBooks(books.updateSinger(singer.id) { updated }) },
            updatePreferences = { updateBooks(books.copy(preferences = it)) },
            dismiss = { showDownloadSettings = false },
        )
        mobileDownloadSongs?.let { songs ->
            QueueConfirmation("Download using mobile data?", "Download ${queueSongCount(songs.size)} over your mobile connection?",
                "Download", { mobileDownloadSongs = null }) {
                mobileDownloadSongs = null
                downloadSongs(songs, mobileConfirmed = true)
            }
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
                        val songs = (dialog.savedQueue + listOfNotNull(dialog.song)).map(SongItem::asSongbookVersion).distinctBy(SongItem::id)
                        it.copy(collections = it.collections + KaraokeCollection(id, name, songs, dialog.savedQueue))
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
                                addBookSongs(collection, listOf(song))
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

        bookPlayRequest?.let { songs ->
            AlertDialog(onDismissRequest = { bookPlayRequest = null }, title = { Text("Start this collection?") },
                text = { Text("Play the collection now or add it after the waiting requests.") },
                confirmButton = { TextButton(onClick = { bookPlayRequest = null; if (!guest) singSongs(songs) }) { Text("Play now") } },
                dismissButton = { Row {
                    TextButton(onClick = { bookPlayRequest = null }) { Text("Cancel") }
                    TextButton(onClick = { bookPlayRequest = null; requestBookQueue(songs) }) { Text("Add to queue") }
                } })
        }
        bookQueueRequest?.let { songs ->
            AlertDialog(onDismissRequest = { bookQueueRequest = null }, title = { Text("Some versions are already queued") },
                text = { Text("Add every request, or skip versions already waiting in the queue.") },
                confirmButton = { TextButton(onClick = { bookQueueRequest = null; queueBookSongs(songs, false) }) { Text("Add all") } },
                dismissButton = { Row {
                    TextButton(onClick = { bookQueueRequest = null }) { Text("Cancel") }
                    TextButton(onClick = { bookQueueRequest = null; queueBookSongs(songs, true) }) { Text("Skip duplicates") }
                } })
        }
        if (bookQuickActions && currentSong != null && !guest) {
            AdaptiveModalBottomSheet(onDismissRequest = { bookQuickActions = false }) {
                BookSheetTitle(karaokeDisplay(currentSong).title)
                BookAction("Open karaoke player", R.drawable.karaoke_symbol_mic_external_on_filled) { bookQuickActions = false; onOpenPlayer() }
                BookAction("View queue", R.drawable.karaoke_symbol_shuffle) { bookQuickActions = false; onSelectTab(KaraokeTab.QUEUE) }
                BookAction(if (singer.favorites.any { it.id == currentSong.id }) "Remove favorite" else "Add to Favorites",
                    R.drawable.karaoke_symbol_favorite) {
                    updateBooks(books.updateSinger(singer.id) { it.copy(favorites = it.favorites.toggleSong(currentSong)) })
                    bookQuickActions = false
                }
                BookAction("Save to Songbook", R.drawable.karaoke_symbol_menu_book) { bookQuickActions = false; collectionSong = currentSong }
                if (currentSong.id !in videoIds && currentSong.id !in downloading && !currentSong.isUnavailable && !currentSong.isLive) {
                    BookAction("Download video", R.drawable.karaoke_symbol_download) { bookQuickActions = false; downloadSongs(listOf(currentSong)) }
                }
                BookAction("Stop playback", R.drawable.karaoke_symbol_close) { bookQuickActions = false; connection?.stop() }
            }
        }
    }
}

private enum class KaraokeSongStyle { RECOMMENDATION, LIST }
private typealias KaraokeSongContent = @Composable (SongItem, KaraokeCollection?, KaraokeSongStyle, (() -> Unit)?) -> Unit

internal data class KaraokeBrowseResult(val songs: List<SongItem> = emptyList(), val failed: Boolean = false)

internal suspend fun searchKaraoke(query: String): KaraokeBrowseResult =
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
private fun KaraokeTurns(
    entries: List<MusicQueueEntry>,
    onPlay: (MusicQueueEntry) -> Unit,
    onRemove: (MusicQueueEntry) -> Unit,
    onMove: (MusicQueueEntry, MusicQueueEntry) -> Unit,
    compactPanel: Boolean = false,
    editable: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
    onAddSongs: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val list = rememberLazyListState()
    val reorder = rememberReorderableLazyListState(list) { from, to ->
        val dragged = entries.firstOrNull { it.key == from.key }
        val target = entries.firstOrNull { it.key == to.key }
        if (dragged != null && target != null) onMove(dragged, target)
    }
    LazyColumn(
        modifier.fillMaxSize(),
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

@Composable
internal fun KaraokeDownloadStatus(label: String, pending: Boolean, saved: Boolean, color: Color) {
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
    var showSource by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val recommended = style == KaraokeSongStyle.RECOMMENDATION
    val credits = if (recommended) remember(song) { karaokeDisplay(song) } else null
    val onSongTap = onSing ?: onQueue
    val songTapLabel = if (onSing != null) "Sing now" else "Queue on host"
    Surface(
        color = Color.Transparent,
        contentColor = colors.onSurface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(vertical = if (recommended) 4.dp else 8.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val cover = if (recommended) Modifier.size(width = 60.dp, height = 52.dp) else Modifier.size(76.dp)
            KaraokeArtwork(
                song,
                cover.combinedClickable(enabled = !song.isUnavailable, onClickLabel = songTapLabel, onClick = onSongTap,
                    onLongClickLabel = "Song actions", onLongClick = { menu = true }),
                if (recommended) 13.dp else 11.dp,
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Column(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).combinedClickable(
                        enabled = !song.isUnavailable, onClickLabel = songTapLabel, onClick = onSongTap,
                        onLongClickLabel = "Song actions", onLongClick = { menu = true },
                    ),
                    verticalArrangement = if (recommended) Arrangement.Center else Arrangement.Top,
                ) {
                    Text(
                        credits?.title ?: song.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (credits == null) KaraokeArtist(song)
                    else if (credits.artist.isNotBlank()) {
                        Text(credits.artist, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant,
                            maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    when {
                        downloaded -> KaraokeDownloadStatus("Downloaded", false, true, colors.primary)
                        downloading -> KaraokeDownloadStatus("Downloading…", true, false, colors.primary)
                        style == KaraokeSongStyle.LIST && onDownload != null ->
                            KaraokeDownloadStatus("Not downloaded", false, false, colors.onSurfaceVariant)
                    }
                    if (song.isUnavailable) Text("Unavailable", style = MaterialTheme.typography.bodySmall)
                }
            }
            Box {
                if (recommended) {
                    val queueColor by animateColorAsState(
                        if (queued) colors.primaryContainer else colors.secondaryContainer, label = "Queue color",
                    )
                    IconButton(onClick = { if (queued) menu = true else onQueue() }, enabled = !song.isUnavailable) {
                        Box(
                            Modifier.size(34.dp).clip(CircleShape).background(queueColor),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                if (queued) LuctifyIcons.Filled.Check else LuctifyIcons.Filled.Add,
                                contentDescription = if (queued) "${credits?.title} is queued. Show actions" else "Queue ${credits?.title}",
                                tint = if (queued) colors.onPrimaryContainer else colors.onSecondaryContainer,
                            )
                        }
                    }
                } else {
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
                    if (onSing != null) DropdownMenuItem(text = { Text("Sing now") }, enabled = !song.isUnavailable,
                        leadingIcon = if (recommended) {
                            { Icon(painterResource(R.drawable.karaoke_symbol_mic_external_on_filled), null, Modifier.size(20.dp)) }
                        } else null, onClick = {
                        menu = false
                        onSing()
                    })
                    if (recommended) DropdownMenuItem(text = { Text(if (queued) "Queued" else "+ Queue") },
                        enabled = !song.isUnavailable && !queued, onClick = {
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
                    if (recommended) DropdownMenuItem(text = { Text("Karaoke version details") }, onClick = {
                        menu = false
                        showSource = true
                    })
                }
            }
        }
    }
    if (showSource) AlertDialog(
        onDismissRequest = { showSource = false },
        title = { Text("Karaoke version details") },
        text = { Column { Text(song.title); KaraokeArtist(song) } },
        confirmButton = { TextButton(onClick = { showSource = false }) { Text("Done") } },
    )
}

private data class KaraokeNameDialog(
    val title: String,
    val collection: KaraokeCollection? = null,
    val song: SongItem? = null,
    val savedQueue: List<SongItem> = emptyList(),
)

private enum class KaraokeQueuePanel { ADD, ENTRY, ASSIGN, DUET, ASSIGN_ALL, RESTORE, MANAGE }

private data class KaraokeQueueRequest(val song: SongItem, val singer: KaraokeSinger, val playNext: Boolean = false)

private data class KaraokeQueueConfirmation(val title: String, val body: String, val label: String, val onConfirm: () -> Unit)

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
internal fun KaraokeLoading() {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
        Text("Loading karaoke videos", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
