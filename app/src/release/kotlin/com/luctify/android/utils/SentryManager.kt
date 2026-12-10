package com.luctify.android.utils

import android.app.Application
import com.luctify.shared.playback.PlaybackClientStats

object SentryManager {
    fun initialize(application: Application) = Unit

    suspend fun reportPlaybackClientStats() {
        PlaybackClientStats.takeReportOnLaunch()
    }

    fun setEnabled(enabled: Boolean) = Unit
}
