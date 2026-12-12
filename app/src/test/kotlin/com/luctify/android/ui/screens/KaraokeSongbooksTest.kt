package com.luctify.android.ui.screens

import com.luctify.shared.model.ArtistTiny
import com.luctify.shared.model.KaraokeTurn
import com.luctify.shared.model.SongItem
import com.luctify.shared.playback.MusicQueue
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class KaraokeSongbooksTest {
    @Test
    fun legacySavedVersionBecomesFavoriteAndIsNotReimported() {
        val legacy = "video1\tSong (Karaoke)\tArtist\t\t210"
        val initial = loadKaraokeSongbooks("", legacy, "Ana")
        assertEquals(KaraokePreferences(), initial.preferences)
        val favorite = initial.activeSinger.favorites.single()
        assertEquals("video1", favorite.id)
        assertEquals(210L, favorite.duration)

        val updated = initial.updateSinger(initial.activeSingerId) { it.copy(favorites = it.favorites.toggleSong(favorite)) }
        val reopened = loadKaraokeSongbooks(karaokeSongbookJson.encodeToString(updated), legacy, "Ana")
        assertEquals(emptyList<SongItem>(), reopened.activeSinger.favorites)
    }

    @Test
    fun karaokePreferencesAndSingerPhotoSurviveReopen() {
        val initial = loadKaraokeSongbooks("", "", "Ana")
        val photo = "file:///example/singer.image"
        val preferences = KaraokePreferences(openPlayerAutomatically = false, videoQuality = KaraokeVideoQuality.STANDARD)
        val updated = initial.updateSinger(initial.activeSingerId) { it.copy(photoUri = photo, useCartoonAvatar = true) }
            .copy(preferences = preferences)

        val reopened = loadKaraokeSongbooks(karaokeSongbookJson.encodeToString(updated), "", "Ana")
        assertEquals(preferences, reopened.preferences)
        assertEquals(photo, reopened.activeSinger.photoUri)
        assertNull(reopened.activeSinger.profilePhoto(null))
        assertEquals(photo, reopened.activeSinger.copy(useCartoonAvatar = false).profilePhoto(null))
    }

    @Test
    fun legacyAudioChoiceDoesNotPreventLoadingSingerData() {
        val old = """{"downloadFormat":"AUDIO","downloadVersionIds":["video1"],"activeSingerId":"old","singers":[{"id":"old","name":"Ana"}]}"""
        val reopened = loadKaraokeSongbooks(old, "", "Other")
        assertEquals("old", reopened.activeSinger.id)
        assertEquals(KaraokePreferences(), reopened.preferences)
        assertEquals("For you", reopened.activeSinger.discoveryCategory)
        assertEquals(emptyList<String>(), reopened.activeSinger.mixOrder)
        assertEquals(emptySet<String>(), reopened.activeSinger.hiddenMixes)
    }

    @Test
    fun discoveryCategoryAndMixPreferencesBelongToEachSinger() {
        val ana = KaraokeSinger("ana", "Ana", discoveryCategory = "Bisaya", mixOrder = listOf("genre:Bisaya", "genre:OPM"),
            hiddenMixes = setOf("genre:OPM"))
        val ben = KaraokeSinger("ben", "Ben", discoveryCategory = "Duets")
        val books = KaraokeSongbooks(listOf(ana, ben), ben.id)

        val reopened = loadKaraokeSongbooks(karaokeSongbookJson.encodeToString(books), "", "")
        assertEquals(ben, reopened.activeSinger)
        assertEquals(ana, reopened.copy(activeSingerId = ana.id).activeSinger)
    }

    @Test
    fun presentationCleansKnownCreditsWithoutChangingSourceMetadata() {
        val song = SongItem("video1", "Lady Gaga - Always Remember Us This Way (Karaoke Version) Sing King", null,
            listOf(ArtistTiny(null, "Sing King")), null, canonicalArtists = listOf(ArtistTiny(null, "Lady Gaga")))
        val boulevard = SongItem("video2", "Boulevard - Dan Byrd (Karaoke Version) songs lyrics", null,
            listOf(ArtistTiny(null, "Dan Byrd")), null)

        assertEquals(KaraokeDisplay("Always Remember Us This Way", "Lady Gaga"), karaokeDisplay(song))
        assertEquals(KaraokeDisplay("Boulevard", "Dan Byrd"), karaokeDisplay(boulevard))
        assertEquals("Sing King", song.artists.single().name)
        assertEquals(KaraokeDisplay("Boulevard (Live at Wembley)", "Dan Byrd"),
            karaokeDisplay(boulevard.copy(title = "Boulevard (Karaoke Version) (Live at Wembley)")))
    }

    @Test
    fun collectionRoundTripPreservesExactVersionAndSingerOwnership() {
        val initial = loadKaraokeSongbooks("", "", "Ana")
        val version = SongItem("video1", "Song", null, emptyList(), null, endpointParams = "version-params")
        val second = KaraokeSinger("singer2", "Ben")
        val collection = KaraokeCollection("collection1", "Duets", listOf(version))
        val updated = initial.updateSinger(initial.activeSingerId) {
            it.copy(collections = listOf(collection), favorites = listOf(version))
        }.let { it.copy(singers = it.singers + second, activeSingerId = second.id) }

        val reopened = loadKaraokeSongbooks(karaokeSongbookJson.encodeToString(updated), "", "Ana")
        assertEquals(emptyList<KaraokeCollection>(), reopened.activeSinger.collections)
        val originalSinger = reopened.copy(activeSingerId = initial.activeSingerId).activeSinger
        assertEquals(version, originalSinger.collections.single().songs.single())
        assertEquals(version, originalSinger.favorites.single())
    }

    @Test
    fun twoSingersCanReserveOneVersionAndPendingTurnRemainsFirstUntilItPlays() {
        val song = SongItem("video1", "Song", null, emptyList(), null)
        val first = song.copy(karaokeTurn = KaraokeTurn("turn1", "singer1", "Ana"))
        val second = song.copy(karaokeTurn = KaraokeTurn("turn2", "singer2", "Ben"))
        val queue = MusicQueue().apply {
            setQueue(listOf(first), 0)
            addToQueue(second, preventDuplicates = false)
        }

        val pending = queue.state.value.karaokeUpcoming(null)
        assertEquals(listOf(first, second), pending.map { it.song })
        assertNotEquals(pending[0].key, pending[1].key)
        assertEquals(listOf(second), queue.state.value.karaokeUpcoming("turn1").map { it.song })
    }
}
