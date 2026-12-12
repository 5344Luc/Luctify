package com.luctify.android.ui.screens

import com.luctify.shared.model.KaraokeTurn
import com.luctify.shared.model.SongItem
import com.luctify.shared.playback.MusicQueue
import com.luctify.shared.playback.MusicQueueEntry
import com.luctify.shared.playback.MusicQueueState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KaraokeQueueStateTest {
    @Test
    fun filtersKeepOriginalPositionsAndDuetsCountForBothSingers() {
        val duet = entry(2, "mia", partner = "louie")
        val unassigned = entry(3, "")
        val entries = listOf(entry(1, "mia"), duet, unassigned, entry(4, "louie"))
        assertEquals(listOf(1, 3), entries.queueRows(KaraokeQueueFilter.MINE, "louie").map { it.index })
        assertEquals(listOf(2), entries.queueRows(KaraokeQueueFilter.UNASSIGNED, "louie").map { it.index })
        assertTrue(duet.song.isSungBy("mia"))
    }

    @Test
    fun fairRotationPreservesEveryRequestAndEachPrimarySingersOrder() {
        val entries = listOf(entry(1, "louie"), entry(2, "louie"), entry(3, "louie"), entry(4, "laica"),
            entry(5, "mia"), entry(6, "laica"))
        assertEquals(listOf(1L, 4L, 5L, 2L, 6L, 3L), fairKaraokeOrder(entries, null).map { it.key })
        assertEquals(listOf(4L, 5L, 1L, 6L, 2L, 3L), fairKaraokeOrder(entries, KaraokeTurn("playing", "louie", "Louie")).map { it.key })
        val duet = entry(7, "laica", partner = "louie")
        assertEquals(listOf(5L, 7L), fairKaraokeOrder(listOf(duet, entries[4]), entry(8, "louie").song.karaokeTurn).map { it.key })
    }

    @Test
    fun waitUsesRemainingTimeAndSpeedAndFallsBackToPosition() {
        val current = entry(1, "mia", 180).song
        val upcoming = listOf(entry(2, "laica", 180), entry(3, "louie"))
        assertEquals("Your turn in ~3 min", karaokeTurnMessage("louie", current, upcoming, 120_000, 180_000, 1.5f))
        assertEquals("1 song before your turn", karaokeTurnMessage("louie", current,
            listOf(entry(2, "laica", null), entry(3, "louie")), 0, 180_000, 1f))
        assertEquals("You’re up next!", karaokeTurnMessage("laica", current, upcoming, 0, 180_000, 1f))
        assertEquals("You’re singing now", karaokeTurnMessage("mia", current, upcoming, 0, 180_000, 1f))
        assertEquals("No songs queued for you", karaokeTurnMessage("other", current, upcoming, 0, 180_000, 1f))
    }

    @Test
    fun reorderingKeepsCurrentEntryAndIdenticalVersionsHaveDistinctKeys() {
        val a = entry(1, "louie").song
        val b = entry(2, "mia").song
        val duplicate = entry(3, "louie").song
        val queue = MusicQueue().apply { setQueue(listOf(a, b, duplicate), 0) }
        val original = queue.state.value
        val waiting = original.entries.drop(1)
        assertEquals(a.id, duplicate.id)
        assertEquals(3, original.entries.map { it.key }.toSet().size)
        val keys = original.withUpcomingOrder(waiting, waiting.reversed())!!
        queue.reorder(keys.map { key -> original.entries.indexOfFirst { it.key == key } })
        assertEquals(a, queue.currentSong())
        assertEquals(listOf(a, duplicate, b), queue.state.value.entries.map { it.song })
        assertNull(MusicQueueState(original.entries.dropLast(1), 0).withUpcomingOrder(waiting, waiting.reversed()))
    }

    @Test
    fun assignmentAndSavedQueueRoundTripPreserveDuetAndDuplicates() {
        val ana = KaraokeSinger("ana", "Ana", turnReminder = true)
        val mia = KaraokeSinger("mia", "Mia")
        val assigned = entry(1, "").song.karaokeTurn.assignSinger(ana, mia, "new")
        assertEquals("turn1", assigned.id)
        assertEquals(setOf("ana", "mia"), assigned.singerIds())
        assertEquals(emptySet<String>(), assigned.assignSinger(null, mia, "new").singerIds())
        val song = entry(1, "").song.copy(karaokeTurn = assigned)
        val saved = KaraokeCollection("night", "Friday", listOf(song.asSongbookVersion()), listOf(song, song))
        val books = KaraokeSongbooks(listOf(ana.copy(collections = listOf(saved)), mia), ana.id,
            KaraokePreferences(queueMode = KaraokeQueueMode.FAIR_ROTATION))
        val reopened = loadKaraokeSongbooks(karaokeSongbookJson.encodeToString(books), "", "")
        assertEquals(books, reopened)
    }

    private fun entry(key: Long, singer: String, seconds: Long? = 200, partner: String? = null): MusicQueueEntry =
        MusicQueueEntry(key, SongItem("same-video", "Song $key", null, emptyList(), null, duration = seconds,
            karaokeTurn = KaraokeTurn("turn$key", singer, singer, partnerId = partner, partnerName = partner)))
}
