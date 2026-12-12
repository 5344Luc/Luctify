package com.luctify.android.ui.screens

import com.luctify.shared.model.ArtistTiny
import com.luctify.shared.model.SongItem
import com.luctify.shared.playback.MusicQueueEntry
import com.luctify.shared.playback.MusicQueueState
import com.luctify.shared.settings.parseSavedKaraokeSongs
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
internal data class KaraokeSongbooks(
    val singers: List<KaraokeSinger>,
    val activeSingerId: String,
    val preferences: KaraokePreferences = KaraokePreferences(),
) {
    val activeSinger: KaraokeSinger
        get() = singers.firstOrNull { it.id == activeSingerId } ?: singers.first()

    fun updateSinger(id: String, update: (KaraokeSinger) -> KaraokeSinger) =
        copy(singers = singers.map { if (it.id == id) update(it) else it })
}

@Serializable
internal data class KaraokeSinger(
    val id: String,
    val name: String,
    val favorites: List<SongItem> = emptyList(),
    val collections: List<KaraokeCollection> = emptyList(),
    val history: List<SongItem> = emptyList(),
    val genres: Set<String> = emptySet(),
    val genrePromptSeen: Boolean = false,
    val photoUri: String? = null,
    val useCartoonAvatar: Boolean = false,
    val discoveryCategory: String = "For you",
    val mixOrder: List<String> = emptyList(),
    val hiddenMixes: Set<String> = emptySet(),
    val turnReminder: Boolean = false,
    val remindedTurns: List<String> = emptyList(),
    val songbookGrid: Boolean = true,
    val collectionSort: CollectionSort = CollectionSort.UPDATED,
    val recentSearches: List<String> = emptyList(),
    val saveSearchHistory: Boolean = true,
    val favoriteSort: String = "Recently favorited",
    val autoDownloadFavorites: Boolean = false,
)

internal fun KaraokeSinger.profilePhoto(defaultPhoto: String?): String? =
    if (useCartoonAvatar) null else photoUri ?: defaultPhoto.takeIf { id == "default" }

@Serializable
internal data class KaraokePreferences(
    val openPlayerAutomatically: Boolean = true,
    val videoQuality: KaraokeVideoQuality = KaraokeVideoQuality.HD,
    val queueMode: KaraokeQueueMode = KaraokeQueueMode.STANDARD,
    val queueLayout: KaraokeQueueLayout = KaraokeQueueLayout.AUTOMATIC,
    val showQueueNumbers: Boolean = true,
    val showQueueDurations: Boolean? = null,
    val showQueueAvatars: Boolean = true,
    val wifiOnlyDownloads: Boolean = false,
    val askBeforeMobileDownloads: Boolean = false,
)

@Serializable
internal enum class KaraokeVideoQuality(val maxHeight: Int) { STANDARD(480), HD(720) }

@Serializable
internal data class KaraokeCollection(
    val id: String,
    val name: String,
    val songs: List<SongItem> = emptyList(),
    val savedQueue: List<SongItem> = emptyList(),
    val description: String = "",
    val cover: CollectionCover = CollectionCover(),
    val pinned: Boolean = false,
    val autoDownload: Boolean = false,
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
    val openedAt: Long = 0,
)

internal val karaokeSongbookJson = Json { ignoreUnknownKeys = true }

internal fun loadKaraokeSongbooks(raw: String, legacy: String, profileName: String): KaraokeSongbooks {
    if (raw.isNotBlank()) {
        runCatching { karaokeSongbookJson.decodeFromString<KaraokeSongbooks>(raw) }
            .getOrNull()?.takeIf { it.singers.isNotEmpty() }?.let { return it }
    }
    val singer = KaraokeSinger(
        id = "default",
        name = profileName.ifBlank { "Singer" },
        favorites = parseSavedKaraokeSongs(legacy).map { song ->
            SongItem(song.id, song.title, song.thumbnail, listOf(ArtistTiny(null, song.artist)), null, song.duration)
        },
    )
    return KaraokeSongbooks(listOf(singer), singer.id)
}

internal fun SongItem.asSongbookVersion() = copy(karaokeTurn = null, queueSourceTitle = null)

internal fun List<SongItem>.toggleSong(song: SongItem): List<SongItem> =
    if (any { it.id == song.id }) filterNot { it.id == song.id } else listOf(song.asSongbookVersion()) + this

internal fun MusicQueueState.karaokeUpcoming(startedTurnId: String?): List<MusicQueueEntry> {
    val currentTurn = entries.getOrNull(currentIndex)?.song?.karaokeTurn
    val first = if (currentTurn != null && currentTurn.id != startedTurnId) currentIndex else currentIndex + 1
    return entries.drop(first.coerceAtLeast(0))
}
