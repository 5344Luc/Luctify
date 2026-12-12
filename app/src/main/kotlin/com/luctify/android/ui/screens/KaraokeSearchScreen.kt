@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.luctify.android.ui.screens

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.compose.foundation.Canvas
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.luctify.android.R
import com.luctify.shared.model.SongItem
import com.luctify.shared.ui.components.images.AsyncImage
import com.luctify.shared.ui.icons.LuctifyIcons
import com.luctify.shared.youtube.playback.PlaybackNetworkStateStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private data class SearchGenre(val label: String, val artwork: Int, val terms: List<String> = listOf(label))

private val searchGenres = listOf(
    SearchGenre("OPM", R.drawable.karaoke_mix_opm, listOf("OPM", "Pinoy", "Filipino")),
    SearchGenre("Bisaya", R.drawable.karaoke_mix_bisaya, listOf("Bisaya", "Cebuano")),
    SearchGenre("90s classics", R.drawable.karaoke_mix_classics, listOf("90s", "1990s")),
    SearchGenre("Duets", R.drawable.karaoke_search_duets, listOf("Duet")),
    SearchGenre("Ballads", R.drawable.karaoke_book_moon, listOf("Ballad")),
    SearchGenre("Acoustic", R.drawable.karaoke_book_coast),
    SearchGenre("Pop", R.drawable.karaoke_book_cassette),
    SearchGenre("Rock", R.drawable.karaoke_book_stage),
)

@Composable
internal fun KaraokeSearch(
    singer: KaraokeSinger,
    downloaded: List<SongItem>,
    queuedIds: Set<String>,
    pending: Set<String>,
    guest: Boolean,
    onHistoryChange: ((KaraokeSinger) -> KaraokeSinger) -> Unit,
    onPlay: (SongItem) -> Unit,
    onQueue: (SongItem) -> Unit,
    onActions: (SongItem) -> Unit,
) {
    val network by PlaybackNetworkStateStore.state.collectAsStateWithLifecycle()
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = LocalFocusManager.current
    val requester = remember { FocusRequester() }
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var query by rememberSaveable { mutableStateOf("") }
    var submitted by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(KaraokeSearchFilter.ALL) }
    var genreName by rememberSaveable { mutableStateOf<String?>(null) }
    var showHistory by rememberSaveable { mutableStateOf(false) }
    var showGenres by rememberSaveable { mutableStateOf(false) }
    var historySettings by rememberSaveable { mutableStateOf(false) }
    var focused by remember { mutableStateOf(false) }
    var voiceMessage by remember { mutableStateOf<String?>(null) }
    var retry by remember { mutableIntStateOf(0) }
    var response by remember { mutableStateOf<Pair<String, KaraokeBrowseResult>?>(null) }
    var suggestedDiscovery by remember { mutableStateOf<List<SongItem>>(emptyList()) }
    val cache = remember { linkedMapOf<String, KaraokeBrowseResult>() }
    val term = query.trim()
    val genre = searchGenres.firstOrNull { it.label == genreName && it.label == term }
    val typing = focused && term != submitted
    val localSaved = remember(singer.favorites, singer.collections) {
        (singer.favorites + singer.collections.flatMap(KaraokeCollection::songs)).distinctBy(SongItem::id)
    }
    val local = remember(downloaded, localSaved, singer.history) {
        (downloaded + localSaved + singer.history).distinctBy(SongItem::id)
    }
    val savedIds = remember(localSaved) { localSaved.mapTo(mutableSetOf(), SongItem::id) }
    val downloadedIds = remember(downloaded) { downloaded.mapTo(mutableSetOf(), SongItem::id) }
    val historyIds = remember(singer.history) { singer.history.mapTo(mutableSetOf(), SongItem::id) }
    val favorites = remember(singer.favorites) { singer.favorites.mapTo(mutableSetOf(), SongItem::id) }
    val request = remember(term, genre) {
        when {
            term.isBlank() -> ""
            genre != null -> "${genre.terms.joinToString(" ")} karaoke"
            karaokeTitle.containsMatchIn(term) || term.contains("instrumental", true) -> term
            else -> "$term karaoke"
        }
    }
    fun jumpToStart() { scope.launch { list.scrollToItem(0) } }
    fun submit(value: String, browse: SearchGenre? = null) {
        val normalized = value.trim().take(160)
        if (normalized.isBlank()) return
        query = normalized
        submitted = normalized
        genreName = browse?.label
        voiceMessage = null
        onHistoryChange { it.recordKaraokeSearch(normalized) }
        focus.clearFocus()
        keyboard?.hide()
        jumpToStart()
    }
    fun clear() {
        query = ""
        submitted = ""
        genreName = null
        filter = KaraokeSearchFilter.ALL
        voiceMessage = null
        focus.clearFocus()
        keyboard?.hide()
        jumpToStart()
    }
    BackHandler(term.isNotBlank() && !focused, onBack = ::clear)
    val voiceLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val recognized = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.trim()
            if (recognized.isNullOrEmpty()) voiceMessage = "No speech detected. Try again or type your search."
            else {
                query = recognized.take(160)
                submitted = ""
                genreName = null
                requester.requestFocus()
                keyboard?.show()
            }
        }
    }
    fun voiceSearch() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Say a song title or artist")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }
        voiceMessage = null
        try {
            voiceLauncher.launch(intent)
        } catch (_: ActivityNotFoundException) {
            voiceMessage = "Voice search is unavailable on this device."
        } catch (_: SecurityException) {
            voiceMessage = "Voice search could not access the microphone. You can type your search."
        }
    }
    val online = network.connected && filter == KaraokeSearchFilter.ALL && request.length >= 2 && term.length >= 2
    LaunchedEffect(request, online, retry) {
        if (!online) return@LaunchedEffect
        val cached = cache[request]
        if (cached != null) {
            response = request to cached
            return@LaunchedEffect
        }
        response = null
        val currentTerm = term
        withTimeoutOrNull(350) { snapshotFlow { submitted }.first { it == currentTerm } }
        val fetched = searchKaraoke(request)
        if (!fetched.failed) {
            cache[request] = fetched
            if (cache.size > 24) cache.remove(cache.keys.first())
        }
        response = request to fetched
    }
    val remote = response?.takeIf { online && it.first == request }?.second
    val localMatches = remember(term, genre, local, filter, downloadedIds, savedIds) {
        local.filter { song ->
            val matches = genre?.terms?.any(song::matchesKaraokeSearch) ?: song.matchesKaraokeSearch(term)
            matches && when (filter) {
                KaraokeSearchFilter.ALL -> true
                KaraokeSearchFilter.DOWNLOADED -> song.id in downloadedIds
                KaraokeSearchFilter.SONGBOOK -> song.id in savedIds
            }
        }
    }
    val matches = remember(localMatches, remote, term, genre) {
        val relevant = karaokeSearchBaseQuery(term)
        (localMatches + remote?.songs.orEmpty().filter {
            it.isKaraokeSearchVersion() && (genre != null || it.matchesKaraokeSearch(relevant))
        }).distinctBy(SongItem::id)
    }
    val results = remember(term, matches, downloadedIds, savedIds, historyIds, genre) {
        karaokeSearchResults(term, matches, downloadedIds, savedIds, historyIds, genre != null)
    }
    val discovery = remember(singer, downloaded) {
        (singer.history + singer.favorites + localSaved + downloaded).distinctBy(SongItem::id)
            .filterNot(SongItem::isUnavailable).sortedByDescending { song ->
                singer.genres.count { song.matchesKaraokeSearch(it) }
            }.take(5)
    }
    val discoveryQuery = remember(singer.genres) {
        singer.genres.firstOrNull()?.let { "$it karaoke" } ?: "popular karaoke version lyrics"
    }
    LaunchedEffect(discoveryQuery, network.connected, term.isEmpty(), discovery.isEmpty()) {
        if (!network.connected || term.isNotEmpty() || discovery.isNotEmpty()) return@LaunchedEffect
        val found = cache[discoveryQuery] ?: searchKaraoke(discoveryQuery)
        if (!found.failed) {
            cache[discoveryQuery] = found
            suggestedDiscovery = found.songs.filter(SongItem::isKaraokeSearchVersion).take(5)
        }
    }
    val recommended = discovery.ifEmpty { suggestedDiscovery }
    val colors = MaterialTheme.colorScheme
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val columns = if (maxWidth >= 790.dp) 4 else if (maxWidth >= 545.dp) 3 else 2
        val short = maxHeight < 330.dp
        Column(Modifier.widthIn(max = 1120.dp).fillMaxSize().padding(horizontal = 14.dp)) {
            if (!typing && !short) SearchHeading()
            KaraokeSearchField(
                query, requester, onChange = {
                    query = it.take(160)
                    genreName = null
                    voiceMessage = null
                    if (it.isBlank()) submitted = ""
                    jumpToStart()
                },
                onFocus = { focused = it },
                onSubmit = { submit(query) },
                onClear = ::clear,
                onVoice = ::voiceSearch,
            )
            voiceMessage?.let { Text(it, color = colors.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 5.dp)) }
            if (term.isNotBlank() && !typing) {
                SearchFilters(filter) { filter = it; jumpToStart() }
            }
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth().imePadding(),
                state = list,
                contentPadding = PaddingValues(top = 7.dp, bottom = 12.dp),
            ) {
                if (!network.connected) item("offline") {
                    Text("Offline · Showing songs on this device", color = colors.onSurfaceVariant,
                        style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(vertical = 6.dp))
                }
                if (term.isBlank()) {
                    if (singer.recentSearches.isNotEmpty()) {
                        item("recent-heading") {
                            SearchSection("Recent searches") {
                                FilledTonalButton(onClick = { onHistoryChange { it.copy(recentSearches = emptyList()) } },
                                    contentPadding = PaddingValues(horizontal = 12.dp)) { Text("Clear all") }
                                IconButton(onClick = { historySettings = true }) {
                                    BookIcon(R.drawable.karaoke_symbol_more_vert, "Search history settings")
                                }
                            }
                        }
                        items(singer.recentSearches.take(if (showHistory) 30 else 3), key = { "recent:$it" }) { recent ->
                            SearchHistoryRow(recent, { submit(recent, searchGenres.firstOrNull { it.label == recent }) }) {
                                onHistoryChange { it.copy(recentSearches = it.recentSearches - recent) }
                            }
                        }
                        if (singer.recentSearches.size > 3) item("more-history") {
                            TextButton(onClick = { showHistory = !showHistory }) { Text(if (showHistory) "Show less" else "Show more") }
                        }
                    }
                    item("genre-heading") {
                        SearchSection("Browse by genre") {
                            TextButton(onClick = { showGenres = !showGenres }) { Text(if (showGenres) "Show less" else "Show all") }
                            if (singer.recentSearches.isEmpty()) IconButton(onClick = { historySettings = true }) {
                                BookIcon(R.drawable.karaoke_symbol_more_vert, "Search history settings")
                            }
                        }
                    }
                    items(searchGenres.take(if (showGenres) searchGenres.size else 4).chunked(columns), key = { it.first().label }) { row ->
                        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            row.forEach { category -> SearchGenreCard(category, Modifier.weight(1f)) { submit(category.label, category) } }
                            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                    if (recommended.isNotEmpty()) {
                        item("discovery-heading") { SearchSection("For you") }
                        items(recommended, key = { "recommended:${it.id}" }) { song ->
                            SearchResultRow(song, downloadedIds, pending, onActions, onQueue, compact = true)
                        }
                    }
                } else if (typing) {
                    item("submit") {
                        SearchSuggestion(term, "Search karaoke", R.drawable.karaoke_symbol_search) { submit(term) }
                    }
                    val recentMatches = singer.recentSearches.filter { !it.equals(term, true) && it.contains(term, true) }.take(3)
                    items(recentMatches, key = { "suggested:$it" }) { recent ->
                        SearchHistoryRow(recent, { submit(recent) }) { onHistoryChange { it.copy(recentSearches = it.recentSearches - recent) } }
                    }
                    items(matches.take(8), key = { "live:${it.id}" }) { song ->
                        val credit = karaokeSearchCredit(song)
                        SearchSuggestion(credit.title, searchResultSubtitle(credit),
                            when (song.id) {
                                in downloadedIds -> R.drawable.karaoke_symbol_download_done
                                in savedIds -> R.drawable.karaoke_symbol_menu_book
                                else -> R.drawable.karaoke_symbol_search
                            }) { onActions(song) }
                    }
                } else {
                    results.top?.let { top ->
                        item("top-heading") { SearchSection("Top match") }
                        item("top") {
                            val status = when (top.id) {
                                in downloadedIds -> "Downloaded"
                                in favorites -> "Favorite"
                                in savedIds -> "In Songbook"
                                in queuedIds -> "Already queued"
                                in historyIds -> "Previously sung"
                                else -> null
                            }
                            SearchTopMatch(top, status, guest, { onPlay(top) }, { onQueue(top) }, { onActions(top) })
                        }
                    }
                    if (results.versions.isNotEmpty()) {
                        item("versions-heading") { SearchSection("More versions") }
                        val original = results.top?.let(::karaokeSearchCredit)
                        items(results.versions, key = { "version:${it.id}" }) {
                            SearchResultRow(it, downloadedIds, pending, onActions, onQueue, original = original)
                        }
                    }
                    if (results.other.isNotEmpty()) {
                        item("songs-heading") { SearchSection(genre?.label ?: "Songs") }
                        items(results.other, key = SongItem::id) { SearchResultRow(it, downloadedIds, pending, onActions, onQueue) }
                    }
                    if (online && remote == null) item("loading") { KaraokeLoading() }
                    if (remote?.failed == true) item("error") {
                        SearchSection("Online search is unavailable") { TextButton(onClick = { retry++ }) { Text("Retry") } }
                    } else if ((!online || remote != null) && matches.isEmpty()) item("empty") {
                        SearchSection(if (filter == KaraokeSearchFilter.ALL && network.connected) "No karaoke versions found" else "No matching saved songs")
                    }
                }
            }
        }
    }
    if (historySettings) AlertDialog(
        onDismissRequest = { historySettings = false },
        title = { Text("Search history") },
        text = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Save recent searches for ${singer.name}", Modifier.weight(1f))
                Switch(checked = singer.saveSearchHistory, onCheckedChange = { enabled ->
                    onHistoryChange { it.copy(saveSearchHistory = enabled, recentSearches = if (enabled) it.recentSearches else emptyList()) }
                })
            }
        },
        confirmButton = { TextButton(onClick = { historySettings = false }) { Text("Done") } },
    )
}

@Composable
private fun SearchHeading() {
    Column(Modifier.padding(start = 5.dp, end = 6.dp, bottom = 12.dp, top = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(15.dp)) {
            Text("Search", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            SearchWaveform(Modifier.weight(1f).height(37.dp))
        }
        Text("Find a song to sing, queue, or add to your songbook", style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private val searchWaveHeights = floatArrayOf(
    .08f, .12f, .18f, .28f, .19f, .36f, .45f, .27f, .20f, .35f, .47f, .68f, .54f, .26f,
    .19f, .23f, .50f, .67f, .99f, .72f, .42f, .33f, .18f, .12f, .19f, .29f, .38f, .42f,
    .26f, .16f, .22f, .34f, .25f, .20f, .10f, .07f,
)

@Composable
private fun SearchWaveform(modifier: Modifier) {
    val color = MaterialTheme.colorScheme.primary
    Canvas(modifier) {
        val step = size.width / searchWaveHeights.size
        searchWaveHeights.forEachIndexed { index, height ->
            val x = step * (index + .5f)
            val halfBar = size.height * height * .45f
            val edge = minOf(index, searchWaveHeights.lastIndex - index)
            drawLine(color.copy(alpha = (.26f + edge * .14f).coerceAtMost(1f)),
                Offset(x, center.y - halfBar), Offset(x, center.y + halfBar), minOf(2.5.dp.toPx(), step * .55f), StrokeCap.Round)
        }
    }
}

@Composable
private fun KaraokeSearchField(
    query: String, requester: FocusRequester, onChange: (String) -> Unit, onFocus: (Boolean) -> Unit,
    onSubmit: () -> Unit, onClear: () -> Unit, onVoice: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    BasicTextField(
        value = query, onValueChange = onChange,
        modifier = Modifier.fillMaxWidth().focusRequester(requester).onFocusChanged { onFocus(it.isFocused) },
        singleLine = true, textStyle = MaterialTheme.typography.titleMedium.copy(color = colors.onSurface),
        cursorBrush = SolidColor(colors.primary),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
        decorationBox = { inner ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = 49.dp).clip(CircleShape).background(colors.surfaceContainerHigh)
                    .border(1.dp, colors.outline, CircleShape).padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { if (query.isEmpty()) requester.requestFocus() else onClear() }) {
                    BookIcon(if (query.isEmpty()) R.drawable.karaoke_symbol_search else R.drawable.karaoke_symbol_arrow_back,
                        if (query.isEmpty()) "Search songs" else "Back to discovery")
                }
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) Text("Song or artist", style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurfaceVariant)
                    inner()
                }
                IconButton(onClick = if (query.isEmpty()) onVoice else onClear) {
                    if (query.isNotEmpty()) BookIcon(R.drawable.karaoke_symbol_close, "Clear search")
                    else Surface(shape = CircleShape, color = colors.primary, contentColor = colors.onPrimary) {
                        Icon(LuctifyIcons.Rounded.Mic, "Voice search", Modifier.padding(7.dp).size(21.dp))
                    }
                }
            }
        },
    )
}

@Composable
private fun SearchFilters(selected: KaraokeSearchFilter, onSelect: (KaraokeSearchFilter) -> Unit) {
    KaraokeShelfChips(
        labels = KaraokeSearchFilter.entries.map { it.label },
        selected = selected.label,
        icons = mapOf("Downloaded" to R.drawable.karaoke_symbol_download, "Songbook" to R.drawable.karaoke_symbol_menu_book),
        onSelect = { label -> onSelect(KaraokeSearchFilter.entries.first { it.label == label }) },
    )
}

@Composable
private fun SearchSection(title: String, action: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().heightIn(min = 39.dp).padding(start = 3.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        action()
    }
}

@Composable
private fun SearchHistoryRow(query: String, onOpen: () -> Unit, onRemove: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp)).clickable(onClick = onOpen)
            .padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = CircleShape, color = colors.secondaryContainer, contentColor = colors.onSecondaryContainer) {
                Icon(LuctifyIcons.Outlined.History, null, Modifier.padding(6.dp).size(20.dp))
            }
            Text(query, Modifier.padding(start = 10.dp), style = MaterialTheme.typography.titleMedium, maxLines = 1,
                overflow = TextOverflow.Ellipsis)
        }
        IconButton(onClick = onRemove) { BookIcon(R.drawable.karaoke_symbol_close, "Remove search: $query", Modifier.size(18.dp)) }
    }
    HorizontalDivider(Modifier.padding(start = 48.dp, end = 5.dp), color = colors.outlineVariant)
}

@Composable
private fun SearchGenreCard(genre: SearchGenre, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(15.dp)
    Box(modifier.heightIn(min = 85.dp).clip(shape).clickable(onClick = onClick)
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)) {
        Image(painterResource(genre.artwork), null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = .81f)))))
        Text(genre.label, Modifier.align(Alignment.BottomStart).padding(horizontal = 11.dp, vertical = 8.dp),
            color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SearchSuggestion(title: String, subtitle: String, icon: Int, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(13.dp)).clickable(onClick = onClick)
        .padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        BookIcon(icon)
        Column(Modifier.padding(start = 13.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (subtitle.isNotBlank()) Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
    }
}

private fun searchResultSubtitle(credit: KaraokeSearchCredit): String =
    listOfNotNull(credit.artist.takeIf(String::isNotBlank), credit.version ?: credit.provider).joinToString(" · ")

@Composable
private fun SearchResultRow(
    song: SongItem, downloaded: Set<String>, pending: Set<String>,
    onActions: (SongItem) -> Unit, onQueue: (SongItem) -> Unit, compact: Boolean = false,
    original: KaraokeSearchCredit? = null,
) {
    val credit = remember(song, original) {
        val version = karaokeSearchCredit(song)
        if (original == null) version else version.copy(
            title = original.title,
            artist = original.artist.ifBlank { version.artist },
            provider = version.provider ?: version.artist.takeIf { it.isNotBlank() && !it.equals(original.artist, true) },
        )
    }
    BookSongRow(song, song.id in downloaded, song.id in pending, false,
        onOpen = { onActions(song) }, onQueue = { onQueue(song) }, onMenu = { onActions(song) }, onDownload = {},
        onSelect = { onActions(song) }, longPressLabel = "Song actions",
        titleOverride = credit.title, subtitleOverride = searchResultSubtitle(credit), compact = compact,
        showOfflineCheck = !compact,
    )
    HorizontalDivider(Modifier.padding(horizontal = 6.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .65f))
}

@Composable
private fun SearchTopMatch(song: SongItem, status: String?, guest: Boolean, onPlay: () -> Unit, onQueue: () -> Unit, onActions: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(17.dp)
    val credit = remember(song) { karaokeSearchCredit(song) }
    val backdrop = colors.surfaceContainerHighest
    Box(Modifier.fillMaxWidth().clip(shape).background(backdrop).clickable(onClick = onActions)
        .border(1.dp, colors.outlineVariant, shape)) {
        if (!song.thumbnail.isNullOrBlank()) {
            AsyncImage(url = song.thumbnail, contentDescription = null, modifier = Modifier.matchParentSize(), contentScale = ContentScale.Crop)
            Box(Modifier.matchParentSize().background(Brush.horizontalGradient(listOf(Color.Black.copy(alpha = .91f),
                Color.Black.copy(alpha = .65f), Color.Black.copy(alpha = .06f)))))
        }
        val foreground = if (song.thumbnail.isNullOrBlank()) colors.onSurface else Color.White
        Column(Modifier.fillMaxWidth().heightIn(min = 145.dp).padding(horizontal = 13.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.Center) {
            Text(credit.title, Modifier.fillMaxWidth(.86f), color = foreground, style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (credit.artist.isNotBlank()) Text(credit.artist, color = foreground, style = MaterialTheme.typography.titleMedium, maxLines = 1)
            val detail = listOfNotNull(credit.provider ?: credit.version, status).joinToString(" · ")
            if (detail.isNotBlank()) Text(detail, color = foreground, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
            FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                if (!guest) Button(onClick = onPlay, contentPadding = PaddingValues(horizontal = 12.dp)) {
                    BookIcon(R.drawable.karaoke_symbol_mic_external_on_filled, modifier = Modifier.size(18.dp))
                    Text("Sing now", Modifier.padding(start = 5.dp))
                }
                FilledTonalButton(onClick = onQueue, contentPadding = PaddingValues(horizontal = 12.dp)) {
                    BookIcon(R.drawable.karaoke_symbol_playlist_add, modifier = Modifier.size(18.dp))
                    Text("Queue", Modifier.padding(start = 5.dp))
                }
            }
        }
    }
}
