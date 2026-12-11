@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.luctify.android.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.luctify.shared.listentogether.ListenTogetherConnectionState
import com.luctify.shared.listentogether.ListenTogetherManager
import com.luctify.shared.listentogether.ListenTogetherRoomRole
import com.luctify.shared.listentogether.network.UserInfo
import com.luctify.shared.listentogether.toSongItem
import com.luctify.shared.model.SongItem
import com.luctify.shared.ui.icons.LuctifyIcons

@Composable
internal fun KaraokeRoomMemberStrip(members: List<UserInfo>, localMemberId: String?, localAvatar: String?, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val online = members.filter { it.isConnected }.sortedByDescending { it.isHost }
    val shown = online.take(3)
    val more = online.size - shown.size
    Row(
        modifier = Modifier.heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Open room, ${online.size} connected" },
        horizontalArrangement = Arrangement.spacedBy((-5).dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        shown.forEach { member ->
            Surface(shape = CircleShape, border = BorderStroke(1.5.dp, colors.surface)) {
                KaraokeSingerAvatar(member.username, localAvatar.takeIf { member.userId == localMemberId }, 30.dp)
            }
        }
        Surface(
            modifier = Modifier.padding(start = if (shown.isEmpty()) 0.dp else 8.dp),
            shape = CircleShape,
            color = colors.surfaceContainerHigh,
            contentColor = colors.onSurfaceVariant,
            border = BorderStroke(1.dp, colors.outlineVariant),
        ) {
            Box(Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                if (more > 0) Text("+$more", style = MaterialTheme.typography.labelSmall)
                else Icon(LuctifyIcons.Filled.Add, contentDescription = null, modifier = Modifier.size(15.dp))
            }
        }
    }
}

@Composable
internal fun KaraokeRoomDialog(manager: ListenTogetherManager, singer: String, avatar: String?, onDismiss: () -> Unit) {
    val room by manager.roomState.collectAsStateWithLifecycle()
    val role by manager.role.collectAsStateWithLifecycle()
    val localId by manager.userId.collectAsStateWithLifecycle()
    val waiting by manager.roomRequestPending.collectAsStateWithLifecycle()
    val joinPending by manager.joinRequestPending.collectAsStateWithLifecycle()
    val joinSubmitted by manager.joinRequestSubmitted.collectAsStateWithLifecycle()
    val connection by manager.connectionState.collectAsStateWithLifecycle()
    val joinRequests by manager.pendingJoinRequests.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var code by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf(false) }
    var confirmLeave by rememberSaveable { mutableStateOf(false) }
    val activeRoom = room
    val host = role == ListenTogetherRoomRole.HOST

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet, containerColor = colors.surface) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 22.dp, end = 22.dp, bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Karaoke room", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    if (activeRoom != null) {
                        Text(
                            when (connection) {
                                ListenTogetherConnectionState.CONNECTED -> if (host) "Hosting" else "Joined as singer"
                                ListenTogetherConnectionState.RECONNECTING, ListenTogetherConnectionState.CONNECTING -> "Reconnecting…"
                                else -> "Disconnected"
                            },
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(LuctifyIcons.Outlined.KeyboardArrowDown, contentDescription = "Minimize room")
                }
            }
            if (activeRoom == null) {
                Text("Share one screen for playback while singers queue from their phones.")
                Button(enabled = !waiting && !joinPending, onClick = { error = !manager.createRoom(singer, karaoke = true) },
                    modifier = Modifier.fillMaxWidth()) { Text("Host a room") }
                OutlinedTextField(
                    value = code,
                    onValueChange = {
                        code = it.filter(Char::isLetterOrDigit).take(8).uppercase()
                        error = false
                    },
                    enabled = !waiting && !joinPending,
                    label = { Text("Room code") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(enabled = code.isNotBlank() && !waiting && !joinPending,
                    onClick = { error = !manager.joinRoom(code, singer, karaoke = true) }) { Text("Join as singer") }
                if (joinPending) {
                    Text(if (joinSubmitted) "Waiting for the host to approve you…" else "Joining room…")
                    TextButton(onClick = manager::cancelJoinRequest) { Text("Cancel request") }
                } else if (waiting) Text("Creating room…")
                else if (error || connection == ListenTogetherConnectionState.ERROR) Text("Couldn’t open the room.", color = colors.error)
            } else {
                Surface(shape = RoundedCornerShape(20.dp), color = colors.primaryContainer, contentColor = colors.onPrimaryContainer) {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        Text("Room code", style = MaterialTheme.typography.labelLarge)
                        Text(activeRoom.roomCode, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Row {
                            TextButton(onClick = {
                                context.getSystemService(ClipboardManager::class.java)
                                    ?.setPrimaryClip(ClipData.newPlainText("Karaoke room code", activeRoom.roomCode))
                            }) { Text("Copy code") }
                            TextButton(onClick = {
                                val invite = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "Join my Luctify karaoke room. Open Karaoke Mode, tap Host, and enter ${activeRoom.roomCode}.")
                                }
                                context.startActivity(Intent.createChooser(invite, "Invite singers"))
                            }) { Text("Invite singers") }
                        }
                    }
                }
                KaraokeHostPlayback(activeRoom.currentTrack?.toSongItem(), isPlaying = activeRoom.isPlaying)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val online = activeRoom.users.count { it.isConnected }
                    Text("Members · $online online", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    activeRoom.users.sortedByDescending { it.isHost }.forEach { member ->
                        Row(Modifier.fillMaxWidth().heightIn(min = 46.dp), verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            KaraokeSingerAvatar(member.username, avatar.takeIf { member.userId == localId }, 34.dp)
                            Text(member.username, Modifier.weight(1f), fontWeight = FontWeight.Medium)
                            val status = if (!member.isConnected) "Offline" else if (member.userId == localId) {
                                if (member.isHost) "Host · You" else "You"
                            } else if (member.isHost) "Host" else "Singer"
                            Text(status, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                        }
                    }
                }
                if (host && joinRequests.isNotEmpty()) {
                    Column {
                        Text("Join requests", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        joinRequests.forEach { request ->
                            Text(request.username)
                            Row {
                                TextButton(onClick = { manager.approveJoin(request.userId) }) { Text("Approve") }
                                TextButton(onClick = { manager.rejectJoin(request.userId) }) { Text("Decline") }
                            }
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Room queue · ${activeRoom.queue.size}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    if (activeRoom.queue.isEmpty()) Text("No songs queued.")
                    activeRoom.queue.forEachIndexed { index, track ->
                        val name = activeRoom.users.firstOrNull { it.userId == track.suggestedBy }?.username ?: track.suggestedBy
                        Text("${index + 1}. ${track.title}" + (name?.let { " · $it" } ?: ""))
                    }
                }
                TextButton(onClick = { confirmLeave = true }) { Text("Leave room", color = colors.error) }
            }
        }
    }
    if (confirmLeave) {
        AlertDialog(
            onDismissRequest = { confirmLeave = false },
            title = { Text("Leave karaoke room?") },
            confirmButton = { TextButton(onClick = {
                manager.leaveRoom()
                confirmLeave = false
                onDismiss()
            }) { Text("Leave room") } },
            dismissButton = { TextButton(onClick = { confirmLeave = false }) { Text("Cancel") } },
        )
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun KaraokeSettingsDialog(
    preferences: KaraokePreferences,
    onUpdate: (KaraokePreferences) -> Unit,
    onDismiss: () -> Unit,
    onExit: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Karaoke settings") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("Open full player automatically", fontWeight = FontWeight.SemiBold)
                        Text("On this device when a turn starts.", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = preferences.openPlayerAutomatically,
                        onCheckedChange = { onUpdate(preferences.copy(openPlayerAutomatically = it)) })
                }
                Text("Offline video quality", fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KaraokeVideoQuality.entries.forEach { quality ->
                        FilterChip(selected = quality == preferences.videoQuality,
                            onClick = { onUpdate(preferences.copy(videoQuality = quality)) },
                            label = { Text("Up to ${quality.maxHeight}p") })
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
        dismissButton = { TextButton(onClick = onExit) { Text("Music Mode") } },
    )
}

@Composable
internal fun KaraokeHostPlayback(song: SongItem?, modifier: Modifier = Modifier, isPlaying: Boolean = true) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colors.secondaryContainer,
        contentColor = colors.onSecondaryContainer,
    ) {
        Row(
            Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (song != null) KaraokeArtwork(song, Modifier.size(60.dp))
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    when {
                        song == null -> "Host playback"
                        isPlaying -> "Playing on the host device"
                        else -> "Paused on the host device"
                    },
                    style = MaterialTheme.typography.labelLarge,
                )
                Text(song?.title ?: "Waiting for the host", style = MaterialTheme.typography.titleMedium)
                if (song != null) KaraokeArtist(song, color = colors.onSecondaryContainer)
            }
        }
    }
}
