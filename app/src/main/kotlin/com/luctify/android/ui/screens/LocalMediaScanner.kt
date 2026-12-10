package com.luctify.android.ui.screens

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.MediaStore
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.luctify.shared.model.AlbumTiny
import com.luctify.shared.model.ArtistTiny
import com.luctify.shared.model.SongItem
import com.luctify.shared.settings.isPathExcludedFromLocalFiles
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

data class LocalFolderKey(
    val volumeName: String,
    val folderPath: String,
) {
    val isSdCard: Boolean
        get() = isSdCardVolume(volumeName)

    val displayName: String
        get() = folderDisplayName(folderPath)
}

internal val pendingLocalFolderState = mutableStateOf<LocalFolderKey?>(null)

data class LocalAudioTrack(
    val song: SongItem,
    val volumeName: String,
    val isSdCard: Boolean,
    val folderPath: String?,
)

fun localAudioPermissionName(): String =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

fun hasLocalAudioPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, localAudioPermissionName()) == PackageManager.PERMISSION_GRANTED

fun getMountedMediaVolumes(context: Context): Set<String> =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        runCatching { MediaStore.getExternalVolumeNames(context) }
            .getOrDefault(setOf(MediaStore.VOLUME_EXTERNAL_PRIMARY))
    } else {
        setOf(MediaStore.VOLUME_EXTERNAL)
    }

fun isSdCardVolume(volumeName: String): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
        volumeName.isNotBlank() &&
        volumeName != MediaStore.VOLUME_EXTERNAL_PRIMARY &&
        volumeName != MediaStore.VOLUME_EXTERNAL

fun folderDisplayName(folderPath: String): String =
    folderPath.substringAfterLast('/').ifBlank { folderPath }

suspend fun queryAllLocalAudioTracks(
    context: Context,
    unknownArtist: String,
    excludedPaths: List<String>,
): List<LocalAudioTrack> =
    withContext(Dispatchers.IO) {
        if (!hasLocalAudioPermission(context)) return@withContext emptyList()

        val volumes = getMountedMediaVolumes(context)
        val pathColumn =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Audio.Media.RELATIVE_PATH
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Audio.Media.DATA
            }
        val projection =
            arrayOf(
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.ALBUM,
                MediaStore.Audio.Media.ALBUM_ID,
                MediaStore.Audio.Media.DURATION,
                MediaStore.Audio.Media.IS_MUSIC,
                pathColumn,
            )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 OR ${MediaStore.Audio.Media.DURATION} >= 10000"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"
        val albumArtBaseUri = "content://media/external/audio/albumart".toUri()
        val seenIds = HashSet<Long>()
        val results = mutableListOf<LocalAudioTrack>()

        for (volumeName in volumes) {
            val contentUri =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    MediaStore.Audio.Media.getContentUri(volumeName)
                } else {
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                }
            val isSdCard = isSdCardVolume(volumeName)

            runCatching {
                context.contentResolver.query(contentUri, projection, selection, null, sortOrder)?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                    val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                    val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                    val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                    val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                    val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                    val pathCol = cursor.getColumnIndex(pathColumn)

                    while (cursor.moveToNext()) {
                        val rawPath = if (pathCol >= 0) cursor.getString(pathCol) else null
                        val folderPath = normalizeFolderPath(rawPath)
                        if (isPathExcludedFromLocalFiles(folderPath, excludedPaths)) continue

                        val mediaId = cursor.getLong(idCol)
                        if (!seenIds.add(mediaId)) continue

                        val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: continue
                        val rawArtist = cursor.getString(artistCol)?.takeIf { it.isNotBlank() && it != "<unknown>" }
                        val artistName = rawArtist ?: unknownArtist
                        val albumName = cursor.getString(albumCol)?.takeIf { it.isNotBlank() && it != "<unknown>" }
                        val albumId = cursor.getLong(albumIdCol)
                        val durationMs = cursor.getLong(durationCol).coerceAtLeast(0L)
                        val trackUri = ContentUris.withAppendedId(contentUri, mediaId).toString()
                        val artUri =
                            if (albumId > 0L) {
                                ContentUris.withAppendedId(albumArtBaseUri, albumId).toString()
                            } else {
                                null
                            }

                        results +=
                            LocalAudioTrack(
                                song =
                                    SongItem(
                                        id = "local_media_$mediaId",
                                        title = title,
                                        thumbnail = artUri,
                                        artists = listOf(ArtistTiny(id = null, name = artistName)),
                                        album = albumName?.let { AlbumTiny(id = "", name = it) },
                                        duration = durationMs,
                                        endpointParams = trackUri,
                                        isLocal = true,
                                    ),
                                volumeName = volumeName,
                                isSdCard = isSdCard,
                                folderPath = folderPath,
                            )
                    }
                }
            }
        }

        results.sortedBy { it.song.title.lowercase(Locale.getDefault()) }
    }

fun resolveFolderTracks(
    allTracks: List<LocalAudioTrack>,
    volumeName: String,
    folderPath: String,
): List<LocalAudioTrack> =
    allTracks.filter { it.volumeName == volumeName && it.folderPath == folderPath }

fun resolveTrackFolder(
    allTracks: List<LocalAudioTrack>,
    songId: String,
): LocalFolderKey? {
    val track = allTracks.firstOrNull { it.song.id == songId } ?: return null
    val folderPath = track.folderPath ?: return null
    return LocalFolderKey(volumeName = track.volumeName, folderPath = folderPath)
}

fun buildFolderQueue(
    folderTracks: List<LocalAudioTrack>,
    currentSongId: String? = null,
): Pair<List<SongItem>, Int> {
    val songs = folderTracks.map { it.song }
    if (songs.isEmpty()) return emptyList<SongItem>() to 0
    val index =
        if (currentSongId != null) {
            songs.indexOfFirst { it.id == currentSongId }.coerceAtLeast(0)
        } else {
            0
        }
    return songs to index
}

fun normalizeFolderPath(rawPath: String?): String? {
    if (rawPath.isNullOrBlank()) return null
    val normalized = rawPath.replace('\\', '/')
    val folder =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            normalized.trim('/')
        } else {
            normalized.substringBeforeLast('/', "").trim('/')
        }
    return folder.takeIf { it.isNotBlank() }
}
