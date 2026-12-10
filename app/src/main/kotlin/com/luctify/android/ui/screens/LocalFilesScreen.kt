@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.luctify.android.ui.screens

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.luctify.android.LocalMiniPlayerBottomInset
import com.luctify.android.playback.LocalPlayerConnection
import com.luctify.android.ui.component.tabContentTopPadding
import com.luctify.shared.generated.resources.Res
import com.luctify.shared.generated.resources.add_to_queue
import com.luctify.shared.generated.resources.close
import com.luctify.shared.generated.resources.local_files_count
import com.luctify.shared.generated.resources.local_files_empty
import com.luctify.shared.generated.resources.local_files_exclude_folder
import com.luctify.shared.generated.resources.local_files_file_info
import com.luctify.shared.generated.resources.local_files_filter_all
import com.luctify.shared.generated.resources.local_files_filter_internal
import com.luctify.shared.generated.resources.local_files_folder_excluded
import com.luctify.shared.generated.resources.local_files_folder_label
import com.luctify.shared.generated.resources.local_files_folder_pinned
import com.luctify.shared.generated.resources.local_files_folder_unpinned
import com.luctify.shared.generated.resources.local_files_folders
import com.luctify.shared.generated.resources.local_files_grant_permission
import com.luctify.shared.generated.resources.local_files_permission_description
import com.luctify.shared.generated.resources.local_files_permission_title
import com.luctify.shared.generated.resources.local_files_pin_to_home
import com.luctify.shared.generated.resources.local_files_play_all
import com.luctify.shared.generated.resources.local_files_rescan
import com.luctify.shared.generated.resources.local_files_sd_card
import com.luctify.shared.generated.resources.local_files_search_hint
import com.luctify.shared.generated.resources.local_files_sort_artist
import com.luctify.shared.generated.resources.local_files_sort_duration
import com.luctify.shared.generated.resources.local_files_sort_title
import com.luctify.shared.generated.resources.local_files_storage_label
import com.luctify.shared.generated.resources.local_files_subtitle
import com.luctify.shared.generated.resources.local_files_title
import com.luctify.shared.generated.resources.local_files_unpin_from_home
import com.luctify.shared.generated.resources.more_options
import com.luctify.shared.generated.resources.play_next
import com.luctify.shared.generated.resources.shuffle
import com.luctify.shared.generated.resources.unknown
import com.luctify.shared.model.AlbumTiny
import com.luctify.shared.model.ArtistTiny
import com.luctify.shared.model.SongItem
import com.luctify.shared.settings.Settings
import com.luctify.shared.settings.isPathExcludedFromLocalFiles
import com.luctify.shared.settings.parseExcludedLocalPaths
import com.luctify.shared.settings.parsePinnedLocalFolders
import com.luctify.shared.settings.pinLocalFolder
import com.luctify.shared.settings.unpinLocalFolder
import com.luctify.shared.ui.components.AlertDialog
import com.luctify.shared.ui.components.PopupVisibility
import com.luctify.shared.ui.components.images.AsyncImage
import com.luctify.shared.ui.icons.LuctifyIcons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import java.util.Locale

private enum class LocalStorageFilter {
    ALL,
    INTERNAL,
    SD_CARD,
}

private enum class LocalSortMode {
    TITLE,
    ARTIST,
    DURATION,
}

@Composable
fun LocalFilesScreen(
    modifier: Modifier = Modifier,
    initialFolder: LocalFolderKey? = null,
    onConsumeInitialFolder: () -> Unit = {},
) {
    val context = LocalContext.current
    val playerConnection = LocalPlayerConnection.current
    val currentSongState =
        playerConnection?.currentSong?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(null) }
    val currentSongId = currentSongState.value?.id
    val scope = rememberCoroutineScope()

    val audioPermission =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED,
        )
    }
    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            hasPermission = granted
        }

    var tracks by remember { mutableStateOf<List<LocalAudioTrack>>(emptyList()) }
    var isScanning by remember { mutableStateOf(false) }
    var storageFilter by remember { mutableStateOf(LocalStorageFilter.ALL) }
    var sortMode by remember { mutableStateOf(LocalSortMode.TITLE) }
    var showFoldersView by remember { mutableStateOf(false) }
    var selectedFolder by remember { mutableStateOf<LocalFolderKey?>(null) }
    var infoTrack by remember { mutableStateOf<LocalAudioTrack?>(null) }
    val searchState = rememberTextFieldState()
    val unknownLabel = stringResource(Res.string.unknown)
    val localFilesTitle = stringResource(Res.string.local_files_title)
    val excludedToastFormat = stringResource(Res.string.local_files_folder_excluded, "%s")
    val pinnedToastText = stringResource(Res.string.local_files_folder_pinned)
    val unpinnedToastText = stringResource(Res.string.local_files_folder_unpinned)
    val excludedPathsRaw = Settings.shared.localFilesExcludedPaths
    val excludedPaths = remember(excludedPathsRaw) { parseExcludedLocalPaths(excludedPathsRaw) }
    val pinnedFoldersRaw = Settings.shared.pinnedLocalFolders
    val pinnedFolders = remember(pinnedFoldersRaw) { parsePinnedLocalFolders(pinnedFoldersRaw) }

    LaunchedEffect(initialFolder) {
        if (initialFolder != null) {
            selectedFolder = initialFolder
            showFoldersView = false
            storageFilter = LocalStorageFilter.ALL
            onConsumeInitialFolder()
        }
    }

    fun scanDeviceAudio() {
        scope.launch {
            isScanning = true
            tracks = queryAllLocalAudioTracks(context, unknownLabel, excludedPaths)
            isScanning = false
        }
    }

    LaunchedEffect(hasPermission, excludedPaths) {
        if (hasPermission) {
            scanDeviceAudio()
        }
    }

    DisposableEffect(context, hasPermission, excludedPaths) {
        if (!hasPermission) {
            onDispose {}
        } else {
            val observer =
                object : ContentObserver(Handler(Looper.getMainLooper())) {
                    override fun onChange(selfChange: Boolean) {
                        scanDeviceAudio()
                    }
                }
            runCatching {
                context.contentResolver.registerContentObserver(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    true,
                    observer,
                )
            }
            onDispose {
                runCatching { context.contentResolver.unregisterContentObserver(observer) }
            }
        }
    }

    val topPadding = tabContentTopPadding()
    val bottomPadding = LocalMiniPlayerBottomInset.current + 16.dp
    val query = searchState.text.toString().trim()
    val hasSdCardTracks = remember(tracks) { tracks.any { it.isSdCard } }
    val filteredTracks =
        remember(tracks, query, storageFilter, sortMode, selectedFolder) {
            val filtered =
                tracks.filter { track ->
                    val matchesStorage =
                        when (storageFilter) {
                            LocalStorageFilter.ALL -> true
                            LocalStorageFilter.INTERNAL -> !track.isSdCard
                            LocalStorageFilter.SD_CARD -> track.isSdCard
                        }
                    val matchesFolder =
                        selectedFolder == null ||
                            (track.volumeName == selectedFolder?.volumeName && track.folderPath == selectedFolder?.folderPath)
                    val matchesQuery =
                        query.isBlank() ||
                            track.song.title.contains(query, ignoreCase = true) ||
                            track.song.artists.any { it.name.contains(query, ignoreCase = true) } ||
                            (track.song.album?.name?.contains(query, ignoreCase = true) == true)
                    matchesStorage && matchesFolder && matchesQuery
                }
            when (sortMode) {
                LocalSortMode.TITLE -> filtered.sortedBy { it.song.title.lowercase(Locale.getDefault()) }
                LocalSortMode.ARTIST ->
                    filtered.sortedBy {
                        it.song.artists.firstOrNull()?.name.orEmpty().lowercase(Locale.getDefault())
                    }
                LocalSortMode.DURATION -> filtered.sortedByDescending { it.song.duration ?: 0L }
            }
        }
    val folderGroups =
        remember(tracks, storageFilter) {
            tracks
                .filter { track ->
                    when (storageFilter) {
                        LocalStorageFilter.ALL -> true
                        LocalStorageFilter.INTERNAL -> !track.isSdCard
                        LocalStorageFilter.SD_CARD -> track.isSdCard
                    }
                }.groupBy { LocalFolderKey(volumeName = it.volumeName, folderPath = it.folderPath ?: unknownLabel) }
                .entries
                .sortedWith(
                    compareBy<Map.Entry<LocalFolderKey, List<LocalAudioTrack>>> {
                        it.key.folderPath.lowercase(Locale.getDefault())
                    }.thenBy { it.key.isSdCard },
                )
        }
    val filteredSongs = remember(filteredTracks) { filteredTracks.map { it.song } }

    if (!hasPermission) {
        Box(
            modifier =
                modifier
                    .fillMaxSize()
                    .padding(top = topPadding, bottom = bottomPadding, start = 24.dp, end = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = LuctifyIcons.Outlined.Storage,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    Text(
                        text = stringResource(Res.string.local_files_permission_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = stringResource(Res.string.local_files_permission_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = { permissionLauncher.launch(audioPermission) },
                        shape = CircleShape,
                    ) {
                        Text(stringResource(Res.string.local_files_grant_permission))
                    }
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = topPadding + 4.dp, bottom = bottomPadding),
    ) {
        item(key = "local_header") {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedFolder?.displayName ?: localFilesTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text =
                                "${stringResource(Res.string.local_files_subtitle)} · " +
                                    stringResource(Res.string.local_files_count, filteredTracks.size),
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    val activeFolder = selectedFolder
                    if (activeFolder != null && !showFoldersView) {
                        val isPinned =
                            pinnedFolders.any {
                                it.volumeName == activeFolder.volumeName && it.folderPath == activeFolder.folderPath
                            }
                        IconButton(
                            onClick = {
                                if (isPinned) {
                                    Settings.shared.unpinLocalFolder(activeFolder.volumeName, activeFolder.folderPath)
                                    Toast.makeText(context, unpinnedToastText, Toast.LENGTH_SHORT).show()
                                } else {
                                    Settings.shared.pinLocalFolder(activeFolder.volumeName, activeFolder.folderPath)
                                    Toast.makeText(context, pinnedToastText, Toast.LENGTH_SHORT).show()
                                }
                            },
                            shapes = IconButtonDefaults.shapes(),
                        ) {
                            Icon(
                                imageVector = LuctifyIcons.Filled.PushPin,
                                contentDescription =
                                    stringResource(
                                        if (isPinned) Res.string.local_files_unpin_from_home else Res.string.local_files_pin_to_home,
                                    ),
                                tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (filteredSongs.isNotEmpty() && !showFoldersView) {
                        FilledTonalButton(
                            onClick = {
                                playerConnection?.playQueue(
                                    songs = filteredSongs,
                                    startIndex = 0,
                                    queueTitle = selectedFolder?.displayName ?: localFilesTitle,
                                    finite = true,
                                )
                            },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier.height(36.dp),
                        ) {
                            Icon(
                                imageVector = LuctifyIcons.Rounded.PlayArrow,
                                contentDescription = stringResource(Res.string.local_files_play_all),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(
                            onClick = {
                                playerConnection?.shuffleQueue(
                                    songs = filteredSongs,
                                    queueTitle = selectedFolder?.displayName ?: localFilesTitle,
                                )
                            },
                            shapes = IconButtonDefaults.shapes(),
                        ) {
                            Icon(
                                imageVector = LuctifyIcons.Rounded.Shuffle,
                                contentDescription = stringResource(Res.string.shuffle),
                            )
                        }
                    }
                    IconButton(
                        onClick = ::scanDeviceAudio,
                        enabled = !isScanning,
                        shapes = IconButtonDefaults.shapes(),
                    ) {
                        Icon(
                            imageVector = LuctifyIcons.Outlined.Refresh,
                            contentDescription = stringResource(Res.string.local_files_rescan),
                        )
                    }
                }

                OutlinedTextField(
                    state = searchState,
                    placeholder = { Text(stringResource(Res.string.local_files_search_hint), fontSize = 14.sp) },
                    leadingIcon = {
                        Icon(
                            imageVector = LuctifyIcons.Outlined.Search,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                    },
                    lineLimits = TextFieldLineLimits.SingleLine,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth(),
                )

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    item(key = "filter_all") {
                        FilterChip(
                            selected = !showFoldersView && selectedFolder == null && storageFilter == LocalStorageFilter.ALL,
                            onClick = {
                                showFoldersView = false
                                selectedFolder = null
                                storageFilter = LocalStorageFilter.ALL
                            },
                            label = { Text(stringResource(Res.string.local_files_filter_all), fontSize = 13.sp) },
                            shape = CircleShape,
                            modifier = Modifier.height(36.dp),
                        )
                    }
                    item(key = "filter_internal") {
                        FilterChip(
                            selected = !showFoldersView && selectedFolder == null && storageFilter == LocalStorageFilter.INTERNAL,
                            onClick = {
                                showFoldersView = false
                                selectedFolder = null
                                storageFilter = LocalStorageFilter.INTERNAL
                            },
                            label = { Text(stringResource(Res.string.local_files_filter_internal), fontSize = 13.sp) },
                            shape = CircleShape,
                            modifier = Modifier.height(36.dp),
                        )
                    }
                    if (hasSdCardTracks) {
                        item(key = "filter_sd") {
                            FilterChip(
                                selected = !showFoldersView && selectedFolder == null && storageFilter == LocalStorageFilter.SD_CARD,
                                onClick = {
                                    showFoldersView = false
                                    selectedFolder = null
                                    storageFilter = LocalStorageFilter.SD_CARD
                                },
                                label = { Text(stringResource(Res.string.local_files_sd_card), fontSize = 13.sp) },
                                shape = CircleShape,
                                modifier = Modifier.height(36.dp),
                            )
                        }
                    }
                    item(key = "filter_folders") {
                        FilterChip(
                            selected = showFoldersView || selectedFolder != null,
                            onClick = {
                                if (selectedFolder != null) {
                                    selectedFolder = null
                                    showFoldersView = true
                                } else {
                                    showFoldersView = !showFoldersView
                                }
                            },
                            label = { Text(stringResource(Res.string.local_files_folders), fontSize = 13.sp) },
                            shape = CircleShape,
                            modifier = Modifier.height(36.dp),
                        )
                    }
                    if (!showFoldersView) {
                        item(key = "sort_chip") {
                            val sortLabel =
                                when (sortMode) {
                                    LocalSortMode.TITLE -> stringResource(Res.string.local_files_sort_title)
                                    LocalSortMode.ARTIST -> stringResource(Res.string.local_files_sort_artist)
                                    LocalSortMode.DURATION -> stringResource(Res.string.local_files_sort_duration)
                                }
                            FilterChip(
                                selected = sortMode != LocalSortMode.TITLE,
                                onClick = {
                                    sortMode =
                                        when (sortMode) {
                                            LocalSortMode.TITLE -> LocalSortMode.ARTIST
                                            LocalSortMode.ARTIST -> LocalSortMode.DURATION
                                            LocalSortMode.DURATION -> LocalSortMode.TITLE
                                        }
                                },
                                label = { Text(sortLabel, fontSize = 13.sp) },
                                shape = CircleShape,
                                modifier = Modifier.height(36.dp),
                            )
                        }
                    }
                }
            }
        }

        if (isScanning) {
            item(key = "local_loading") {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
        } else if (showFoldersView) {
            if (folderGroups.isEmpty()) {
                item(key = "local_folders_empty") {
                    Text(
                        text = stringResource(Res.string.local_files_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 48.dp),
                    )
                }
            } else {
                itemsIndexed(
                    items = folderGroups,
                    key = { _, entry -> "folder_${entry.key.volumeName}_${entry.key.folderPath}" },
                ) { _, entry ->
                    val folderKey = entry.key
                    val folderTracks = entry.value
                    val isSdFolder = folderKey.isSdCard
                    val isPinned =
                        pinnedFolders.any {
                            it.volumeName == folderKey.volumeName && it.folderPath == folderKey.folderPath
                        }
                    var folderMenuExpanded by remember { mutableStateOf(false) }
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 2.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(role = Role.Button) {
                                    selectedFolder = folderKey
                                    showFoldersView = false
                                }.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = LuctifyIcons.Outlined.Storage,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = folderKey.folderPath,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = stringResource(Res.string.local_files_count, folderTracks.size),
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (isSdFolder) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                    ) {
                                        Text(
                                            text = stringResource(Res.string.local_files_sd_card),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                        )
                                    }
                                }
                            }
                        }
                        Box {
                            IconButton(
                                onClick = { folderMenuExpanded = true },
                                shapes = IconButtonDefaults.shapes(),
                            ) {
                                Icon(
                                    imageVector = LuctifyIcons.Outlined.MoreVert,
                                    contentDescription = stringResource(Res.string.more_options),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            DropdownMenu(
                                expanded = folderMenuExpanded,
                                onDismissRequest = { folderMenuExpanded = false },
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            stringResource(
                                                if (isPinned) {
                                                    Res.string.local_files_unpin_from_home
                                                } else {
                                                    Res.string.local_files_pin_to_home
                                                },
                                            ),
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = LuctifyIcons.Filled.PushPin,
                                            contentDescription = null,
                                        )
                                    },
                                    onClick = {
                                        folderMenuExpanded = false
                                        if (isPinned) {
                                            Settings.shared.unpinLocalFolder(folderKey.volumeName, folderKey.folderPath)
                                            Toast.makeText(context, unpinnedToastText, Toast.LENGTH_SHORT).show()
                                        } else {
                                            Settings.shared.pinLocalFolder(folderKey.volumeName, folderKey.folderPath)
                                            Toast.makeText(context, pinnedToastText, Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(Res.string.local_files_play_all)) },
                                    leadingIcon = {
                                        Icon(LuctifyIcons.Rounded.PlayArrow, contentDescription = null)
                                    },
                                    onClick = {
                                        folderMenuExpanded = false
                                        val (songs, startIndex) = buildFolderQueue(folderTracks)
                                        if (songs.isNotEmpty()) {
                                            playerConnection?.playQueue(
                                                songs = songs,
                                                startIndex = startIndex,
                                                queueTitle = folderKey.displayName,
                                                finite = true,
                                            )
                                        }
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(Res.string.shuffle)) },
                                    leadingIcon = {
                                        Icon(LuctifyIcons.Rounded.Shuffle, contentDescription = null)
                                    },
                                    onClick = {
                                        folderMenuExpanded = false
                                        val (songs, _) = buildFolderQueue(folderTracks)
                                        if (songs.isNotEmpty()) {
                                            playerConnection?.shuffleQueue(
                                                songs = songs,
                                                queueTitle = folderKey.displayName,
                                            )
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        } else if (filteredTracks.isEmpty()) {
            item(key = "local_empty") {
                Text(
                    text = stringResource(Res.string.local_files_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 48.dp),
                )
            }
        } else {
            itemsIndexed(
                items = filteredTracks,
                key = { _, track -> track.song.id },
            ) { index, track ->
                val isCurrent = currentSongId == track.song.id
                LocalAudioTrackRow(
                    track = track,
                    isCurrent = isCurrent,
                    onClick = {
                        playerConnection?.playQueue(
                            songs = filteredSongs,
                            startIndex = index,
                            queueTitle = localFilesTitle,
                            finite = true,
                        )
                    },
                    onPlayNext = { playerConnection?.playNext(track.song) },
                    onAddToQueue = { playerConnection?.addToQueue(track.song) },
                    onExcludeFolder =
                        track.folderPath?.takeIf { it.isNotBlank() }?.let { folder ->
                            {
                                val updated = (excludedPaths + folder).distinct().joinToString("\n")
                                Settings.shared.localFilesExcludedPaths = updated
                                Toast.makeText(
                                    context,
                                    excludedToastFormat.format(folder),
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        },
                    onShowInfo = { infoTrack = track },
                )
            }
        }
    }

    PopupVisibility(visible = infoTrack != null) {
        val track = infoTrack ?: return@PopupVisibility
        AlertDialog(
            onDismissRequest = { infoTrack = null },
            title = { Text(stringResource(Res.string.local_files_file_info)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = track.song.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = track.song.artists.joinToString { it.name },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    track.folderPath?.takeIf { it.isNotBlank() }?.let { folder ->
                        Text(
                            text = "${stringResource(Res.string.local_files_folder_label)}: $folder",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text =
                            "${stringResource(Res.string.local_files_storage_label)}: " +
                                stringResource(
                                    if (track.isSdCard) Res.string.local_files_sd_card else Res.string.local_files_filter_internal,
                                ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { infoTrack = null }, shapes = ButtonDefaults.shapes()) {
                    Text(stringResource(Res.string.close))
                }
            },
        )
    }
}

@Composable
private fun LocalAudioTrackRow(
    track: LocalAudioTrack,
    isCurrent: Boolean,
    onClick: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onExcludeFolder: (() -> Unit)?,
    onShowInfo: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val artistText = track.song.artists.joinToString { it.name }
    val durationText = formatLocalDuration(track.song.duration)
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 2.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    if (isCurrent) {
                        colorScheme.secondaryContainer.copy(alpha = 0.55f)
                    } else {
                        colorScheme.surface.copy(alpha = 0f)
                    },
                ).clickable(role = Role.Button, onClick = onClick)
                .padding(start = 8.dp, top = 8.dp, bottom = 8.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            if (!track.song.thumbnail.isNullOrBlank()) {
                AsyncImage(
                    url = track.song.thumbnail,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)),
                    shape = RoundedCornerShape(12.dp),
                )
            } else {
                Icon(
                    imageVector = LuctifyIcons.Outlined.MusicNote,
                    contentDescription = null,
                    tint = colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = track.song.title,
                fontSize = 15.sp,
                fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                color = if (isCurrent) colorScheme.primary else colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = listOfNotNull(artistText.takeIf { it.isNotBlank() }, durationText).joinToString(" · "),
                    fontSize = 13.sp,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (track.isSdCard) {
                    Surface(
                        shape = CircleShape,
                        color = colorScheme.tertiaryContainer,
                        contentColor = colorScheme.onTertiaryContainer,
                    ) {
                        Text(
                            text = stringResource(Res.string.local_files_sd_card),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                        )
                    }
                }
            }
        }

        Box {
            IconButton(
                onClick = { menuExpanded = true },
                shapes = IconButtonDefaults.shapes(),
            ) {
                Icon(
                    imageVector = LuctifyIcons.Outlined.MoreVert,
                    contentDescription = stringResource(Res.string.more_options),
                    tint = colorScheme.onSurfaceVariant,
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.play_next)) },
                    leadingIcon = { Icon(LuctifyIcons.AutoMirrored.Filled.PlaylistPlay, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onPlayNext()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.add_to_queue)) },
                    leadingIcon = { Icon(LuctifyIcons.AutoMirrored.Outlined.QueueMusic, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onAddToQueue()
                    },
                )
                if (onExcludeFolder != null) {
                    DropdownMenuItem(
                        text = { Text(stringResource(Res.string.local_files_exclude_folder)) },
                        leadingIcon = { Icon(LuctifyIcons.Outlined.Block, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onExcludeFolder()
                        },
                    )
                }
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.local_files_file_info)) },
                    leadingIcon = { Icon(LuctifyIcons.Outlined.Info, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onShowInfo()
                    },
                )
            }
        }
    }
}

private fun formatLocalDuration(durationMs: Long?): String? {
    val totalSeconds = (durationMs ?: return null) / 1000L
    if (totalSeconds <= 0L) return null
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.getDefault(), "%d:%02d", minutes, seconds)
}
