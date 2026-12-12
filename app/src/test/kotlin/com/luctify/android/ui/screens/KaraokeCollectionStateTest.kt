package com.luctify.android.ui.screens

import com.luctify.shared.model.ArtistTiny
import com.luctify.shared.model.KaraokeTurn
import com.luctify.shared.model.SongItem
import org.junit.Assert.*
import org.junit.Test

class KaraokeCollectionStateTest {
    @Test
    fun legacyLibraryLoadsWithoutMigratingOrChangingItsOwnership() {
        val legacy = """{"activeSingerId":"a","singers":[{"id":"a","name":"Ana","collections":[{"id":"c","name":"Set"}]},{"id":"b","name":"Ben"}]}"""
        val books = loadKaraokeSongbooks(legacy, "", "")
        assertEquals(CollectionCover(), books.activeSinger.collections.single().cover)
        assertTrue(books.activeSinger.songbookGrid)
        assertTrue(books.copy(activeSingerId = "b").activeSinger.collections.isEmpty())
    }

    @Test
    fun collectionCoverAndDisplayPreferencesRoundTrip() {
        val cover = CollectionCover(CollectionCoverType.PHOTO, "file:///covers/ana.jpg", CollectionAccent.TERTIARY)
        val collection = KaraokeCollection("c", "Set", listOf(song("version")), description = "First set",
            cover = cover, pinned = true, autoDownload = true, createdAt = 1, updatedAt = 2)
        val singer = KaraokeSinger("a", "Ana", collections = listOf(collection), songbookGrid = false, collectionSort = CollectionSort.CUSTOM)
        val books = KaraokeSongbooks(listOf(singer, KaraokeSinger("b", "Ben")), singer.id)
        assertEquals(books, loadKaraokeSongbooks(karaokeSongbookJson.encodeToString(books), "", ""))
    }

    @Test
    fun membershipDeduplicatesExactVersionsAndPreservesIndependentCollections() {
        val version = song("original").copy(karaokeTurn = KaraokeTurn("turn", "a", "Ana"))
        val alternate = song("alternate")
        val first = KaraokeCollection("a", "One").withAddedSongs(listOf(version, version, alternate), 500)
        val second = KaraokeCollection("b", "Two").withAddedSongs(listOf(version), 501)
        assertEquals(listOf("original", "alternate"), first.songs.map(SongItem::id))
        assertNull(first.songs.first().karaokeTurn)
        assertEquals(500L, first.updatedAt)
        assertEquals(first, first.withAddedSongs(listOf(version), 999))
        assertEquals(listOf("original"), second.songs.map(SongItem::id))
    }

    @Test
    fun pinningAndSortingDoNotChangeSongOrder() {
        val songs = listOf(song("second"), song("first"))
        val z = KaraokeCollection("z", "Zulu", songs, pinned = true)
        val a = KaraokeCollection("a", "Alpha", updatedAt = 10)
        val b = KaraokeCollection("b", "Beta", updatedAt = 11)
        val entries = listOf(b, z, a)
        assertEquals(listOf(z, a, b), entries.songbookSorted(CollectionSort.NAME))
        assertEquals(listOf(z, b, a), entries.songbookSorted(CollectionSort.UPDATED))
        assertEquals(entries, entries.moveCollection("z", "a"))
        assertEquals(listOf(z, a, b), entries.moveCollection("b", "a").songbookSorted(CollectionSort.CUSTOM))
        assertEquals(songs, z.songs)
    }

    @Test
    fun downloadAggregationAndQueueDuplicatesUseActualVersionIds() {
        val first = song("saved")
        val second = song("pending")
        val third = song("new")
        val songs = listOf(first, first, second, third)
        val availability = songs.collectionAvailability(setOf("saved"), setOf("pending"))
        assertEquals(CollectionAvailability(3, 1, 1, listOf(third)), availability)
        assertFalse(availability.offline)
        assertFalse(emptyList<SongItem>().collectionAvailability(emptySet(), emptySet()).offline)
        assertEquals(songs, songs.newQueueVersions(setOf("saved"), false))
        assertEquals(listOf(second, third), songs.newQueueVersions(setOf("saved"), true))
        assertTrue(first.matchesSongbook("provider"))
        assertTrue(first.matchesSongbook(" SaV "))
    }

    private fun song(id: String) = SongItem(id, "Song $id", null, listOf(ArtistTiny(null, "Provider")), null)
}
