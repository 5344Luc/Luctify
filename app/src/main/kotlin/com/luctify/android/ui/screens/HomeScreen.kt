/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.luctify.android.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.luctify.android.LocalMiniPlayerBottomInset
import com.luctify.android.LocalStartupPresentation
import com.luctify.android.playback.LocalPlayerConnection
import com.luctify.android.ui.component.AdaptiveModalBottomSheet
import com.luctify.android.ui.component.tabContentTopPadding
import com.luctify.android.ui.components.ErrorBox
import com.luctify.android.ui.components.handleItemClick
import com.luctify.android.ui.utils.playSong
import com.luctify.android.viewmodels.HomeViewModel
import com.luctify.shared.db.MusicDatabase
import com.luctify.shared.generated.resources.Res
import com.luctify.shared.generated.resources.error_occurred
import com.luctify.shared.generated.resources.home_customize_title
import com.luctify.shared.generated.resources.home_load_failed
import com.luctify.shared.generated.resources.home_offline_empty
import com.luctify.shared.generated.resources.home_order_discover_first
import com.luctify.shared.generated.resources.home_order_discover_first_desc
import com.luctify.shared.generated.resources.home_order_my_music_first
import com.luctify.shared.generated.resources.home_order_my_music_first_desc
import com.luctify.shared.generated.resources.home_pinned_folder_sd_unavailable
import com.luctify.shared.generated.resources.home_pinned_folder_unavailable
import com.luctify.shared.generated.resources.local_files_count
import com.luctify.shared.generated.resources.local_files_filter_internal
import com.luctify.shared.generated.resources.local_files_sd_card
import com.luctify.shared.generated.resources.no_playable_items
import com.luctify.shared.generated.resources.pin_to_speed_dial
import com.luctify.shared.generated.resources.player_not_ready
import com.luctify.shared.generated.resources.profile
import com.luctify.shared.generated.resources.recognize_music
import com.luctify.shared.generated.resources.refresh
import com.luctify.shared.generated.resources.refreshing
import com.luctify.shared.generated.resources.settings
import com.luctify.shared.generated.resources.shuffle
import com.luctify.shared.generated.resources.try_again
import com.luctify.shared.generated.resources.unknown
import com.luctify.shared.generated.resources.unpin_from_speed_dial
import com.luctify.shared.generated.resources.wrapped_chip
import com.luctify.shared.settings.HomeContentOrder
import com.luctify.shared.settings.Settings
import com.luctify.shared.settings.parseExcludedLocalPaths
import com.luctify.shared.settings.parsePinnedLocalFolders
import com.luctify.shared.ui.screens.PinnedLocalFolderUi
import com.luctify.shared.model.BrowseItem
import com.luctify.shared.model.Chip
import com.luctify.shared.model.SongItem
import com.luctify.shared.model.YTItem
import com.luctify.shared.model.isAvailableOffline
import com.luctify.shared.settings.LibraryFilterType
import com.luctify.shared.ui.LocalIsTv
import com.luctify.shared.ui.components.HomeLoadingPlaceholder
import com.luctify.shared.ui.components.LocalProfileAvatar
import com.luctify.shared.ui.components.LuctifyPulseCard
import com.luctify.shared.ui.components.PopupVisibility
import com.luctify.shared.ui.components.RefreshIndicator
import com.luctify.shared.ui.components.images.AsyncImage
import com.luctify.shared.ui.icons.LuctifyIcons
import com.luctify.shared.ui.navigation.LocalRootContentActive
import com.luctify.shared.ui.screens.HomeContent
import com.luctify.shared.ui.screens.HomeShelf
import com.luctify.shared.ui.screens.homeContentText
import com.luctify.shared.ui.tv.RequestTvFocus
import com.luctify.shared.ui.tv.tvFocusHighlight
import com.luctify.shared.youtube.playback.PlaybackNetworkStateStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.stringResource
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalFoundationApi::class,
    ExperimentalMaterial3ExpressiveApi::class,
)
@Composable
fun HomeScreen(
    onNavigateToAlbum: (String) -> Unit = {},
    onNavigateToArtist: (String) -> Unit = {},
    onNavigateToPlaylist: (String, String?) -> Unit = { _, _ -> },
    onNavigateToPodcast: (String) -> Unit = {},
    onNavigateToRecognition: () -> Unit = {},
    onNavigateToWrapped: () -> Unit = {},
    onNavigateToBrowse: (String, String?, String) -> Unit = { _, _, _ -> },
    onNavigateToVideoBrowse: (String, String?, String) -> Unit = onNavigateToBrowse,
    onNavigateToHomeSection: (HomeShelf) -> Unit = {},
    onNavigateToLibrary: (LibraryFilterType?) -> Unit = {},
    onNavigateToLocalFolder: (LocalFolderKey) -> Unit = {},
    floatingActionsBottomInset: State<Dp>,
    scrollToTopEvents: Flow<Long> = emptyFlow(),
    viewModel: HomeViewModel = koinViewModel<HomeViewModel>(),
) {
    val playerNotReadyText = stringResource(Res.string.player_not_ready)
    val noPlayableItemsText = stringResource(Res.string.no_playable_items)
    val shuffleText = stringResource(Res.string.shuffle)

    val rootActive = LocalRootContentActive.current
    val context = LocalContext.current
    val uiState by viewModel.shared.uiState.collectAsStateWithLifecycle()
    val startupPresentation = LocalStartupPresentation.current
    SideEffect { startupPresentation?.homeCacheReady = !uiState.isRestoringCache }
    val playerConnection = LocalPlayerConnection.current
    val currentSong = playerConnection?.currentSong?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(null) }
    val isPlaying = playerConnection?.isPlaying?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(false) }
    val database: MusicDatabase = koinInject()
    val scope = rememberCoroutineScope()
    val networkState by PlaybackNetworkStateStore.state.collectAsStateWithLifecycle()
    val cachedSongIds by remember(database) {
        database
            .dao()
            .cachedAudioIds()
            .map { it.toSet() }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = emptySet())
    val isOffline = !networkState.connected
    val isHomeItemEnabled: (YTItem) -> Boolean = { item ->
        !isOffline || item.isAvailableOffline(cachedSongIds)
    }

    val listState = rememberLazyListState()

    var lastScrollToTopEvent by rememberSaveable { mutableLongStateOf(-1L) }
    LaunchedEffect(scrollToTopEvents) {
        scrollToTopEvents.collect { event ->
            if (event != lastScrollToTopEvent) {
                lastScrollToTopEvent = event
                listState.scrollToItem(0)
            }
        }
    }

    var selectedMenuItem by remember { mutableStateOf<YTItem?>(null) }
    var showSpeedDialSurpriseMenu by remember { mutableStateOf(false) }
    var showCustomizeHomeSheet by remember { mutableStateOf(false) }
    var isRefreshing by remember { mutableStateOf(false) }

    val unknownLabel = stringResource(Res.string.unknown)
    val internalStorageLabel = stringResource(Res.string.local_files_filter_internal)
    val sdCardLabel = stringResource(Res.string.local_files_sd_card)
    val sdUnavailableLabel = stringResource(Res.string.home_pinned_folder_sd_unavailable)
    val folderUnavailableLabel = stringResource(Res.string.home_pinned_folder_unavailable)
    val pinnedFoldersRaw = Settings.shared.pinnedLocalFolders
    val pinnedFolders = remember(pinnedFoldersRaw) { parsePinnedLocalFolders(pinnedFoldersRaw) }
    val excludedPathsRaw = Settings.shared.localFilesExcludedPaths
    val excludedPaths = remember(excludedPathsRaw) { parseExcludedLocalPaths(excludedPathsRaw) }
    val homeOrder = Settings.shared.homeContentOrder

    var localTracks by remember { mutableStateOf<List<LocalAudioTrack>>(emptyList()) }
    var mountedVolumes by remember { mutableStateOf<Set<String>>(emptySet()) }
    var localScanTrigger by remember { mutableLongStateOf(0L) }

    LaunchedEffect(pinnedFolders, excludedPaths, localScanTrigger, rootActive) {
        if (pinnedFolders.isEmpty()) {
            localTracks = emptyList()
            mountedVolumes = emptySet()
        } else {
            mountedVolumes = getMountedMediaVolumes(context)
            localTracks = queryAllLocalAudioTracks(context, unknownLabel, excludedPaths)
        }
    }

    val pinnedFolderUiItems =
        pinnedFolders.map { pin ->
            val volumeMounted = pin.volumeName in mountedVolumes
            val isSd = isSdCardVolume(pin.volumeName)
            val tracks = resolveFolderTracks(localTracks, pin.volumeName, pin.folderPath)
            val available = volumeMounted && tracks.isNotEmpty()
            val subtitle =
                when {
                    !volumeMounted && isSd -> sdUnavailableLabel
                    !available -> folderUnavailableLabel
                    else -> {
                        val storageLabel = if (isSd) sdCardLabel else internalStorageLabel
                        "$storageLabel · ${stringResource(Res.string.local_files_count, tracks.size)}"
                    }
                }
            PinnedLocalFolderUi(
                volumeName = pin.volumeName,
                folderPath = pin.folderPath,
                displayName = folderDisplayName(pin.folderPath),
                subtitle = subtitle,
                isAvailable = available,
            )
        }
    val showTopRefreshIndicator = isRefreshing || uiState.isRefreshing
    val isTv = LocalIsTv.current
    var showFloatingActions by remember { mutableStateOf(true) }
    val fabNestedScrollConnection =
        remember {
            object : NestedScrollConnection {
                override fun onPreScroll(
                    available: Offset,
                    source: NestedScrollSource,
                ): Offset {
                    if (source == NestedScrollSource.UserInput) {
                        when {
                            available.y < -1f -> showFloatingActions = false
                            available.y > 1f -> showFloatingActions = true
                        }
                    }
                    return Offset.Zero
                }
            }
        }

    val selectedChip = uiState.selectedChip

    val miniPlayerInset = LocalMiniPlayerBottomInset.current
    val enablePullToRefresh = !isTv
    val topPadding = tabContentTopPadding()

    val initialTvFocusRequester = remember { FocusRequester() }
    RequestTvFocus(initialTvFocusRequester, enabled = rootActive && !showTopRefreshIndicator)

    fun shuffleHomeContent() {
        if (playerConnection == null) {
            Toast.makeText(context, playerNotReadyText, Toast.LENGTH_SHORT).show()
            return
        }
        val songs = uiState.loadedHomeSongs().filter(isHomeItemEnabled)
        if (songs.isEmpty()) {
            Toast.makeText(context, noPlayableItemsText, Toast.LENGTH_SHORT).show()
            return
        }
        playerConnection.shuffleQueue(
            songs,
            queueTitle = shuffleText,
        )
    }

    val homeContent: @Composable () -> Unit = {
        val sharedText = homeContentText()
        val onHomeItemClick: (YTItem) -> Unit = { item ->
            handleItemClick(
                item,
                onNavigateToAlbum,
                onNavigateToArtist,
                onNavigateToPlaylist,
                onNavigateToPodcast,
                playerConnection,
                scope,
                onNavigateToBrowse,
                startVideo = false,
            )
        }
        HomeContent(
            uiState = uiState,
            shelfCache = viewModel.shared.shelfCache,
            onLoadMore = viewModel.shared::loadMoreSections,
            text = sharedText,
            onVideoItemClick = { item ->
                when (item) {
                    is SongItem -> playSong(item, playerConnection, scope)
                    is BrowseItem -> onNavigateToVideoBrowse(item.id, item.params, item.title)
                    else -> Unit
                }
            },
            onItemClick = onHomeItemClick,
            onSpeedDialItemClick = { item ->
                if (item is SongItem) {
                    playerConnection?.startRadio(item)
                } else {
                    onHomeItemClick(item)
                }
            },
            onItemLongClick = { selectedMenuItem = it },
            onShuffleSongs = { songs -> playerConnection?.shuffleQueue(songs, queueTitle = sharedText.shuffle) },
            onPlaySongs = { songs -> playerConnection?.playQueue(songs, queueTitle = sharedText.quickPicks) },
            onLibraryClick = onNavigateToLibrary,
            onLocalShelfClick = onNavigateToHomeSection,
            onArtistClick = { artistId -> onNavigateToArtist(artistId) },
            onPlayAlbum = { album ->
                playerConnection?.playAlbum(album.id, album.title)
            },
            isItemEnabled = isHomeItemEnabled,
            onShowSurpriseMenu = { showSpeedDialSurpriseMenu = true },
            currentSongId = remember(currentSong) { derivedStateOf { currentSong.value?.id } },
            isPlaying = isPlaying,
            speedDialSurpriseAtEndOfFirstPage = true,
            pinnedFolders = pinnedFolderUiItems,
            homeOrder = homeOrder,
            onPinnedFolderClick = { folder ->
                onNavigateToLocalFolder(LocalFolderKey(folder.volumeName, folder.folderPath))
            },
            onPinnedFolderPlay = { folder ->
                if (playerConnection == null) {
                    Toast.makeText(context, playerNotReadyText, Toast.LENGTH_SHORT).show()
                } else {
                    val folderTracks = resolveFolderTracks(localTracks, folder.volumeName, folder.folderPath)
                    val (songs, startIndex) = buildFolderQueue(folderTracks)
                    if (songs.isEmpty()) {
                        Toast.makeText(context, noPlayableItemsText, Toast.LENGTH_SHORT).show()
                    } else {
                        playerConnection.playQueue(
                            songs = songs,
                            startIndex = startIndex,
                            queueTitle = folder.displayName,
                            finite = true,
                        )
                    }
                }
            },
            listState = listState,
            contentPadding =
                PaddingValues(
                    top = topPadding,
                    bottom = miniPlayerInset + 16.dp,
                ),
            modifier =
                Modifier
                    .fillMaxSize()
                    .onGloballyPositioned {
                        startupPresentation?.homeLaidOut = true
                    }.focusGroup()
                    .focusRestorer(),
            header = { horizontalShelves ->
                if (isTv) {
                    item(key = "tv_refresh") {
                        Button(
                            onClick = {
                                isRefreshing = true
                                viewModel.shared.refresh { isRefreshing = false }
                            },
                            enabled = rootActive && !showTopRefreshIndicator,
                            modifier =
                                Modifier
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                                    .focusRequester(initialTvFocusRequester)
                                    .tvFocusHighlight(),
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Text(stringResource(if (showTopRefreshIndicator) Res.string.refreshing else Res.string.refresh))
                        }
                    }
                }
                when {
                    uiState.showLoadingPlaceholder -> {
                        item(key = "home_loading") {
                            HomeLoadingPlaceholder(horizontalShelves = horizontalShelves)
                        }
                    }

                    isOffline && uiState.hasNoHomeContent() && pinnedFolderUiItems.isEmpty() -> {
                        item(key = "home_offline") {
                            Text(stringResource(Res.string.home_offline_empty), modifier = Modifier.padding(24.dp))
                        }
                    }

                    !isOffline && uiState.error != null -> {
                        item {
                            Column(
                                modifier = Modifier.padding(16.dp),
                            ) {
                                Text(stringResource(Res.string.error_occurred))
                                ErrorBox(stringResource(Res.string.home_load_failed))
                                TextButton(onClick = { viewModel.shared.refresh {} }, shapes = ButtonDefaults.shapes()) {
                                    Text(stringResource(Res.string.try_again))
                                }
                            }
                        }
                    }

                    else -> {
                        if (!isOffline) {
                            item(key = "luctify_pulse_hero") {
                                LuctifyPulseCard(
                                    selectedMood = selectedChip?.title,
                                    onPlayPulse = ::shuffleHomeContent,
                                    onRecognizeMusic = onNavigateToRecognition.takeUnless { isTv },
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }
                if (!isTv && pinnedFolderUiItems.isNotEmpty()) {
                    item(key = "home_customize_order_action") {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            TextButton(
                                onClick = { showCustomizeHomeSheet = true },
                                shapes = ButtonDefaults.shapes(),
                            ) {
                                Text(stringResource(Res.string.home_customize_title))
                            }
                        }
                    }
                }
            },
        )
    }

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .nestedScroll(fabNestedScrollConnection),
    ) {
        if (enablePullToRefresh) {
            val pullToRefreshState = rememberPullToRefreshState()
            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = {
                    isRefreshing = true
                    localScanTrigger++
                    viewModel.shared.refresh { isRefreshing = false }
                },
                state = pullToRefreshState,
                indicator = {
                    RefreshIndicator(
                        state = pullToRefreshState,
                        isRefreshing = isRefreshing,
                        modifier =
                            Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = topPadding),
                    )
                },
                modifier = Modifier.fillMaxSize(),
            ) {
                homeContent()
            }
        } else {
            homeContent()
        }

        if (!isTv) {
            HomeFloatingActions(
                visible = LocalIsTv.current || showFloatingActions,
                bottomInset = floatingActionsBottomInset.value,
                onRecognizeClick = onNavigateToRecognition,
                onShuffleClick = ::shuffleHomeContent,
                modifier = Modifier.align(Alignment.BottomEnd),
            )
        }
    }

    HomeItemMenu(
        selectedItem = selectedMenuItem,
        onDismiss = { selectedMenuItem = null },
        onNavigateToAlbum = onNavigateToAlbum,
        onNavigateToArtist = onNavigateToArtist,
        onNavigateToPodcast = onNavigateToPodcast,
        onSongMetadataUpdated = viewModel.shared::updateSongMetadata,
        active = rootActive,
    )

    PopupVisibility(visible = rootActive && showSpeedDialSurpriseMenu) {
        HomeSpeedDialSurpriseMenu(
            isPinned = uiState.speedDialSurprisePinned,
            onDismiss = { showSpeedDialSurpriseMenu = false },
            onSetPinned = viewModel.shared::setSpeedDialSurprisePinned,
        )
    }

    PopupVisibility(visible = rootActive && showCustomizeHomeSheet) {
        CustomizeHomeOrderSheet(
            selectedOrder = homeOrder,
            onSelectOrder = { order ->
                Settings.shared.homeContentOrder = order
                showCustomizeHomeSheet = false
            },
            onDismiss = { showCustomizeHomeSheet = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomizeHomeOrderSheet(
    selectedOrder: HomeContentOrder,
    onSelectOrder: (HomeContentOrder) -> Unit,
    onDismiss: () -> Unit,
) {
    AdaptiveModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
        ) {
            Text(
                text = stringResource(Res.string.home_customize_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
            )
            HorizontalDivider()
            ListItem(
                headlineContent = { Text(stringResource(Res.string.home_order_my_music_first)) },
                supportingContent = { Text(stringResource(Res.string.home_order_my_music_first_desc)) },
                trailingContent = {
                    if (selectedOrder == HomeContentOrder.MY_MUSIC_FIRST) {
                        Icon(
                            imageVector = LuctifyIcons.Filled.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.RadioButton) {
                            onSelectOrder(HomeContentOrder.MY_MUSIC_FIRST)
                        },
            )
            ListItem(
                headlineContent = { Text(stringResource(Res.string.home_order_discover_first)) },
                supportingContent = { Text(stringResource(Res.string.home_order_discover_first_desc)) },
                trailingContent = {
                    if (selectedOrder == HomeContentOrder.DISCOVER_FIRST) {
                        Icon(
                            imageVector = LuctifyIcons.Filled.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.RadioButton) {
                            onSelectOrder(HomeContentOrder.DISCOVER_FIRST)
                        },
            )
        }
    }
}

@Composable
private fun HomeFloatingActions(
    visible: Boolean,
    bottomInset: Dp,
    onRecognizeClick: () -> Unit,
    onShuffleClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier.padding(bottom = bottomInset),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SmallFloatingActionButton(
                onClick = onRecognizeClick,
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Icon(
                    imageVector = LuctifyIcons.Outlined.AudioCapture,
                    contentDescription = stringResource(Res.string.recognize_music),
                )
            }
            FloatingActionButton(
                onClick = onShuffleClick,
                shape = RoundedCornerShape(16.dp),
            ) {
                Icon(
                    imageVector = LuctifyIcons.Rounded.Shuffle,
                    contentDescription = stringResource(Res.string.shuffle),
                )
            }
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun HomeSpeedDialSurpriseMenu(
    isPinned: Boolean,
    onDismiss: () -> Unit,
    onSetPinned: (Boolean) -> Unit,
) {
    AdaptiveModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text(
                text = stringResource(Res.string.shuffle),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )
            ListItem(
                leadingContent = {
                    Icon(
                        if (isPinned) LuctifyIcons.Outlined.KeepOff else LuctifyIcons.Filled.PushPin,
                        contentDescription = null,
                    )
                },
                modifier =
                    Modifier.clickable {
                        onSetPinned(!isPinned)
                        onDismiss()
                    },
            ) {
                Text(stringResource(if (isPinned) Res.string.unpin_from_speed_dial else Res.string.pin_to_speed_dial))
            }
        }
    }
}

@Composable
internal fun HomeTopBar(
    chips: List<Chip>,
    selectedChip: Chip?,
    onProfileClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onWrappedClick: () -> Unit,
    onChipClick: (Chip) -> Unit,
    modifier: Modifier = Modifier,
    profileImageUrl: String? = null,
    isWrappedSelected: Boolean = false,
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .background(colorScheme.surface.copy(alpha = 0.72f))
                .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HomeTopBarProfileButton(
                onClick = onProfileClick,
                contentDescription = stringResource(Res.string.profile),
                profileImageUrl = profileImageUrl,
            )
            HomeTopBarCircleButton(
                onClick = onSettingsClick,
                contentDescription = stringResource(Res.string.settings),
                icon = LuctifyIcons.Outlined.Settings,
            )
            Box(
                modifier =
                    Modifier
                        .width(1.dp)
                        .height(22.dp)
                        .background(colorScheme.onSurface.copy(alpha = 0.18f)),
            )
            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                item(key = "wrapped_chip") {
                    Surface(
                        onClick = onWrappedClick,
                        modifier = Modifier.height(36.dp),
                        shape = CircleShape,
                        color = if (isWrappedSelected) colorScheme.primary else colorScheme.primaryContainer,
                        contentColor = if (isWrappedSelected) colorScheme.onPrimary else colorScheme.onPrimaryContainer,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = LuctifyIcons.Outlined.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = stringResource(Res.string.wrapped_chip),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                itemsIndexed(
                    items = chips,
                    key = { index, chip -> "${index}_${chip.params.orEmpty()}_${chip.title}" },
                ) { _, chip ->
                    val isSelected = chip == selectedChip
                    Surface(
                        onClick = { onChipClick(chip) },
                        modifier = Modifier.height(36.dp),
                        shape = CircleShape,
                        color = if (isSelected) colorScheme.secondaryContainer else colorScheme.surfaceContainerHigh,
                        contentColor = if (isSelected) colorScheme.onSecondaryContainer else colorScheme.onSurface,
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = chip.title,
                                fontSize = 14.sp,
                                fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
        HorizontalDivider(
            thickness = 0.5.dp,
            color = colorScheme.onSurface.copy(alpha = 0.08f),
        )
    }
}

@Composable
private fun HomeTopBarProfileButton(
    onClick: () -> Unit,
    contentDescription: String,
    profileImageUrl: String?,
) {
    LocalProfileAvatar(
        avatarUri = profileImageUrl,
        contentDescription = contentDescription,
        fallbackIconSize = 20.dp,
        modifier =
            Modifier
                .size(38.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onClick),
    )
}

@Composable
private fun HomeTopBarCircleButton(
    onClick: () -> Unit,
    contentDescription: String,
    icon: ImageVector,
) {
    val colorScheme = MaterialTheme.colorScheme
    Box(
        modifier =
            Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(colorScheme.surfaceContainerHigh)
                .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = colorScheme.onSurface,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Preview(name = "HomeTopBar Light", showBackground = true)
@Composable
private fun HomeTopBarLightPreview() {
    MaterialTheme(colorScheme = lightColorScheme()) {
        HomeTopBar(
            chips =
                listOf(
                    Chip(title = "Energize"),
                    Chip(title = "Feel good"),
                    Chip(title = "Relax"),
                    Chip(title = "Commute"),
                ),
            selectedChip = Chip(title = "Energize"),
            onProfileClick = {},
            onSettingsClick = {},
            onWrappedClick = {},
            onChipClick = {},
        )
    }
}

@Preview(name = "HomeTopBar Dark", showBackground = true)
@Composable
private fun HomeTopBarDarkPreview() {
    MaterialTheme(colorScheme = darkColorScheme()) {
        HomeTopBar(
            chips =
                listOf(
                    Chip(title = "Energize"),
                    Chip(title = "Feel good"),
                    Chip(title = "Relax"),
                    Chip(title = "Commute"),
                ),
            selectedChip = null,
            onProfileClick = {},
            onSettingsClick = {},
            onWrappedClick = {},
            onChipClick = {},
        )
    }
}
