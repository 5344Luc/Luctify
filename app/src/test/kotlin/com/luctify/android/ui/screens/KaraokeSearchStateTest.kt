package com.luctify.android.ui.screens

import com.luctify.shared.model.ArtistTiny
import com.luctify.shared.model.SongItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KaraokeSearchStateTest {
    private fun song(id: String, title: String, artist: String = "Ed Sheeran") =
        SongItem(id, title, null, listOf(ArtistTiny(null, artist)), null)

    @Test
    fun searchHistoryIsDeduplicatedAndCanBeDisabledPerSinger() {
        val owner = KaraokeSinger("owner", "Owner").recordKaraokeSearch("  Café Karaoke ")
            .recordKaraokeSearch("Photograph").recordKaraokeSearch("Cafe Karaoke")
        val guest = KaraokeSinger("guest", "Guest", saveSearchHistory = false).recordKaraokeSearch("Photograph")
        assertEquals(listOf("Cafe Karaoke", "Photograph"), owner.recentSearches)
        assertTrue(guest.recentSearches.isEmpty())
    }

    @Test
    fun relatedVersionsUseActualIdsAndDoNotGroupOtherArtists() {
        val original = song("original", "Photograph")
        val piano = song("piano", "Photograph (Karaoke Version) Piano")
        val otherArtist = song("other", "Photograph", "Nickelback")
        val results = karaokeSearchResults("Photograph Ed Sheeran", listOf(otherArtist, original, piano, piano),
            emptySet(), emptySet(), emptySet(), genreSearch = false)
        assertEquals(original, results.top)
        assertEquals(listOf(piano), results.versions)
        assertEquals(listOf(otherArtist), results.other)
        assertEquals("Piano", karaokeSearchCredit(piano).version)
    }

    @Test
    fun explicitVersionBeatsThePreviouslyPlayedVersion() {
        val original = song("original", "Photograph")
        val lower = song("lower", "Photograph (Karaoke Version - Lower Key)")
        val results = karaokeSearchResults("Photograph lower key", listOf(original, lower),
            setOf(original.id), setOf(original.id), setOf(original.id), genreSearch = false)
        assertEquals(lower, results.top)
    }

    @Test
    fun unrelatedAndGenreResultsDoNotGetATopMatch() {
        val song = song("song", "Photograph")
        assertNull(karaokeSearchResults("Hanggang", listOf(song), emptySet(), emptySet(), emptySet(), false).top)
        assertNull(karaokeSearchResults("Photograph", listOf(song), emptySet(), emptySet(), emptySet(), true).top)
    }

    @Test
    fun providerCreditsAndAccentInsensitiveLocalSearchUseExistingMetadata() {
        val video = song("video", "Ed Sheeran - Photograph (Karaoke Version) | Sing King", "Sing King")
        assertEquals(KaraokeSearchCredit("Photograph", "Ed Sheeran", null, "Sing King"), karaokeSearchCredit(video))
        assertTrue(video.matchesKaraokeSearch("ed PHOTO"))
        assertTrue(song("cafe", "Café").matchesKaraokeSearch("cafe"))
        assertFalse(video.matchesKaraokeSearch("ed Buwan"))
        assertEquals("Regression Video", karaokeSearchCredit(song("fixture", "Regression Karaoke Video")).title)
    }
}
