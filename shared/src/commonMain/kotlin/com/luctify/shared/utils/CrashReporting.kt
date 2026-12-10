package com.luctify.shared.utils

import com.luctify.shared.BuildConfig

fun isCrashReportingAvailable(
    @Suppress("UNUSED_PARAMETER") appVersion: String = BuildConfig.APP_VERSION,
): Boolean = false
