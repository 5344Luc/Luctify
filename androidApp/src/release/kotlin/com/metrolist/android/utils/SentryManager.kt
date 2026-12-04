package com.metrolist.android.utils

import android.app.Application
import com.metrolist.shared.playback.PlaybackClientStats

object SentryManager {
    fun initialize(application: Application) = Unit

    suspend fun reportPlaybackClientStats() {
        PlaybackClientStats.takeReportOnLaunch()
    }

    fun setEnabled(enabled: Boolean) = Unit
}
