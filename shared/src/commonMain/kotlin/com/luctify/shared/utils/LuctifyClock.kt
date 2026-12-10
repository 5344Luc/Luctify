package com.luctify.shared.utils

import kotlin.time.Clock

object LuctifyClock {
    fun nowMs(): Long = Clock.System.now().toEpochMilliseconds()
}
