package com.luctify.shared.ui.menu

import com.luctify.shared.api.playlistSongs
import com.luctify.shared.model.AlbumItem
import com.luctify.shared.model.ArtistItem
import com.luctify.shared.model.EpisodeItem
import com.luctify.shared.model.PlaylistItem
import com.luctify.shared.model.PodcastItem
import com.luctify.shared.model.SongItem
import com.luctify.shared.model.YTItem
import com.luctify.shared.model.toSongItem
import com.luctify.shared.state.GlobalYouTubeRepository

suspend fun loadMediaItemSongs(item: YTItem): List<SongItem> {
    val repository = GlobalYouTubeRepository.instance
    return when (item) {
        is SongItem -> {
            listOf(item)
        }

        is EpisodeItem -> {
            listOf(item.toSongItem())
        }

        is AlbumItem -> {
            repository.getAlbum(item.id)?.songs.orEmpty()
        }

        is ArtistItem -> {
            repository.getArtistSongs(item.id)
        }

        is PlaylistItem -> {
            repository.getPlaylist(item.id).playlistSongs()
        }

        is PodcastItem -> {
            // Every page, so playback covers the whole podcast and can start from its first episode.
            buildList {
                repository.getPodcastPages(item.id).collect { page -> page.episodes.mapTo(this) { it.toSongItem(page.podcast.title) } }
            }
        }

        else -> {
            emptyList()
        }
    }
}
