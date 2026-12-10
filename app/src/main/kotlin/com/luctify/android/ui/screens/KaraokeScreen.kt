@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.luctify.android.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.luctify.android.playback.LocalPlayerConnection
import com.luctify.android.playback.PlayerConnection
import com.luctify.shared.state.GlobalYouTubeRepository
import com.luctify.shared.generated.resources.Res
import com.luctify.shared.generated.resources.karaoke_beta_badge
import com.luctify.shared.generated.resources.karaoke_mode_subtitle
import com.luctify.shared.generated.resources.karaoke_mode_title
import com.luctify.shared.generated.resources.karaoke_queue_empty
import com.luctify.shared.generated.resources.karaoke_queue_title
import com.luctify.shared.generated.resources.karaoke_reserve
import com.luctify.shared.generated.resources.karaoke_reserved_toast
import com.luctify.shared.generated.resources.karaoke_saved_empty
import com.luctify.shared.generated.resources.karaoke_saved_title
import com.luctify.shared.generated.resources.karaoke_saved_toast
import com.luctify.shared.generated.resources.karaoke_screen_awake
import com.luctify.shared.generated.resources.karaoke_search_hint
import com.luctify.shared.generated.resources.karaoke_sing_now
import com.luctify.shared.generated.resources.karaoke_tab_queue
import com.luctify.shared.generated.resources.karaoke_tab_saved
import com.luctify.shared.generated.resources.karaoke_tab_search
import com.luctify.shared.generated.resources.karaoke_tab_sing
import com.luctify.shared.generated.resources.karaoke_unsaved_toast
import com.luctify.shared.generated.resources.profile
import com.luctify.shared.generated.resources.unknown_artist
import com.luctify.shared.model.ArtistTiny
import com.luctify.shared.model.SearchFilter
import com.luctify.shared.model.SongItem
import com.luctify.shared.settings.SavedKaraokeSong
import com.luctify.shared.settings.Settings
import com.luctify.shared.settings.parseSavedKaraokeSongs
import com.luctify.shared.settings.toggleSavedKaraokeSong
import com.luctify.shared.ui.components.LocalProfileAvatar
import com.luctify.shared.ui.components.images.AsyncImage
import com.luctify.shared.ui.icons.LuctifyIcons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import java.util.Locale

enum class KaraokeTab {
    SING,
    SEARCH,
    QUEUE,
    SAVED,
}

private data class KaraokeCategory(
    val label: String,
    val query: String,
)

private val KARAOKE_CATEGORIES =
    listOf(
        KaraokeCategory("OPM Videoke", "OPM karaoke minus one lyrics"),
        KaraokeCategory("Trending", "popular songs karaoke version lyrics"),
        KaraokeCategory("Ballads", "ballad karaoke version lyrics"),
        KaraokeCategory("Duets", "duet karaoke version lyrics"),
        KaraokeCategory("90s/Classics", "90s classic hits karaoke version lyrics"),
    )

@Composable
fun KaraokeTopBar(
    profileImageUrl: String?,
    isPlaying: Boolean,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        color = colorScheme.surfaceContainerLow,
        tonalElevation = 2.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onProfileClick),
                contentAlignment = Alignment.Center,
            ) {
                LocalProfileAvatar(
                    avatarUri = profileImageUrl,
                    contentDescription = stringResource(Res.string.profile),
                    fallbackIconSize = 20.dp,
                    modifier = Modifier.size(38.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.karaoke_mode_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = colorScheme.tertiaryContainer,
                        contentColor = colorScheme.onTertiaryContainer,
                    ) {
                        Text(
                            text = stringResource(Res.string.karaoke_beta_badge),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                Text(
                    text = stringResource(Res.string.karaoke_mode_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (isPlaying) {
                Surface(
                    shape = CircleShape,
                    color = colorScheme.primaryContainer.copy(alpha = 0.75f),
                    contentColor = colorScheme.onPrimaryContainer,
                ) {
                    Text(
                        text = stringResource(Res.string.karaoke_screen_awake),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun KaraokeBottomBar(
    selectedTab: KaraokeTab,
    reservedCount: Int,
    onSelectTab: (KaraokeTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    NavigationBar(
        modifier = modifier.windowInsetsPadding(WindowInsets.navigationBars),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        NavigationBarItem(
            selected = selectedTab == KaraokeTab.SING,
            onClick = { onSelectTab(KaraokeTab.SING) },
            icon = {
                Icon(
                    imageVector = LuctifyIcons.Rounded.Mic,
                    contentDescription = stringResource(Res.string.karaoke_tab_sing),
                )
            },
            label = { Text(stringResource(Res.string.karaoke_tab_sing)) },
        )
        NavigationBarItem(
            selected = selectedTab == KaraokeTab.SEARCH,
            onClick = { onSelectTab(KaraokeTab.SEARCH) },
            icon = {
                Icon(
                    imageVector = LuctifyIcons.Outlined.Search,
                    contentDescription = stringResource(Res.string.karaoke_tab_search),
                )
            },
            label = { Text(stringResource(Res.string.karaoke_tab_search)) },
        )
        NavigationBarItem(
            selected = selectedTab == KaraokeTab.QUEUE,
            onClick = { onSelectTab(KaraokeTab.QUEUE) },
            icon = {
                BadgedBox(
                    badge = {
                        if (reservedCount > 0) {
                            Badge {
                                Text(reservedCount.coerceAtMost(99).toString())
                            }
                        }
                    },
                ) {
                    Icon(
                        imageVector = LuctifyIcons.AutoMirrored.Outlined.QueueMusic,
                        contentDescription = stringResource(Res.string.karaoke_tab_queue),
                    )
                }
            },
            label = { Text(stringResource(Res.string.karaoke_tab_queue)) },
        )
        NavigationBarItem(
            selected = selectedTab == KaraokeTab.SAVED,
            onClick = { onSelectTab(KaraokeTab.SAVED) },
            icon = {
                Icon(
                    imageVector = if (selectedTab == KaraokeTab.SAVED) LuctifyIcons.Filled.Star else LuctifyIcons.Outlined.Star,
                    contentDescription = stringResource(Res.string.karaoke_tab_saved),
                )
            },
            label = { Text(stringResource(Res.string.karaoke_tab_saved)) },
        )
    }
}

@Composable
fun KaraokeScreen(
    activeTab: KaraokeTab,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val playerConnection = LocalPlayerConnection.current
    val scope = rememberCoroutineScope()
    val savedRaw = Settings.shared.savedKaraokeSongs
    val savedSongs = remember(savedRaw) { parseSavedKaraokeSongs(savedRaw) }
    val savedIds = remember(savedSongs) { savedSongs.mapTo(mutableSetOf()) { it.id } }

    val reservedToast = stringResource(Res.string.karaoke_reserved_toast)
    val savedToast = stringResource(Res.string.karaoke_saved_toast)
    val unsavedToast = stringResource(Res.string.karaoke_unsaved_toast)
    val unknownArtistText = stringResource(Res.string.unknown_artist)

    fun singNow(song: SongItem) {
        val conn = playerConnection ?: return
        conn.playQueue(
            songs = listOf(song),
            startIndex = 0,
            queueTitle = "Karaoke",
            finite = false,
            startVideo = true,
        )
        conn.setVideoMode(true)
    }

    fun reserveSong(song: SongItem) {
        val conn = playerConnection ?: return
        if (conn.currentSong.value == null) {
            singNow(song)
        } else {
            conn.addToQueue(song, playNext = false)
            Toast.makeText(context, reservedToast, Toast.LENGTH_SHORT).show()
        }
    }

    fun toggleSaved(song: SongItem) {
        val artist = song.artists.joinToString(", ") { it.name }.ifBlank { unknownArtistText }
        val added =
            Settings.shared.toggleSavedKaraokeSong(
                SavedKaraokeSong(
                    id = song.id,
                    title = song.title,
                    artist = artist,
                    thumbnail = song.thumbnail,
                    duration = song.duration,
                ),
            )
        Toast.makeText(context, if (added) savedToast else unsavedToast, Toast.LENGTH_SHORT).show()
    }

    when (activeTab) {
        KaraokeTab.SING ->
            KaraokeSingTab(
                contentPadding = contentPadding,
                savedIds = savedIds,
                onSingNow = ::singNow,
                onReserve = ::reserveSong,
                onToggleSave = ::toggleSaved,
                modifier = modifier,
            )

        KaraokeTab.SEARCH ->
            KaraokeSearchTab(
                contentPadding = contentPadding,
                savedIds = savedIds,
                onSingNow = ::singNow,
                onReserve = ::reserveSong,
                onToggleSave = ::toggleSaved,
                modifier = modifier,
            )

        KaraokeTab.QUEUE ->
            KaraokeQueueTab(
                playerConnection = playerConnection,
                contentPadding = contentPadding,
                modifier = modifier,
            )

        KaraokeTab.SAVED ->
            KaraokeSavedTab(
                savedSongs = savedSongs,
                contentPadding = contentPadding,
                onSingNow = ::singNow,
                onReserve = ::reserveSong,
                onToggleSave = ::toggleSaved,
                modifier = modifier,
            )
    }
}

@Composable
private fun KaraokeSingTab(
    contentPadding: PaddingValues,
    savedIds: Set<String>,
    onSingNow: (SongItem) -> Unit,
    onReserve: (SongItem) -> Unit,
    onToggleSave: (SongItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedCategory by remember { mutableStateOf(KARAOKE_CATEGORIES.first()) }
    var results by remember { mutableStateOf<List<SongItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }

    LaunchedEffect(selectedCategory) {
        isLoading = true
        results = queryKaraokeVideos(selectedCategory.query)
        isLoading = false
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "karaoke_categories") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(KARAOKE_CATEGORIES, key = { it.label }) { category ->
                    FilterChip(
                        selected = category == selectedCategory,
                        onClick = { selectedCategory = category },
                        label = { Text(category.label) },
                        shape = CircleShape,
                    )
                }
            }
        }

        if (isLoading) {
            item(key = "karaoke_sing_loading") {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
        } else {
            val featured = results.firstOrNull()
            if (featured != null) {
                item(key = "karaoke_featured_${featured.id}") {
                    KaraokeFeaturedBanner(
                        song = featured,
                        isSaved = featured.id in savedIds,
                        onSingNow = { onSingNow(featured) },
                        onReserve = { onReserve(featured) },
                        onToggleSave = { onToggleSave(featured) },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }

            itemsIndexed(
                items = results.drop(1),
                key = { _, song -> "karaoke_sing_${song.id}" },
            ) { _, song ->
                KaraokeSongRow(
                    song = song,
                    isSaved = song.id in savedIds,
                    onSingNow = { onSingNow(song) },
                    onReserve = { onReserve(song) },
                    onToggleSave = { onToggleSave(song) },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }
    }
}

@Composable
private fun KaraokeSearchTab(
    contentPadding: PaddingValues,
    savedIds: Set<String>,
    onSingNow: (SongItem) -> Unit,
    onReserve: (SongItem) -> Unit,
    onToggleSave: (SongItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<SongItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current

    fun runSearch() {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        keyboardController?.hide()
        scope.launch {
            isLoading = true
            results = queryKaraokeVideos(buildKaraokeQuery(trimmed))
            isLoading = false
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "karaoke_search_bar") {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(stringResource(Res.string.karaoke_search_hint)) },
                singleLine = true,
                shape = CircleShape,
                leadingIcon = {
                    Icon(
                        imageVector = LuctifyIcons.Outlined.Search,
                        contentDescription = null,
                    )
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }, shapes = IconButtonDefaults.shapes()) {
                            Icon(
                                imageVector = LuctifyIcons.Outlined.Close,
                                contentDescription = null,
                            )
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { runSearch() }),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            )
        }

        if (isLoading) {
            item(key = "karaoke_search_loading") {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
        } else {
            itemsIndexed(
                items = results,
                key = { _, song -> "karaoke_search_${song.id}" },
            ) { _, song ->
                KaraokeSongRow(
                    song = song,
                    isSaved = song.id in savedIds,
                    onSingNow = { onSingNow(song) },
                    onReserve = { onReserve(song) },
                    onToggleSave = { onToggleSave(song) },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }
    }
}

@Composable
private fun KaraokeQueueTab(
    playerConnection: PlayerConnection?,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val queueState =
        playerConnection?.queueState?.collectAsStateWithLifecycle()?.value
    val upcomingEntries =
        remember(queueState) {
            if (queueState == null || queueState.entries.isEmpty()) {
                emptyList()
            } else {
                val startIdx = (queueState.currentIndex + 1).coerceAtLeast(0)
                if (startIdx < queueState.entries.size) {
                    queueState.entries.subList(startIdx, queueState.entries.size)
                } else {
                    emptyList()
                }
            }
        }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "karaoke_queue_header") {
            Text(
                text = stringResource(Res.string.karaoke_queue_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }

        if (upcomingEntries.isEmpty()) {
            item(key = "karaoke_queue_empty") {
                Text(
                    text = stringResource(Res.string.karaoke_queue_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 48.dp),
                )
            }
        } else {
            itemsIndexed(
                items = upcomingEntries,
                key = { _, entry -> "karaoke_queue_${entry.key}" },
            ) { index, entry ->
                val song = entry.song
                val colorScheme = MaterialTheme.colorScheme
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colorScheme.surfaceContainerLow,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(role = Role.Button) {
                                playerConnection?.skipToQueueEntry(entry.key)
                                playerConnection?.setVideoMode(true)
                            },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = (index + 1).toString(),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onPrimaryContainer,
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = song.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = song.artists.joinToString(", ") { it.name },
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(
                            onClick = { playerConnection?.removeQueueEntry(entry.key) },
                            shapes = IconButtonDefaults.shapes(),
                        ) {
                            Icon(
                                imageVector = LuctifyIcons.Outlined.Delete,
                                contentDescription = null,
                                tint = colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KaraokeSavedTab(
    savedSongs: List<SavedKaraokeSong>,
    contentPadding: PaddingValues,
    onSingNow: (SongItem) -> Unit,
    onReserve: (SongItem) -> Unit,
    onToggleSave: (SongItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "karaoke_saved_header") {
            Text(
                text = stringResource(Res.string.karaoke_saved_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }

        if (savedSongs.isEmpty()) {
            item(key = "karaoke_saved_empty") {
                Text(
                    text = stringResource(Res.string.karaoke_saved_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 48.dp),
                )
            }
        } else {
            items(
                items = savedSongs,
                key = { "karaoke_saved_${it.id}" },
            ) { saved ->
                val songItem = saved.toSongItem()
                KaraokeSongRow(
                    song = songItem,
                    isSaved = true,
                    onSingNow = { onSingNow(songItem) },
                    onReserve = { onReserve(songItem) },
                    onToggleSave = { onToggleSave(songItem) },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }
    }
}

@Composable
private fun KaraokeFeaturedBanner(
    song: SongItem,
    isSaved: Boolean,
    onSingNow: () -> Unit,
    onReserve: () -> Unit,
    onToggleSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colorScheme.primaryContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.25f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AsyncImage(
                    url = song.thumbnail,
                    contentDescription = null,
                    modifier = Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)),
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = song.artists.joinToString(", ") { it.name },
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onToggleSave, shapes = IconButtonDefaults.shapes()) {
                    Icon(
                        imageVector = if (isSaved) LuctifyIcons.Filled.Star else LuctifyIcons.Outlined.Star,
                        contentDescription = null,
                        tint = if (isSaved) colorScheme.primary else colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onSingNow, shape = CircleShape) {
                    Icon(LuctifyIcons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(Res.string.karaoke_sing_now))
                }
                FilledTonalButton(onClick = onReserve, shape = CircleShape) {
                    Icon(LuctifyIcons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(Res.string.karaoke_reserve))
                }
            }
        }
    }
}

@Composable
private fun KaraokeSongRow(
    song: SongItem,
    isSaved: Boolean,
    onSingNow: () -> Unit,
    onReserve: () -> Unit,
    onToggleSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colorScheme.surfaceContainerLow,
        modifier =
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(role = Role.Button, onClick = onSingNow),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AsyncImage(
                url = song.thumbnail,
                contentDescription = null,
                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = song.artists.joinToString(", ") { it.name },
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            FilledTonalButton(
                onClick = onReserve,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                modifier = Modifier.height(34.dp),
            ) {
                Text(stringResource(Res.string.karaoke_reserve), fontSize = 12.sp)
            }
            IconButton(
                onClick = onToggleSave,
                shapes = IconButtonDefaults.shapes(),
                modifier = Modifier.size(36.dp),
            ) {
                Icon(
                    imageVector = if (isSaved) LuctifyIcons.Filled.Star else LuctifyIcons.Outlined.Star,
                    contentDescription = null,
                    tint = if (isSaved) colorScheme.primary else colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

private fun SavedKaraokeSong.toSongItem(): SongItem =
    SongItem(
        id = id,
        title = title,
        thumbnail = thumbnail,
        artists = listOf(ArtistTiny(id = null, name = artist)),
        album = null,
        duration = duration,
    )

private fun buildKaraokeQuery(rawQuery: String): String {
    val lower = rawQuery.lowercase(Locale.getDefault())
    val hasKaraokeTerm =
        lower.contains("karaoke") ||
            lower.contains("minus one") ||
            lower.contains("instrumental") ||
            lower.contains("sing along")
    return if (hasKaraokeTerm) rawQuery else "$rawQuery karaoke"
}

private suspend fun queryKaraokeVideos(query: String): List<SongItem> =
    withContext(Dispatchers.IO) {
        runCatching {
            val page =
                GlobalYouTubeRepository.instance.searchFiltered(
                    query = query,
                    filter = SearchFilter.VIDEO,
                    recordSearchHistory = false,
                    allowOfflineFallback = false,
                )
            page.items.filterIsInstance<SongItem>()
        }.getOrDefault(emptyList())
    }
