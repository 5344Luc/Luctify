package com.luctify.shared.settings

import com.luctify.shared.model.CollectionSort
import com.luctify.shared.model.PlaylistSongSort
import com.luctify.shared.model.SortDirection
import kotlinx.serialization.Serializable

@Serializable
data class SavedPlaylistSongSorting(
    val sort: PlaylistSongSort,
    val direction: SortDirection,
)

@Serializable
data class SavedPlaylistCollectionSorting(
    val sort: CollectionSort,
    val direction: SortDirection,
)
