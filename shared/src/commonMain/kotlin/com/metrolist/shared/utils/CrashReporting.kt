package com.metrolist.shared.utils

import com.metrolist.shared.BuildConfig

fun isCrashReportingAvailable(
    @Suppress("UNUSED_PARAMETER") appVersion: String = BuildConfig.APP_VERSION,
): Boolean = false
