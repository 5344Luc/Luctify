package com.luctify.android.playback

import com.luctify.shared.model.SongItem
import com.luctify.shared.playback.PlaybackErrorContext
import com.luctify.shared.youtube.playback.PlaybackResource

internal object PlaybackErrorReporter {
    fun setActivePlayback(
        song: SongItem,
        resource: PlaybackResource?,
    ) = Unit

    fun clearActivePlayback() = Unit

    fun report(
        error: Throwable,
        context: PlaybackErrorContext,
    ) = Unit
}
