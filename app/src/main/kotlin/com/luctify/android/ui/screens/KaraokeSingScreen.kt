@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.luctify.android.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.luctify.android.R
import com.luctify.android.ui.component.AdaptiveModalBottomSheet
import com.luctify.shared.model.SongItem
import com.luctify.shared.ui.components.images.AsyncImage
import com.luctify.shared.ui.haptics.HapticEvent
import com.luctify.shared.ui.haptics.rememberMetrolistHaptics
import com.luctify.shared.ui.icons.LuctifyIcons
import com.luctify.shared.youtube.playback.PlaybackNetworkStateStore
import kotlinx.coroutines.launch

private const val ForYou = "For you"

private data class KaraokeGenre(
    val query: String,
    val mixTitle: String,
    val artwork: Int? = null,
    val localTerms: List<String>,
) {
    fun matches(song: SongItem): Boolean =
        localTerms.any { term ->
            song.genre?.contains(term, ignoreCase = true) == true ||
                song.title.contains("($term)", ignoreCase = true) ||
                song.title.contains("[$term]", ignoreCase = true)
        }
}

private val genres = linkedMapOf(
    "OPM" to KaraokeGenre("OPM karaoke minus one lyrics", "OPM hits", R.drawable.karaoke_mix_opm, listOf("OPM", "Pinoy")),
    "Bisaya" to KaraokeGenre("Bisaya Cebuano karaoke lyrics", "Bisaya", R.drawable.karaoke_mix_bisaya, listOf("Bisaya", "Cebuano")),
    "Ballads" to KaraokeGenre("ballad karaoke version lyrics", "Ballads", localTerms = listOf("Ballad")),
    "Duets" to KaraokeGenre("duet karaoke version lyrics", "Duet night", localTerms = listOf("Duet")),
    "90s/Classics" to KaraokeGenre("90s classic hits karaoke version lyrics", "90s classics", R.drawable.karaoke_mix_classics, listOf("90s", "1990s")),
    "Pop" to KaraokeGenre("pop karaoke version lyrics", "Pop favorites", localTerms = listOf("Pop")),
    "Rock" to KaraokeGenre("rock karaoke version lyrics", "Rock favorites", localTerms = listOf("Rock")),
    "Acoustic" to KaraokeGenre("acoustic karaoke version lyrics", "Acoustic sessions", localTerms = listOf("Acoustic")),
)

private val firstMixes = listOf("OPM", "90s/Classics", "Bisaya")

private data class KaraokeMix(
    val id: String,
    val title: String,
    val songs: List<SongItem>,
    val artwork: Int? = null,
)

private fun List<SongItem>.playableKaraokeSongs() = filterNot { it.isUnavailable }.distinctBy(SongItem::id)

@Composable
internal fun KaraokeSing(
    singer: KaraokeSinger,
    downloaded: List<SongItem>,
    downloadedIds: Set<String>,
    queuedIds: Set<String>,
    guest: Boolean,
    snackbar: SnackbarHostState,
    onSingerUpdate: ((KaraokeSinger) -> KaraokeSinger) -> Unit,
    onFind: () -> Unit,
    onSing: (SongItem) -> Unit,
    onSingAll: (List<SongItem>) -> Unit,
    onQueue: (SongItem) -> Unit,
    songRow: @Composable (SongItem, (() -> Unit)?) -> Unit,
) {
    val network by PlaybackNetworkStateStore.state.collectAsStateWithLifecycle()
    val haptics = rememberMetrolistHaptics()
    val selected = singer.discoveryCategory.takeIf { it in genres } ?: ForYou
    val preferred = singer.genres.map { if (it == "OPM Videoke") "OPM" else it }.filter { it in genres }.distinct()
    val featured = singer.history.playableKaraokeSongs().take(6)
    val local = (singer.favorites + singer.history + singer.collections.flatMap { it.songs } + downloaded).playableKaraokeSongs()
    val savedArtist = singer.favorites.firstNotNullOfOrNull(::recommendationArtist)
    val recent = singer.history.take(12)
    val recentArtist = recent.mapNotNull(::recommendationArtist)
        .groupingBy { it }.eachCount().maxByOrNull { it.value }?.key
    val recentGenre = genres.keys.maxByOrNull { name -> recent.count(genres.getValue(name)::matches) }
        ?.takeIf { name -> recent.any(genres.getValue(name)::matches) }
    val favoriteArtist = savedArtist ?: recentArtist
    val genre = genres[selected] ?: genres[preferred.firstOrNull() ?: recentGenre]
    val query = genre?.query ?: favoriteArtist?.let { "$it karaoke version lyrics" } ?: "popular karaoke with lyrics"
    val activeGenres = (firstMixes + preferred + listOf(selected) + singer.mixOrder.map { it.removePrefix("genre:") })
        .distinct().filter { it in genres }
    val queries = (listOf(query) + activeGenres.filterNot { "genre:$it" in singer.hiddenMixes }
        .map { genres.getValue(it).query }).toSet()
    val results = remember { mutableStateMapOf<String, KaraokeBrowseResult>() }
    var retry by remember { mutableIntStateOf(0) }
    LaunchedEffect(network.connected, queries, retry) {
        if (!network.connected) return@LaunchedEffect
        results.keys.toList().filterNot { it in queries }.forEach { results.remove(it) }
        queries.filter { it !in results }.forEach { term ->
            launch { results[term] = searchKaraoke(term) }
        }
    }

    fun onlineSongs(term: String) = if (network.connected) results[term]?.songs.orEmpty() else emptyList()

    val mixOptions = buildList {
        activeGenres.forEach { name ->
            val category = genres.getValue(name)
            add(KaraokeMix("genre:$name", category.mixTitle,
                (onlineSongs(category.query) + local.filter(category::matches)).playableKaraokeSongs(), category.artwork))
        }
        if (singer.favorites.isNotEmpty()) add(KaraokeMix("favorites", "My signature songs", singer.favorites.playableKaraokeSongs()))
        if (singer.history.isNotEmpty()) add(KaraokeMix("history", "Recently sung", singer.history.playableKaraokeSongs()))
        if (downloaded.isNotEmpty()) add(KaraokeMix("downloads", "Downloaded", downloaded.playableKaraokeSongs()))
        singer.collections.filter { it.songs.isNotEmpty() }.forEach { collection ->
            add(KaraokeMix("collection:${collection.id}", collection.name, collection.songs.playableKaraokeSongs()))
        }
    }
    val ordered = mixOptions.sortedBy { mix -> singer.mixOrder.indexOf(mix.id).takeIf { it >= 0 } ?: Int.MAX_VALUE }
    val visible = ordered.filter { it.id !in singer.hiddenMixes && it.songs.isNotEmpty() }
        .distinctBy { mix -> mix.songs.mapTo(mutableSetOf(), SongItem::id) }
    val tailoredLocal = when {
        genre != null -> local.filter(genre::matches)
        favoriteArtist != null -> local.filter { karaokeDisplay(it).artist == favoriteArtist }
        else -> local
    }
    val browse = results[query].takeIf { network.connected }
    val featuredIds = featured.mapTo(mutableSetOf(), SongItem::id)
    val picks = (onlineSongs(query) + tailoredLocal).playableKaraokeSongs().filter { song ->
        song.id !in featuredIds && (network.connected || song.id in downloadedIds || song.isLocal)
    }
    val explanation = when {
        selected != ForYou -> "Karaoke versions in $selected"
        genre != null && preferred.isNotEmpty() -> "Based on your ${preferred.first()} preferences"
        genre != null -> "Because you sing $recentGenre"
        savedArtist != null -> "Inspired by $savedArtist, an artist you saved"
        recentArtist != null -> "More karaoke by $recentArtist"
        !network.connected -> "Available offline"
        onlineSongs(query).isNotEmpty() -> "Popular karaoke to get you started"
        else -> "From your saved karaoke songs"
    }

    var sheet by rememberSaveable { mutableStateOf<String?>(null) }
    val selectGenre: (String) -> Unit = { name ->
        if (selected != name) {
            haptics.perform(HapticEvent.SEGMENT_TICK)
            onSingerUpdate { it.copy(discoveryCategory = name) }
        }
    }
    val retryDiscovery: () -> Unit = {
        results.filterValues(KaraokeBrowseResult::failed).keys.forEach { results.remove(it) }
        retry++
    }
    BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentAlignment = Alignment.TopCenter) {
        val columns = maxWidth >= 690.dp
        val layout = Modifier.widthIn(max = 1160.dp).fillMaxSize()
        Column(layout) {
            if (columns) {
                PersonalizedGreeting(singer)
                KaraokeGenreChips(selected, selectGenre)
            }
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                LazyColumn(Modifier.weight(if (columns) 1.15f else 1f), contentPadding = PaddingValues(bottom = 12.dp)) {
                    if (!columns) {
                        item("greeting") { PersonalizedGreeting(singer) }
                        item("categories") { KaraokeGenreChips(selected, selectGenre) }
                    }
                    item("sing-again") {
                        KaraokeSectionHeading("Sing again") {
                            if (singer.history.isNotEmpty()) {
                                TextButton(onClick = { sheet = "history" }, modifier = Modifier.heightIn(min = 48.dp),
                                    contentPadding = PaddingValues(start = 8.dp, end = 0.dp)) {
                                    Text("History")
                                    Icon(LuctifyIcons.Outlined.ChevronRight, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        SingAgainCarousel(featured, downloadedIds, queuedIds, guest, onFind, onSing, onQueue)
                    }
                    item("mixes") {
                        KaraokeSectionHeading("Your mixes", Modifier.padding(top = 10.dp)) {
                            IconButton(onClick = { sheet = "customize" }) {
                                Icon(painterResource(R.drawable.karaoke_symbol_tune), "Customize your mixes", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        if (visible.isNotEmpty()) {
                            KaraokeMixes(visible) { sheet = "mix:${it.id}" }
                        } else if (network.connected && queries.any { it !in results }) {
                            KaraokeLoadingTiles()
                        } else if (network.connected && activeGenres.any { results[genres.getValue(it).query]?.failed == true }) {
                            Text("Karaoke mixes couldn’t load.", style = MaterialTheme.typography.bodyMedium)
                            TextButton(onClick = retryDiscovery) { Text("Retry") }
                        } else {
                            Text("Save songs or add a collection to build your mixes.",
                                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (!columns) {
                        karaokePicks(picks, explanation, network.connected, browse, onFind, retryDiscovery, songRow)
                    }
                }
                if (columns) {
                    LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 12.dp)) {
                        karaokePicks(picks, explanation, network.connected, browse, onFind, retryDiscovery, songRow)
                    }
                }
            }
        }
    }

    when (val openSheet = sheet) {
        "history" -> KaraokeSongSheet("History", singer.history.distinctBy(SongItem::id), snackbar, { sheet = null }, songRow)
        "customize" -> KaraokeMixSettings(singer, preferred, ordered, onSingerUpdate) { sheet = null }
        null -> Unit
        else -> mixOptions.firstOrNull { "mix:${it.id}" == openSheet }?.let { mix ->
            KaraokeSongSheet(mix.title, mix.songs, snackbar, { sheet = null }, songRow,
                onSingAll = if (!guest && mix.songs.size > 1) {
                    {
                        sheet = null
                        onSingAll(mix.songs)
                    }
                } else null)
        }
    }
}

private fun LazyListScope.karaokePicks(
    songs: List<SongItem>,
    explanation: String,
    connected: Boolean,
    browse: KaraokeBrowseResult?,
    onFind: () -> Unit,
    onRetry: () -> Unit,
    songRow: @Composable (SongItem, (() -> Unit)?) -> Unit,
) {
    item("picks-heading") {
        Column(Modifier.padding(top = 14.dp, bottom = 5.dp)) {
            Text("Picked for you", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            if (songs.isNotEmpty()) {
                Text(explanation, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    items(songs, key = { "pick:${it.id}" }) { songRow(it, null) }
    if (songs.isNotEmpty() && browse?.failed != true) return
    item("picks-state") {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            when {
                !connected -> Text("Go online for more recommendations. Downloaded songs are available in Songbook.")
                browse == null -> KaraokeLoadingTiles()
                browse.failed -> {
                    Text("Karaoke recommendations couldn’t load.")
                    TextButton(onClick = onRetry) { Text("Retry") }
                }
                else -> {
                    Text("No more songs in this category yet.")
                    TextButton(onClick = onFind) { Text("Find a song") }
                }
            }
        }
    }
}

@Composable
private fun PersonalizedGreeting(singer: KaraokeSinger) {
    val greeting = remember(singer.id) {
        if (singer.id != "default" && singer.history.isNotEmpty() && singer.name.length <= 14) {
            "Time to sing, ${singer.name}!"
        } else {
            "Ready to sing?"
        }
    }
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val amplitude by animateFloatAsState(if (shown) 1f else 0.45f, tween(320), label = "Greeting waveform")
    Row(Modifier.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(greeting, style = MaterialTheme.typography.displaySmall.copy(lineHeight = 40.sp), fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f, fill = false))
        KaraokeWaveform(Modifier.padding(start = 12.dp).size(width = 50.dp, height = 28.dp), amplitude = amplitude)
    }
}

@Composable
internal fun KaraokeWaveform(modifier: Modifier, color: Color = MaterialTheme.colorScheme.primary, amplitude: Float = 1f) {
    Canvas(modifier) {
        val heights = listOf(.11f, .19f, .40f, .86f, .26f, .48f, .20f, .11f)
        heights.forEachIndexed { index, height ->
            val center = Offset(size.width * (index + 0.5f) / heights.size, size.height / 2)
            val halfBar = height * size.height * amplitude / 2
            drawLine(color, Offset(center.x, center.y - halfBar), Offset(center.x, center.y + halfBar),
                if (size.width < 26.dp.toPx()) size.width / 13 else 3.dp.toPx(), StrokeCap.Round)
        }
    }
}

@Composable
private fun KaraokeGenreChips(selected: String, onSelect: (String) -> Unit) =
    KaraokeFilterChips(listOf(ForYou) + genres.keys, selected, onSelect)

@Composable
internal fun KaraokeFilterChips(labels: List<String>, selected: String, onSelect: (String) -> Unit) {
    LazyRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        items(labels) { name ->
            val checked = name == selected
            val colors = MaterialTheme.colorScheme
            val background by animateColorAsState(if (checked) colors.primary else colors.secondaryContainer, label = "Genre color")
            Box(
                Modifier.heightIn(min = 48.dp).clip(CircleShape).selectable(checked, role = Role.RadioButton, onClick = { onSelect(name) }),
                contentAlignment = Alignment.Center,
            ) {
                Surface(shape = CircleShape, color = background,
                    contentColor = if (checked) colors.onPrimary else colors.onSecondaryContainer) {
                    Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (checked) Icon(LuctifyIcons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(name, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun KaraokeSectionHeading(title: String, modifier: Modifier = Modifier, action: @Composable () -> Unit) {
    Row(modifier.fillMaxWidth().heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        action()
    }
}

@Composable
private fun SingAgainCarousel(
    songs: List<SongItem>,
    downloaded: Set<String>,
    queued: Set<String>,
    guest: Boolean,
    onFind: () -> Unit,
    onSing: (SongItem) -> Unit,
    onQueue: (SongItem) -> Unit,
) {
    if (songs.isEmpty()) {
        SingAgainHeroCard(null, false, false, guest, onFind, {}, {})
        return
    }
    val pager = rememberPagerState { songs.size }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        HorizontalPager(state = pager, key = { songs[it].id }) { page ->
            val song = songs[page]
            SingAgainHeroCard(song, song.id in downloaded, song.id in queued, guest, onFind, { onSing(song) }, { onQueue(song) })
        }
        if (songs.size > 1) {
            val colors = MaterialTheme.colorScheme
            Row(Modifier.padding(top = 7.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                repeat(songs.size) { index ->
                    val current = index == pager.currentPage
                    Spacer(Modifier.size(width = if (current) 12.dp else 5.dp, height = 5.dp).clip(CircleShape)
                        .background(if (current) colors.primary else colors.outlineVariant))
                }
            }
        }
    }
}

@Composable
private fun SingAgainHeroCard(
    song: SongItem?,
    downloaded: Boolean,
    queued: Boolean,
    guest: Boolean,
    onFind: () -> Unit,
    onSing: () -> Unit,
    onQueue: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val scrim = if (colors.onSurface.luminance() > colors.surface.luminance()) {
        lerp(colors.surface, colors.surfaceContainerHighest, 0.75f)
    } else {
        colors.inverseSurface
    }
    val foreground = if (scrim == colors.inverseSurface) colors.inverseOnSurface else colors.onSurface
    val artistColor = if (scrim == colors.inverseSurface) colors.inversePrimary else colors.primary
    val credits = song?.let(::karaokeDisplay)
    BoxWithConstraints(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(scrim),
    ) {
        val artWidth = maxWidth * if (song?.thumbnail.isNullOrBlank()) 0.58f else 0.72f
        Box(Modifier.matchParentSize()) {
            Image(painterResource(R.drawable.karaoke_stage), null, Modifier.align(Alignment.CenterEnd).width(artWidth)
                .fillMaxHeight(), contentScale = ContentScale.Crop, alignment = Alignment.CenterEnd)
            if (!song?.thumbnail.isNullOrBlank()) {
                AsyncImage(song.thumbnail, modifier = Modifier.align(Alignment.CenterEnd).width(artWidth).fillMaxHeight(),
                    alignment = Alignment.CenterEnd, error = painterResource(R.drawable.karaoke_stage))
            }
            Box(Modifier.matchParentSize().background(Brush.horizontalGradient(
                0f to scrim, 0.39f to scrim.copy(alpha = 0.98f), 0.73f to scrim.copy(alpha = 0.82f),
                1f to scrim.copy(alpha = 0.04f),
            )))
        }
        Column(Modifier.fillMaxWidth().heightIn(min = 150.dp).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.Center) {
            Text(credits?.title ?: "Find your first song", color = foreground,
                modifier = Modifier.fillMaxWidth(0.76f), style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold, maxLines = 3, overflow = TextOverflow.Ellipsis)
            if (credits != null && credits.artist.isNotBlank()) {
                Text(credits.artist, Modifier.fillMaxWidth(0.76f), color = artistColor, style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (downloaded) {
                Row(Modifier.padding(top = 3.dp), horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(LuctifyIcons.Filled.Check, null, Modifier.size(15.dp), tint = artistColor)
                    Text("Downloaded", color = foreground, style = MaterialTheme.typography.bodySmall)
                }
            }
            if (song == null) {
                Text("Songs you sing will appear here.", Modifier.fillMaxWidth(0.72f), color = foreground,
                    style = MaterialTheme.typography.bodyMedium)
            }
            FlowRow(Modifier.padding(top = 5.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                if (song == null || !guest) {
                    Button(onClick = if (song == null) onFind else onSing, modifier = Modifier.heightIn(min = 48.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp)) {
                        Icon(painterResource(if (song == null) R.drawable.karaoke_symbol_search else R.drawable.karaoke_symbol_mic_external_on_filled),
                            null, Modifier.size(20.dp))
                        Text(if (song == null) "Find a song" else "Sing now", Modifier.padding(start = 6.dp))
                    }
                }
                if (song != null) {
                    OutlinedButton(onClick = onQueue, enabled = !queued, modifier = Modifier.heightIn(min = 48.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = foreground,
                            disabledContentColor = foreground.copy(alpha = 0.75f),
                        ),
                        contentPadding = PaddingValues(horizontal = 13.dp)) {
                        Icon(if (queued) LuctifyIcons.Filled.Check else LuctifyIcons.Filled.Add, null, Modifier.size(20.dp))
                        Text(if (queued) "Queued" else "Queue", Modifier.padding(start = 5.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun KaraokeMixes(mixes: List<KaraokeMix>, onOpen: (KaraokeMix) -> Unit) {
    BoxWithConstraints {
        val cardWidth = ((maxWidth - 16.dp) / 3).coerceIn(106.dp, 180.dp)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(mixes, key = KaraokeMix::id) { mix ->
                PersonalizedMixCard(mix, cardWidth) { onOpen(mix) }
            }
        }
    }
}

@Composable
private fun PersonalizedMixCard(mix: KaraokeMix, width: Dp, onOpen: () -> Unit) {
    Surface(onClick = onOpen, modifier = Modifier.width(width), shape = RoundedCornerShape(15.dp),
        color = MaterialTheme.colorScheme.secondaryContainer) {
        Box(Modifier.fillMaxWidth().heightIn(min = width * 0.70f)) {
            val thumbnail = mix.songs.firstOrNull { !it.thumbnail.isNullOrBlank() }?.thumbnail
            when {
                mix.artwork != null -> Image(painterResource(mix.artwork), null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
                thumbnail != null -> AsyncImage(thumbnail, Modifier.matchParentSize())
            }
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                listOf(Color.Transparent, Color.Black.copy(alpha = 0.84f)),
            )))
            Text(mix.title, Modifier.align(Alignment.BottomStart).padding(horizontal = 10.dp, vertical = 8.dp),
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White,
                maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun KaraokeLoadingTiles() {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(3) {
            Spacer(Modifier.weight(1f).aspectRatio(1.45f).clip(RoundedCornerShape(15.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KaraokeSongSheet(
    title: String,
    songs: List<SongItem>,
    snackbar: SnackbarHostState,
    onDismiss: () -> Unit,
    songRow: @Composable (SongItem, (() -> Unit)?) -> Unit,
    onSingAll: (() -> Unit)? = null,
) {
    AdaptiveModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(Modifier.weight(1f, fill = false), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
            item {
                Text(title, Modifier.padding(bottom = 8.dp), style = MaterialTheme.typography.headlineSmall)
                if (onSingAll != null) {
                    Button(onClick = onSingAll, modifier = Modifier.heightIn(min = 48.dp)) {
                        Icon(painterResource(R.drawable.karaoke_symbol_mic_external_on_filled), null, Modifier.size(20.dp))
                        Text("Sing all", Modifier.padding(start = 6.dp))
                    }
                }
            }
            if (songs.isEmpty()) item { Text("No playable songs in this mix right now.") }
            items(songs, key = SongItem::id) { songRow(it, onDismiss) }
        }
        SnackbarHost(snackbar, Modifier.padding(horizontal = 12.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KaraokeMixSettings(
    singer: KaraokeSinger,
    preferred: List<String>,
    ordered: List<KaraokeMix>,
    onUpdate: ((KaraokeSinger) -> KaraokeSinger) -> Unit,
    onDismiss: () -> Unit,
) {
    AdaptiveModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
            item {
                Text("Customize your mixes", style = MaterialTheme.typography.headlineSmall)
                Text("Preferred genres", Modifier.padding(top = 12.dp), style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    genres.keys.forEach { name ->
                        FilterChip(selected = name in preferred, onClick = {
                            onUpdate { it.copy(genres = if (name in preferred) preferred.toSet() - name else preferred.toSet() + name,
                                genrePromptSeen = true) }
                        }, label = { Text(name) })
                    }
                }
            }
            items(ordered, key = KaraokeMix::id) { mix ->
                val index = ordered.indexOfFirst { it.id == mix.id }
                fun move(offset: Int) {
                    val order = ordered.map(KaraokeMix::id).toMutableList()
                    order.add(index + offset, order.removeAt(index))
                    onUpdate { it.copy(mixOrder = order) }
                }
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(mix.title, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    IconButton(onClick = { move(-1) }, enabled = index > 0) {
                        Icon(LuctifyIcons.Outlined.KeyboardArrowUp, "Move ${mix.title} up")
                    }
                    IconButton(onClick = { move(1) }, enabled = index < ordered.lastIndex) {
                        Icon(LuctifyIcons.Outlined.KeyboardArrowDown, "Move ${mix.title} down")
                    }
                    Switch(checked = mix.id !in singer.hiddenMixes, onCheckedChange = { visible ->
                        onUpdate { it.copy(hiddenMixes = if (visible) it.hiddenMixes - mix.id else it.hiddenMixes + mix.id) }
                    }, modifier = Modifier.semantics { contentDescription = "Show ${mix.title}" })
                }
            }
            item {
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = {
                        onUpdate { it.copy(discoveryCategory = ForYou, genres = emptySet(), mixOrder = emptyList(), hiddenMixes = emptySet()) }
                    }) { Text("Reset personalization") }
                    FilledTonalButton(onClick = onDismiss) { Text("Done") }
                }
            }
        }
    }
}

internal data class KaraokeDisplay(val title: String, val artist: String)

private fun recommendationArtist(song: SongItem): String? =
    karaokeDisplay(song).artist.takeIf {
        it.isNotBlank() && !it.equals(song.title, ignoreCase = true) &&
            !it.contains("karaoke", ignoreCase = true) && !it.contains("minus one", ignoreCase = true)
    }

private val karaokeVersionQualifier = Regex(
    """\s*[\[(](?:karaoke(?: version)?|videoke|minus[ -]one)(?:\s*[-–—:/]\s*[^)\]]+)?[\])]""",
    RegexOption.IGNORE_CASE,
)
private val karaokeCreditSeparator = Regex("""\s+[-–—]\s+""")
private val genericVideoCredit = Regex("""(?:songs? lyrics|with lyrics|lyrics on screen)""", RegexOption.IGNORE_CASE)

internal fun karaokeDisplay(song: SongItem): KaraokeDisplay {
    val artist = (song.canonicalArtists?.takeIf { it.isNotEmpty() } ?: song.artists)
        .map { it.name }
        .filterNot { it.equals("Unknown", true) || it.equals("Unknown artist", true) }
        .joinToString(", ")
    val sourceTitle = song.customTitle ?: song.canonicalTitle ?: song.title
    val version = karaokeVersionQualifier.find(sourceTitle)
    val stripped = if (version == null) sourceTitle else {
        val prefix = sourceTitle.substring(0, version.range.first)
        val trailing = sourceTitle.substring(version.range.last + 1).trim().trimStart('-', '–', '—', '|').trim()
        if (trailing.isBlank() || song.artists.any { trailing.equals(it.name, ignoreCase = true) } || genericVideoCredit.matches(trailing)) {
            prefix.trim().ifBlank { sourceTitle }
        } else {
            "$prefix $trailing".trim()
        }
    }
    val credits = stripped.split(karaokeCreditSeparator, limit = 2)
    val displayArtist = song.customArtist ?: artist
    val title = when {
        credits.size == 2 && credits[0].equals(displayArtist, ignoreCase = true) -> credits[1]
        credits.size == 2 && credits[1].equals(displayArtist, ignoreCase = true) -> credits[0]
        else -> stripped
    }
    return KaraokeDisplay(title, displayArtist)
}
