package com.luctify.android.ui.screens

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.luctify.shared.ui.components.images.AsyncImage
import com.luctify.shared.ui.icons.LuctifyIcons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.UUID

@Composable
internal fun KaraokeSingerAvatar(name: String, photo: String?, size: Dp) {
    Box(Modifier.size(size).clip(CircleShape)) {
        KaraokeCartoonAvatar(name, Modifier.matchParentSize())
        if (!photo.isNullOrBlank()) AsyncImage(photo, modifier = Modifier.matchParentSize())
    }
}

private data class CartoonColors(val backdrop: Color, val skin: Color, val hair: Color, val headphones: Color)

private val cartoonPalettes = listOf(
    CartoonColors(Color(0xFFC8DDBB), Color(0xFFF2BD91), Color(0xFF513232), Color(0xFF47634E)),
    CartoonColors(Color(0xFFE7D2ED), Color(0xFFB67B56), Color(0xFF38282C), Color(0xFF634B7B)),
    CartoonColors(Color(0xFFFFDFC1), Color(0xFFFFCDAC), Color(0xFF693B2D), Color(0xFF945345)),
    CartoonColors(Color(0xFFCDE3EF), Color(0xFFD6A274), Color(0xFF303341), Color(0xFF385B79)),
)

@Composable
private fun KaraokeCartoonAvatar(name: String, modifier: Modifier) {
    val palette = cartoonPalettes[name.trim().lowercase().hashCode().ushr(1) % cartoonPalettes.size]
    Canvas(modifier) {
        val unit = size.minDimension
        fun point(x: Float, y: Float) = Offset(x * unit, y * unit)
        fun bounds(width: Float, height: Float) = Size(width * unit, height * unit)

        drawRect(palette.backdrop)
        drawCircle(palette.headphones, unit * .38f, point(.50f, 1.08f))
        drawCircle(palette.hair, unit * .30f, point(.50f, .46f))
        drawCircle(palette.skin, unit * .23f, point(.50f, .54f))
        drawOval(palette.hair, point(.29f, .28f), bounds(.42f, .14f))
        drawArc(
            palette.headphones, 180f, 180f, false, point(.17f, .14f), bounds(.66f, .67f),
            style = Stroke(width = unit * .055f, cap = StrokeCap.Round),
        )
        drawOval(palette.headphones, point(.16f, .44f), bounds(.13f, .20f))
        drawOval(palette.headphones, point(.71f, .44f), bounds(.13f, .20f))
        drawCircle(palette.hair, unit * .025f, point(.42f, .52f))
        drawCircle(palette.hair, unit * .025f, point(.58f, .52f))
        drawArc(
            palette.hair, 15f, 150f, false, point(.43f, .58f), bounds(.14f, .065f),
            style = Stroke(width = unit * .023f, cap = StrokeCap.Round),
        )
    }
}

@Composable
internal fun KaraokeSingerMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    singers: List<KaraokeSinger>,
    active: KaraokeSinger,
    defaultPhoto: String?,
    onSelect: (KaraokeSinger) -> Unit,
    onEdit: (KaraokeSinger) -> Unit,
    onCreate: () -> Unit,
    onSettings: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(min = 244.dp, max = 300.dp),
        offset = DpOffset(0.dp, 6.dp),
        shape = RoundedCornerShape(24.dp),
        containerColor = colors.surfaceContainerLow,
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Column(Modifier.padding(horizontal = 10.dp)) {
            Text("Switch singer", Modifier.padding(start = 10.dp, top = 8.dp, bottom = 10.dp),
                style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            singers.forEach { singer ->
                val selected = singer.id == active.id
                val photo = singer.profilePhoto(defaultPhoto)
                Surface(
                    onClick = { onSelect(singer) },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp).heightIn(min = 62.dp),
                    color = if (selected) colors.primaryContainer else colors.surfaceContainerLow,
                    contentColor = if (selected) colors.onPrimaryContainer else colors.onSurface,
                ) {
                    Row(
                        Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        KaraokeSingerAvatar(singer.name, photo, 43.dp)
                        Text(singer.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (selected) Icon(LuctifyIcons.Filled.Check, contentDescription = "Active singer")
                    }
                }
            }
            HorizontalDivider(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), color = colors.outlineVariant)
            TextButton(onClick = { onEdit(active) }, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(LuctifyIcons.Outlined.Edit, contentDescription = null)
                    Text("Edit profile", fontWeight = FontWeight.SemiBold)
                }
            }
            TextButton(onClick = onCreate, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(LuctifyIcons.Filled.Add, contentDescription = null)
                    Text("New singer", fontWeight = FontWeight.SemiBold)
                }
            }
            TextButton(onClick = onSettings, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(LuctifyIcons.Outlined.Settings, contentDescription = null)
                    Text("Karaoke settings", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
internal fun KaraokeSingerEditor(
    singer: KaraokeSinger?,
    defaultPhoto: String?,
    onDismiss: () -> Unit,
    onSave: (KaraokeSinger) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    var name by rememberSaveable { mutableStateOf(singer?.name.orEmpty()) }
    var selectedPhoto by rememberSaveable { mutableStateOf<String?>(null) }
    var useCartoonAvatar by rememberSaveable { mutableStateOf(singer?.useCartoonAvatar == true) }
    var saving by remember { mutableStateOf(false) }
    var photoError by rememberSaveable { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            selectedPhoto = uri.toString()
            useCartoonAvatar = false
            photoError = false
        }
    }
    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(if (singer == null) "New singer" else "Edit singer", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                        .background(Brush.linearGradient(listOf(colors.surfaceContainer, colors.primaryContainer)))
                        .padding(vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    val photo = selectedPhoto ?: singer?.photoUri ?: defaultPhoto
                    KaraokeSingerAvatar(name.ifBlank { "Singer" }, photo.takeUnless { useCartoonAvatar }, 66.dp)
                    TextButton(
                        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        enabled = !saving,
                    ) {
                        Icon(LuctifyIcons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Choose photo", Modifier.padding(start = 8.dp))
                    }
                    if (photo != null) {
                        TextButton(onClick = {
                            useCartoonAvatar = !useCartoonAvatar
                            photoError = false
                        }, enabled = !saving) {
                            Text(if (useCartoonAvatar) "Use photo" else "Use cartoon avatar")
                        }
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(64) },
                    label = { Text("Singer name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (photoError) Text("Couldn’t save that photo. Choose an image under 12 MB.", color = colors.error)
            }
        },
        confirmButton = {
            Button(enabled = name.isNotBlank() && !saving, onClick = {
                val original = (singer ?: KaraokeSinger(UUID.randomUUID().toString(), name.trim()))
                    .copy(name = name.trim(), useCartoonAvatar = useCartoonAvatar)
                val picked = selectedPhoto.takeUnless { useCartoonAvatar }
                if (picked == null) {
                    onSave(original)
                } else {
                    saving = true
                    scope.launch {
                        val saved = copySingerPhoto(context, picked)
                        saving = false
                        if (saved == null) photoError = true
                        else onSave(original.copy(photoUri = saved))
                    }
                }
            }) { Text(if (saving) "Saving…" else "Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !saving) { Text("Cancel") }
        },
    )
}

private suspend fun copySingerPhoto(context: Context, source: String): String? = withContext(Dispatchers.IO) {
    val folder = File(context.filesDir, "karaoke-singer-photos")
    if (!folder.isDirectory && !folder.mkdirs()) return@withContext null
    val target = File(folder, "${UUID.randomUUID()}.image")
    var complete = false
    try {
        val input = context.contentResolver.openInputStream(source.toUri()) ?: return@withContext null
        input.use { photo ->
            target.outputStream().buffered().use { output ->
                val buffer = ByteArray(32 * 1024)
                var bytes = 0
                while (true) {
                    ensureActive()
                    val count = photo.read(buffer)
                    if (count < 0) break
                    bytes += count
                    if (bytes > 12 * 1024 * 1024) return@withContext null
                    output.write(buffer, 0, count)
                }
                complete = bytes > 0
            }
        }
        target.toUri().toString().takeIf { complete }
    } catch (_: IOException) {
        complete = false
        null
    } catch (_: SecurityException) {
        complete = false
        null
    } finally {
        if (!complete) target.delete()
    }
}

internal fun removeReplacedSingerPhoto(context: Context, uri: String?) {
    val local = uri?.toUri()?.takeIf { it.scheme == "file" }?.path ?: return
    val file = File(local)
    val folder = File(context.filesDir, "karaoke-singer-photos")
    if (file.parentFile == folder && file.name.endsWith(".image")) file.delete()
}
