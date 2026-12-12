package com.luctify.android.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.luctify.android.R
import com.luctify.shared.model.SongItem
import com.luctify.shared.playback.MusicQueueEntry
import com.luctify.shared.ui.haptics.HapticEvent
import com.luctify.shared.ui.haptics.rememberMetrolistHaptics

@Composable
internal fun KaraokeTurnReminderEffect(
    singer: KaraokeSinger,
    singerId: String?,
    current: SongItem?,
    next: MusicQueueEntry?,
    snackbar: SnackbarHostState,
    onReminded: (String) -> Unit,
) {
    val context = LocalContext.current
    val notifications = remember(context) { NotificationManagerCompat.from(context) }
    val haptics = rememberMetrolistHaptics()
    val tag = "karaoke-turn:${singer.id}"
    val turnId = next?.song?.karaokeTurn?.id
    val isNext = singer.turnReminder && current?.isSungBy(singerId) != true &&
        next?.song?.isSungBy(singerId) == true && turnId != null
    DisposableEffect(tag) {
        onDispose { notifications.cancel(tag, 0) }
    }
    LaunchedEffect(singer.id, isNext, turnId) {
        notifications.cancel(tag, 0)
        if (!isNext || next == null || turnId == null || turnId in singer.remindedTurns) return@LaunchedEffect
        onReminded(turnId)
        val title = "${singer.name}, you’re up next!"
        val song = karaokeDisplay(next.song).title
        haptics.perform(HapticEvent.CONFIRM)
        if (!postTurnReminder(context, notifications, tag, title, song)) snackbar.showSnackbar("$title · $song")
    }
}

private fun postTurnReminder(context: Context, manager: NotificationManagerCompat, tag: String, title: String, song: String): Boolean {
    if (!manager.areNotificationsEnabled() || (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
    ) return false
    val channel = "karaoke_turns"
    manager.createNotificationChannel(NotificationChannelCompat.Builder(channel, NotificationManagerCompat.IMPORTANCE_LOW)
        .setName("Karaoke turns").build())
    if (manager.getNotificationChannelCompat(channel)?.importance == NotificationManagerCompat.IMPORTANCE_NONE) return false
    return runCatching {
        manager.notify(tag, 0, NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(song)
            .setSilent(true)
            .setAutoCancel(true)
            .build())
    }.isSuccess
}
