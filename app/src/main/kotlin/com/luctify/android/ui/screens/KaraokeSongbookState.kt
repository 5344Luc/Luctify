package com.luctify.android.ui.screens

import com.luctify.shared.model.SongItem
import com.luctify.shared.model.isLive
import kotlinx.serialization.Serializable

internal const val SONGBOOK_FAVORITES = "favorites"
internal const val SONGBOOK_DOWNLOADED = "downloaded"

internal enum class CollectionSort(val label: String) {
    UPDATED("Recently updated"),
    CREATED("Recently created"),
    NAME("Alphabetical A–Z"),
    REVERSE_NAME("Alphabetical Z–A"),
    COUNT("Most songs"),
    OPENED("Recently opened"),
    CUSTOM("Custom order"),
}

internal enum class CollectionCoverType(val label: String) {
    AUTO("Automatic"),
    PHOTO("Gallery photo"),
    SONG("Song artwork"),
    COLLAGE("Collage"),
    STAGE("Golden microphone"),
    SUNSET("Sunset"),
    CASSETTE("Retro cassette"),
    COAST("Tropical coast"),
    GRADIENT("Gradient"),
    ICON("Music icon"),
}

internal enum class CollectionAccent(val label: String) {
    PRIMARY("Primary"),
    SECONDARY("Secondary"),
    TERTIARY("Tertiary"),
}

@Serializable
internal data class CollectionCover(
    val type: CollectionCoverType = CollectionCoverType.AUTO,
    val reference: String? = null,
    val accent: CollectionAccent = CollectionAccent.PRIMARY,
)

internal fun List<KaraokeCollection>.songbookSorted(sort: CollectionSort): List<KaraokeCollection> =
    when (sort) {
        CollectionSort.UPDATED -> sortedByDescending { it.updatedAt }
        CollectionSort.CREATED -> sortedByDescending { it.createdAt }
        CollectionSort.NAME -> sortedBy { it.name.lowercase() }
        CollectionSort.REVERSE_NAME -> sortedByDescending { it.name.lowercase() }
        CollectionSort.COUNT -> sortedByDescending { it.songs.size }
        CollectionSort.OPENED -> sortedByDescending { it.openedAt }
        CollectionSort.CUSTOM -> this
    }.sortedByDescending { it.pinned }

internal fun List<KaraokeCollection>.moveCollection(from: String, to: String): List<KaraokeCollection> {
    val source = indexOfFirst { it.id == from }
    val target = indexOfFirst { it.id == to }
    if (source < 0 || target < 0 || get(source).pinned != get(target).pinned) return this
    return toMutableList().apply { add(target, removeAt(source)) }
}

internal fun KaraokeCollection.withAddedSongs(candidates: List<SongItem>, now: Long): KaraokeCollection {
    val known = songs.mapTo(mutableSetOf(), SongItem::id)
    val additions = candidates.filter { !it.isUnavailable && known.add(it.id) }.map(SongItem::asSongbookVersion)
    return if (additions.isEmpty()) this else copy(songs = songs + additions, updatedAt = now)
}

internal fun SongItem.matchesSongbook(query: String): Boolean {
    val filter = query.trim()
    return filter.isEmpty() || title.contains(filter, true) || canonicalTitle?.contains(filter, true) == true ||
        customTitle?.contains(filter, true) == true || customArtist?.contains(filter, true) == true ||
        artists.any { it.name.contains(filter, true) } || canonicalArtists?.any { it.name.contains(filter, true) } == true
}

internal data class CollectionAvailability(val total: Int, val saved: Int, val pending: Int, val remaining: List<SongItem>) {
    val offline get() = total > 0 && saved == total
}

internal fun List<SongItem>.collectionAvailability(saved: Set<String>, pending: Set<String>): CollectionAvailability {
    val songs = distinctBy(SongItem::id)
    return CollectionAvailability(
        songs.size,
        songs.count { it.id in saved },
        songs.count { it.id in pending && it.id !in saved },
        songs.filter { it.id !in saved && it.id !in pending && !it.isUnavailable && !it.isLive },
    )
}

internal fun List<SongItem>.newQueueVersions(queued: Set<String>, skipDuplicates: Boolean): List<SongItem> {
    val seen = queued.toMutableSet()
    return filter { !it.isUnavailable && (!skipDuplicates || seen.add(it.id)) }
}
