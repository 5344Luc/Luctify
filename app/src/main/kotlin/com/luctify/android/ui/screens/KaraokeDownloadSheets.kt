@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.luctify.android.ui.screens

import android.text.format.Formatter
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.luctify.android.R
import com.luctify.android.playback.KaraokeVideoTransfer
import com.luctify.android.ui.component.AdaptiveModalBottomSheet
import com.luctify.shared.model.SongItem
import com.luctify.shared.ui.components.rememberModalSheetState

@Composable
internal fun KaraokeDownloadSettingsDialog(
    singer: KaraokeSinger,
    preferences: KaraokePreferences,
    updateSinger: (KaraokeSinger) -> Unit,
    updatePreferences: (KaraokePreferences) -> Unit,
    dismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text("Download settings") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DownloadSetting("Wi-Fi only", preferences.wifiOnlyDownloads) {
                    updatePreferences(preferences.copy(wifiOnlyDownloads = it))
                }
                if (!preferences.wifiOnlyDownloads) {
                    DownloadSetting("Ask before using mobile data", preferences.askBeforeMobileDownloads) {
                        updatePreferences(preferences.copy(askBeforeMobileDownloads = it))
                    }
                }
                DownloadSetting("Automatically download new favorites on unmetered connections", singer.autoDownloadFavorites) {
                    updateSinger(singer.copy(autoDownloadFavorites = it))
                }
                Text("Video quality", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    KaraokeVideoQuality.entries.forEach { quality ->
                        FilterChip(selected = quality == preferences.videoQuality,
                            onClick = { updatePreferences(preferences.copy(videoQuality = quality)) },
                            label = { Text("Up to ${quality.maxHeight}p") })
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = dismiss) { Text("Done") } },
    )
}

@Composable
private fun DownloadSetting(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(checked, onChange)
    }
}

@Composable
internal fun BookDownloadsSheet(
    downloaded: List<SongItem>, transfers: Map<String, KaraokeVideoTransfer>, sizes: Map<String, Long>,
    dismiss: () -> Unit, onRemove: (Set<String>) -> Unit, onRetry: (List<SongItem>) -> Unit,
    onDismissFailed: (Set<String>) -> Unit, onSettings: () -> Unit,
) {
    var selection by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var largest by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val available = remember { context.filesDir.usableSpace }
    val total = downloaded.sumOf { sizes[it.id] ?: 0L }
    val incomplete = transfers.values.filter { it.failure == null }.sumOf(KaraokeVideoTransfer::bytesWritten)
    val failed = transfers.values.filter { it.failure != null }
    AdaptiveModalBottomSheet(onDismissRequest = dismiss,
        sheetState = rememberModalSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded))) {
        LazyColumn(contentPadding = PaddingValues(bottom = 14.dp)) {
            item {
                Text("Manage downloads", Modifier.padding(start = 16.dp, bottom = 12.dp),
                    style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp), shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(Formatter.formatFileSize(context, total), style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold)
                        Text("${queueSongCount(downloaded.size)} available offline")
                        if (available > 0) Text("${Formatter.formatFileSize(context, available)} free on device")
                        if (incomplete > 0) Text("${Formatter.formatFileSize(context, incomplete)} in active downloads")
                        if (available > 0 && total > 0) LinearProgressIndicator(
                            progress = { (total.toDouble() / (total + available)).toFloat() },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                FlowRow(Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    if (downloaded.size > 1) {
                        TextButton(onClick = { largest = !largest }) { Text(if (largest) "Sort by recent" else "Sort by largest") }
                        TextButton(onClick = { selection = ArrayList(downloaded.map(SongItem::id)) }) { Text("Select all") }
                    }
                    if (selection.isNotEmpty()) TextButton(onClick = { onRemove(selection.toSet()) }) {
                        val bytes = selection.sumOf { sizes[it] ?: 0L }
                        Text("Remove ${selection.size} · ${Formatter.formatFileSize(context, bytes)}")
                    }
                    if (failed.isNotEmpty()) TextButton(onClick = { onRetry(failed.map { it.song }) }) { Text("Retry failed") }
                    TextButton(onClick = onSettings) { Text("Download settings") }
                }
                if (downloaded.isEmpty() && transfers.isEmpty()) Text("No karaoke downloads yet.", Modifier.padding(horizontal = 16.dp))
            }
            items(if (largest) downloaded.sortedByDescending { sizes[it.id] ?: 0L } else downloaded, key = SongItem::id) { song ->
                fun toggle() {
                    selection = ArrayList(if (song.id in selection) selection - song.id else selection + song.id)
                }
                ListItem(
                    modifier = Modifier.clickable(onClick = ::toggle),
                    leadingContent = { KaraokeArtwork(song, Modifier.size(48.dp)) },
                    headlineContent = { Text(karaokeDisplay(song).title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                    supportingContent = { sizes[song.id]?.let { Text(Formatter.formatFileSize(context, it)) } },
                    trailingContent = { Checkbox(song.id in selection, onCheckedChange = { toggle() }) },
                )
            }
            items(transfers.values.filter { transfer -> transfer.song.id !in sizes }, key = { "transfer:${it.song.id}" }) { transfer ->
                BookTransferRow(transfer, onRetry = { onRetry(listOf(transfer.song)) }, onDismiss = { onDismissFailed(setOf(transfer.song.id)) })
            }
        }
    }
}

@Composable
internal fun BookTransferRow(transfer: KaraokeVideoTransfer, onRetry: () -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val credit = remember(transfer.song) { karaokeSearchCredit(transfer.song) }
    val progress = transfer.progress
    ListItem(
        colors = ListItemDefaults.colors(containerColor = colors.surface),
        leadingContent = { KaraokeArtwork(transfer.song, Modifier.size(width = 61.dp, height = 51.dp)) },
        headlineContent = { Text(credit.title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        supportingContent = {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                if (credit.artist.isNotBlank()) Text(credit.artist)
                if (transfer.failure != null) {
                    Text(transfer.failure.message, color = colors.error)
                } else {
                    Text(when {
                        progress != null -> if (progress >= 1f) "Verifying video" else "Downloading · ${(progress * 100).toInt()}%"
                        transfer.bytesWritten > 0 -> "Downloading"
                        else -> "Waiting for download"
                    })
                    if (transfer.bytesWritten > 0) {
                        val bytes = Formatter.formatFileSize(context, transfer.bytesWritten)
                        val total = transfer.totalBytes?.let { Formatter.formatFileSize(context, it) }
                        Text(if (total == null) bytes else "$bytes of $total", style = MaterialTheme.typography.labelMedium)
                    }
                    if (progress != null) LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                    else LinearProgressIndicator(Modifier.fillMaxWidth())
                }
            }
        },
        trailingContent = transfer.failure?.let {
            {
                Row {
                    IconButton(onClick = onRetry) { BookIcon(R.drawable.karaoke_symbol_refresh, "Retry ${credit.title}") }
                    IconButton(onClick = onDismiss) { BookIcon(R.drawable.karaoke_symbol_close, "Remove failed task") }
                }
            }
        },
    )
}
