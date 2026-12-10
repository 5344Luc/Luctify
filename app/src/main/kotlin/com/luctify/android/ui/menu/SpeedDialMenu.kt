package com.luctify.android.ui.menu

import androidx.compose.runtime.Composable
import com.luctify.shared.db.MusicDatabase
import com.luctify.shared.model.YTItem
import com.luctify.shared.ui.menu.SpeedDialToggle
import org.koin.compose.koinInject
import com.luctify.shared.ui.menu.rememberSpeedDialToggle as rememberSharedSpeedDialToggle

@Composable
internal fun rememberSpeedDialToggle(item: YTItem): SpeedDialToggle = rememberSharedSpeedDialToggle(item, koinInject<MusicDatabase>())
