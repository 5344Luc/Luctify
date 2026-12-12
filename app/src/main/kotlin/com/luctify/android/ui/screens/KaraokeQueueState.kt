package com.luctify.android.ui.screens

import com.luctify.shared.model.KaraokeTurn
import com.luctify.shared.model.SongItem
import com.luctify.shared.playback.MusicQueueEntry
import com.luctify.shared.playback.MusicQueueState
import kotlin.math.ceil

internal enum class KaraokeQueueMode(val label: String) {
    STANDARD("Standard"),
    FAIR_ROTATION("Fair rotation"),
    SHUFFLE("Shuffle"),
}

internal enum class KaraokeQueueLayout(val label: String) {
    AUTOMATIC("Automatic"),
    SOLO("Solo"),
    GROUP("Group"),
}

internal enum class KaraokeQueueFilter(val label: String) {
    ALL("All"),
    MINE("My songs"),
    UNASSIGNED("Unassigned"),
}

internal fun KaraokeTurn?.singerIds(): Set<String> =
    listOfNotNull(this?.singerId?.takeIf(String::isNotBlank), this?.partnerId?.takeIf(String::isNotBlank)).toSet()

internal fun SongItem.isSungBy(singerId: String?): Boolean = singerId != null && singerId in karaokeTurn.singerIds()

internal fun KaraokeQueueLayout.isGroup(entries: List<MusicQueueEntry>, current: SongItem?, singerId: String?): Boolean =
    when (this) {
        KaraokeQueueLayout.AUTOMATIC ->
            (entries.flatMap { it.song.karaokeTurn.singerIds() } + current?.karaokeTurn.singerIds() + listOfNotNull(singerId)).toSet().size > 1
        KaraokeQueueLayout.SOLO -> false
        KaraokeQueueLayout.GROUP -> true
    }

internal fun KaraokeTurn?.assignSinger(singer: KaraokeSinger?, partner: KaraokeSinger?, newId: String): KaraokeTurn =
    KaraokeTurn(
        id = this?.id ?: newId,
        singerId = singer?.id.orEmpty(),
        singerName = singer?.name.orEmpty(),
        audioOnly = this?.audioOnly ?: false,
        partnerId = partner?.id?.takeUnless { it == singer?.id || singer == null },
        partnerName = partner?.name?.takeUnless { partner.id == singer?.id || singer == null },
    )

internal fun List<MusicQueueEntry>.queueRows(filter: KaraokeQueueFilter, singerId: String?) =
    withIndex().filter { (_, entry) ->
        when (filter) {
            KaraokeQueueFilter.ALL -> true
            KaraokeQueueFilter.MINE -> entry.song.isSungBy(singerId)
            KaraokeQueueFilter.UNASSIGNED -> entry.song.karaokeTurn.singerIds().isEmpty()
        }
    }

internal fun fairKaraokeOrder(entries: List<MusicQueueEntry>, current: KaraokeTurn?): List<MusicQueueEntry> {
    // Only the head of each singer's requests can move, retaining each singer's own order.
    val pending = entries.groupBy { it.song.karaokeTurn?.singerId.orEmpty() }
        .values.map { ArrayDeque(it) }.toMutableList()
    val served = current.singerIds().toMutableSet()
    var previous = served.toSet()
    return buildList {
        while (pending.isNotEmpty()) {
            val heads = pending.map { it.first().song.karaokeTurn.singerIds().ifEmpty { setOf("") } }
            val eligible = heads.indices.filter { index -> heads[index].none { it in previous } }
                .ifEmpty { heads.indices.toList() }
            val index = eligible.firstOrNull { heads[it].none { singer -> singer in served } } ?: run {
                served.clear()
                eligible.first()
            }
            val songs = pending[index]
            add(songs.removeFirst())
            if (songs.isEmpty()) pending.removeAt(index)
            previous = heads[index]
            served += previous
        }
    }
}

internal fun MusicQueueState.withUpcomingOrder(upcoming: List<MusicQueueEntry>, reordered: List<MusicQueueEntry>): List<Long>? {
    val keys = upcoming.map(MusicQueueEntry::key).toSet()
    if (reordered.size != keys.size || reordered.map(MusicQueueEntry::key).toSet() != keys ||
        entries.count { it.key in keys } != keys.size
    ) return null
    val order = reordered.iterator()
    return entries.map { if (it.key in keys) order.next().key else it.key }
}

internal fun karaokeTurnMessage(
    singerId: String?,
    current: SongItem?,
    upcoming: List<MusicQueueEntry>,
    positionMs: Long,
    durationMs: Long,
    speed: Float,
): String {
    if (current?.isSungBy(singerId) == true) return "You’re singing now"
    val index = upcoming.indexOfFirst { it.song.isSungBy(singerId) }
    if (index < 0) return "No songs queued for you"
    if (index == 0) return "You’re up next!"
    val currentDuration = durationMs.takeIf { it > 0 } ?: current?.duration?.takeIf { it > 0 }?.times(1000L)
    val ahead = upcoming.take(index).map { it.song.duration?.takeIf { seconds -> seconds > 0 } }
    if ((current != null && currentDuration == null) || ahead.any { it == null }) {
        return "$index ${if (index == 1) "song" else "songs"} before your turn"
    }
    val remaining = if (current != null) (currentDuration!! - positionMs).coerceAtLeast(0) else 0
    val minutes = ceil((remaining + ahead.filterNotNull().sum() * 1000L) /
        ((speed.takeIf { it.isFinite() && it > 0 } ?: 1f) * 60_000.0)).toInt().coerceAtLeast(1)
    return "Your turn in ~$minutes min"
}
