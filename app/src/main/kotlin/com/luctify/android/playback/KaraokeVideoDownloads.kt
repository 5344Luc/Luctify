package com.luctify.android.playback

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import androidx.core.net.toUri
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultHttpDataSource
import com.luctify.shared.model.MUSIC_VIDEO_TYPE_VIDEO
import com.luctify.shared.model.SongItem
import com.luctify.shared.model.isLive
import com.luctify.shared.model.isVideoSong
import com.luctify.shared.playback.ffmpeg.HttpRangeInputStream
import com.luctify.shared.playback.ffmpeg.SabrInputStream
import com.luctify.shared.playback.findPlaybackHttpStatusCode
import com.luctify.shared.state.GlobalYouTube
import com.luctify.shared.state.GlobalYouTubeRepository
import com.luctify.shared.youtube.extraction.models.toContentHints
import com.luctify.shared.youtube.logging.LuctifyInnerTubeLogger
import com.luctify.shared.youtube.playback.PlaybackResource
import com.luctify.shared.youtube.playback.sabrAudioPlaybackChunks
import com.metrolist.innertubex.extraction.AudioQuality
import com.metrolist.innertubex.extraction.StreamResolveException
import com.metrolist.innertubex.sabr.ExperimentalSabrApi
import com.metrolist.innertubex.sabr.SabrVideoStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import timber.log.Timber
import java.io.File
import java.io.IOException

internal enum class KaraokeVideoFailure(val message: String) {
    NO_VIDEO("This version has no downloadable video stream."),
    UNKNOWN_SIZE("The server didn’t report the full video size."),
    TOO_LARGE("The video is over the 512 MB download limit."),
    NETWORK("The connection dropped during the video download."),
    SOURCE_REJECTED("The server rejected this video stream."),
    INCOMPLETE("The video transfer ended before it could be saved."),
    STORAGE("The video couldn’t be saved. Check available device storage."),
    UNPLAYABLE("The saved files didn’t contain both playable audio and video tracks."),
    RESOLVE("Couldn’t open a downloadable stream for this version."),
}

private class VideoDownloadFailure(val reason: KaraokeVideoFailure) : IOException(reason.name)

internal class KaraokeVideoDownloads(context: Context, private val scope: CoroutineScope) {
    private val root = File(context.filesDir, "karaoke-videos")
    private val cacheDir = context.cacheDir
    private val lock = Mutex()
    private val json = Json { ignoreUnknownKeys = true }
    private val catalog = MutableStateFlow<List<SongItem>>(emptyList())
    val songs = catalog.asStateFlow()
    private val pending = MutableStateFlow<Set<String>>(emptySet())
    val pendingIds = pending.asStateFlow()
    private val transfers = MutableStateFlow<Map<String, KaraokeVideoTransfer>>(emptyMap())
    val downloadTransfers = transfers.asStateFlow()
    private val storage = MutableStateFlow(0L)
    val storageBytes = storage.asStateFlow()
    private val sizes = MutableStateFlow<Map<String, Long>>(emptyMap())
    val completedSizes = sizes.asStateFlow()

    fun dismissFailures(ids: Set<String>) = synchronized(pending) {
        transfers.value = transfers.value.filterNot { (id, transfer) -> id in ids && transfer.failure != null && id !in pending.value }
    }

    suspend fun validateCatalog() = withContext(Dispatchers.IO) { lock.withLock { refreshCatalog() } }

    init {
        scope.launch(Dispatchers.IO) { lock.withLock { refreshCatalog() } }
    }

    suspend fun resource(song: SongItem, wantVideo: Boolean): PlaybackResource? = withContext(Dispatchers.IO) {
        readVersion(song.id)?.let { version ->
            val folder = File(root, song.id)
            val audio = File(folder, AUDIO).toUri().toString()
            val video = if (version.videoBytes == null) audio else File(folder, VIDEO).toUri().toString()
            PlaybackResource(
                videoId = song.id,
                url = audio,
                headers = emptyMap(),
                loudnessDb = null,
                expiresAt = null,
                mimeType = version.audioMime,
                contentLengthBytes = version.audioBytes,
                durationSeconds = song.duration ?: version.song.duration,
                clientName = "local",
                profileId = "karaoke_download",
                requireBoundedRange = false,
                videoUrl = video.takeIf { wantVideo },
                videoMimeType = (version.videoMime ?: version.audioMime).takeIf { wantVideo },
                videoContentLengthBytes = (version.videoBytes ?: version.audioBytes).takeIf { wantVideo },
            )
        }
    }

    fun download(songs: List<SongItem>, maxHeight: Int, onComplete: (saved: Int, total: Int, failure: KaraokeVideoFailure?) -> Unit) {
        val requested = songs.filter { validId.matches(it.id) && !it.isUnavailable && !it.isLive }.distinctBy(SongItem::id)
        val total = songs.distinctBy(SongItem::id).size
        if (requested.isEmpty()) return onComplete(0, total, KaraokeVideoFailure.NO_VIDEO)
        val known = catalog.value.mapTo(mutableSetOf(), SongItem::id)
        val batchIds = requested.mapTo(mutableSetOf(), SongItem::id) - known
        val accepted = synchronized(pending) {
            val newIds = batchIds - pending.value
            pending.value += newIds
            transfers.value += requested.filter { it.id in newIds }.associate { it.id to KaraokeVideoTransfer(it) }
            newIds
        }
        scope.launch(Dispatchers.IO) {
            val unfinished = accepted.toMutableSet()
            var saved = 0
            var failure = KaraokeVideoFailure.NO_VIDEO.takeIf { requested.size < total }
            try {
                for (song in requested) {
                    if (song.id !in accepted) {
                        if (song.id in known && readVersion(song.id) != null) saved++
                        continue
                    }
                    val success = try {
                        lock.withLock {
                            if (readVersion(song.id) == null) {
                                var lastTransferFailure: Exception? = null
                                downloadWithResourceRefresh(
                                    resolve = { attempt ->
                                        try {
                                            resolveVersion(song, maxHeight, attempt) to (attempt == 1)
                                        } catch (error: VideoDownloadFailure) {
                                            throw if (error.reason == KaraokeVideoFailure.NO_VIDEO) lastTransferFailure ?: error else error
                                        } catch (error: StreamResolveException) {
                                            if (error.reason == StreamResolveException.Reason.NO_PLAYABLE_STREAM) {
                                                throw lastTransferFailure ?: VideoDownloadFailure(KaraokeVideoFailure.NO_VIDEO)
                                            }
                                            throw error
                                        }
                                    },
                                    onTransferFailure = { _, error -> lastTransferFailure = error },
                                ) { (stream, useFullResponse) ->
                                    saveVersion(song, stream, useFullResponse)
                                }
                                refreshCatalog()
                            }
                            true
                        }
                    } catch (error: CancellationException) {
                        throw error
                    } catch (error: Exception) {
                        val reason = karaokeVideoFailure(error)
                        failure = failure ?: reason
                        synchronized(pending) {
                            transfers.value += song.id to KaraokeVideoTransfer(song, reason)
                            pending.value -= song.id
                            unfinished -= song.id
                        }
                        Timber.w("Karaoke video download failed, reason=%s", reason.name)
                        false
                    }
                    if (success) {
                        saved++
                        synchronized(pending) {
                            if (unfinished.remove(song.id)) {
                                transfers.value -= song.id
                                pending.value -= song.id
                            }
                        }
                    }
                }
                withContext(Dispatchers.Main) { onComplete(saved, total, failure) }
            } finally {
                synchronized(pending) {
                    // Clear only unfinished entries. A failed transfer remains available for retry.
                    pending.value -= unfinished
                    transfers.value -= unfinished.filter { transfers.value[it]?.failure == null }.toSet()
                }
            }
        }
    }

    private suspend fun resolveVersion(song: SongItem, maxHeight: Int, attempt: Int): PlaybackResource {
        val resolver = GlobalYouTubeRepository.streamResolver ?: throw VideoDownloadFailure(KaraokeVideoFailure.RESOLVE)
        val base = song.toContentHints(wantVideo = true)
        val useSabr = attempt >= 2
        val hints = base.copy(maxVideoHeight = maxHeight, sabrFirst = useSabr, playbackClientOverrideId = null)
            .withStreamCapabilities(allowHls = false, allowSabr = useSabr, allowProgressive = true, allowBoundedRange = true)
        val source = if (song.isVideoSong) song else song.copy(musicVideoType = MUSIC_VIDEO_TYPE_VIDEO)
        val resource = resolver.resolveRemote(song.id, hints, AudioQuality.AUTO, sourceSong = source, refresh = attempt > 0)
        if (resource.directKaraokeVideo(song.id) == null && !resource.hasKaraokeSabrVideo(song.id)) {
            throw VideoDownloadFailure(KaraokeVideoFailure.NO_VIDEO)
        }
        return resource
    }

    private suspend fun saveVersion(song: SongItem, resource: PlaybackResource, useFullResponse: Boolean) {
        val sabr = resource.hasKaraokeSabrVideo(song.id)
        val videoUrl = resource.directKaraokeVideo(song.id)
        val combined = !sabr && videoUrl == resource.url

        val staging = File(root, "${song.id}.partial")
        val destination = File(root, song.id)
        if (!staging.isDirectory && !staging.mkdirs()) throw VideoDownloadFailure(KaraokeVideoFailure.STORAGE)
        val audioFile = File(staging, AUDIO)
        val videoFile = File(staging, VIDEO)
        val manifest = File(staging, MANIFEST)
        var lastUpdate = 0L
        fun progress(bytes: Long, total: Long?) {
            val now = android.os.SystemClock.elapsedRealtime()
            if (bytes != 0L && bytes != total && now - lastUpdate < 200L) return
            lastUpdate = now
            synchronized(pending) {
                val transfer = transfers.value[song.id] ?: return
                transfers.value += song.id to transfer.copy(bytesWritten = bytes, totalBytes = total)
            }
        }
        try {
            val (audioBytes, videoBytes) = try {
                val expectedAudio = positiveLength(resource.sabrBootstrap?.contentLengthBytes, resource.contentLengthBytes)
                val expectedVideo = positiveLength(resource.sabrVideoBootstrap?.selectedVideoContentLengthBytes, resource.videoContentLengthBytes)
                if (!sabr && expectedAudio != null && (combined || expectedVideo != null) &&
                    resource.karaokeDownloadSizes(song.id) == null
                ) throw VideoDownloadFailure(KaraokeVideoFailure.TOO_LARGE)
                progress(0, if (combined) expectedAudio else combinedTransferSize(expectedAudio, expectedVideo))
                val reportAudio: (Long, Long?) -> Unit = { bytes, length ->
                    progress(bytes, if (combined) length else combinedTransferSize(length, expectedVideo))
                }
                val audio = if (sabr) copySabr(resource, audioFile, false, expectedAudio, KARAOKE_MAX_BYTES, reportAudio)
                    else copyDirect(resource, resource.url, audioFile, false, expectedAudio, KARAOKE_MAX_BYTES, useFullResponse, reportAudio)
                val reportVideo: (Long, Long?) -> Unit = { bytes, length ->
                    progress(audio + bytes, combinedTransferSize(audio, length))
                }
                val video = when {
                    combined -> null
                    sabr -> copySabr(resource, videoFile, true, expectedVideo, KARAOKE_MAX_BYTES - audio, reportVideo)
                    else -> copyDirect(resource, requireNotNull(videoUrl), videoFile, true, expectedVideo,
                        KARAOKE_MAX_BYTES - audio, useFullResponse, reportVideo)
                }
                audio to video
            } catch (error: VideoDownloadFailure) {
                if (error.reason == KaraokeVideoFailure.TOO_LARGE) throw error
                throw DownloadTransferException(error)
            } catch (error: IOException) {
                if (downloadFailureCode(error) == DownloadFailureCode.STORAGE_FULL || error is java.io.FileNotFoundException) {
                    throw VideoDownloadFailure(KaraokeVideoFailure.STORAGE)
                }
                throw DownloadTransferException(error)
            }
            val playable = runCatching { hasTrack(audioFile, "audio/") && hasTrack(if (combined) audioFile else videoFile, "video/") }
                .getOrDefault(false)
            if (!playable) throw DownloadTransferException(VideoDownloadFailure(KaraokeVideoFailure.UNPLAYABLE))
            val version = KaraokeVideoVersion(
                song.copy(karaokeTurn = null, queueSourceTitle = null), audioBytes, videoBytes,
                resource.mimeType ?: resource.videoMimeType.takeIf { combined }, resource.videoMimeType,
            )
            try {
                manifest.writeText(json.encodeToString(version))
            } catch (_: IOException) {
                throw VideoDownloadFailure(KaraokeVideoFailure.STORAGE)
            }
            if (destination.exists()) {
                // Only these files are owned by this store. A valid completed version is handled before downloading.
                listOf(AUDIO, VIDEO, MANIFEST).forEach { File(destination, it).delete() }
                if (!destination.delete()) throw VideoDownloadFailure(KaraokeVideoFailure.STORAGE)
            }
            if (!staging.renameTo(destination)) throw VideoDownloadFailure(KaraokeVideoFailure.STORAGE)
        } finally {
            audioFile.delete()
            videoFile.delete()
            manifest.delete()
            staging.delete()
        }
    }

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    private fun probeLength(resource: PlaybackResource, url: String): Long? {
        val media = DefaultHttpDataSource.Factory().setDefaultRequestProperties(resource.headers).createDataSource()
        try {
            media.open(DataSpec.Builder().setUri(url).setLength(1).build())
            return karaokeProbeLength(media.responseCode, media.responseHeaders)
        } finally {
            media.close()
        }
    }

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    private suspend fun copyDirect(
        resource: PlaybackResource, url: String, target: File, video: Boolean, expected: Long?, limit: Long, useFullResponse: Boolean,
        progress: (Long, Long?) -> Unit,
    ): Long {
        if (useFullResponse && !resource.requireBoundedRange) {
            val media = DefaultHttpDataSource.Factory().setDefaultRequestProperties(resource.headers).createDataSource()
            try {
                media.open(DataSpec.Builder().setUri(url).build())
                if (media.responseCode != 200) throw VideoDownloadFailure(KaraokeVideoFailure.INCOMPLETE)
                val length = expected ?: karaokeProbeLength(media.responseCode, media.responseHeaders)
                    ?: throw VideoDownloadFailure(KaraokeVideoFailure.UNKNOWN_SIZE)
                return copyTrack(target, length, limit, progress) { buffer, count -> media.read(buffer, 0, count) }
            } finally {
                media.close()
            }
        }
        val length = expected ?: probeLength(resource, url) ?: throw VideoDownloadFailure(KaraokeVideoFailure.UNKNOWN_SIZE)
        return HttpRangeInputStream(
            url = url,
            requestHeaders = resource.headers,
            mediaSize = length,
            chunkSize = directMediaChunkSize(resource, video),
        ).use { input -> copyTrack(target, length, limit, progress) { buffer, count -> input.read(buffer, 0, count) } }
    }

    @OptIn(ExperimentalSabrApi::class)
    private suspend fun copySabr(
        resource: PlaybackResource, target: File, video: Boolean, expected: Long?, limit: Long,
        progress: (Long, Long?) -> Unit,
    ): Long {
        val duration = (resource.sabrBootstrap?.durationMs ?: resource.durationSeconds?.times(1000))?.takeIf { it > 0 }
        if (expected == null && duration == null) throw VideoDownloadFailure(KaraokeVideoFailure.UNKNOWN_SIZE)
        if (limit <= 0 || (expected != null && expected > limit)) throw VideoDownloadFailure(KaraokeVideoFailure.TOO_LARGE)
        val stream = SabrInputStream(
            mediaSize = expected,
            expectedDurationMs = duration,
            tempDirectory = cacheDir,
            streamFactory = { initial, _ ->
                if (video) {
                    SabrVideoStream(
                        httpClient = GlobalYouTube.client, bootstrap = requireNotNull(resource.sabrVideoBootstrap),
                        initialPlayerTimeMs = initial, logger = LuctifyInnerTubeLogger,
                    ).chunks()
                } else {
                    sabrAudioPlaybackChunks(
                        httpClient = GlobalYouTube.client, bootstrap = requireNotNull(resource.sabrBootstrap),
                        playbackPositionMs = null, initialPlayerTimeMs = initial, logger = LuctifyInnerTubeLogger,
                        tokenSupplier = resource.sabrTokenSupplier, onAttestationPending = resource.onSabrAttestationPending,
                    )
                }
            },
        )
        return stream.use { input -> copyTrack(target, expected, limit, progress) { buffer, count -> input.read(buffer, 0, count) } }
    }

    private suspend fun copyTrack(
        target: File, expected: Long?, limit: Long, progress: (Long, Long?) -> Unit, read: (ByteArray, Int) -> Int,
    ): Long {
        if (limit <= 0 || (expected != null && expected > limit)) throw VideoDownloadFailure(KaraokeVideoFailure.TOO_LARGE)
        val buffer = ByteArray(64 * 1024)
        var bytes = 0L
        target.outputStream().buffered().use { output ->
            while (bytes != expected) {
                currentCoroutineContext().ensureActive()
                val count = read(buffer, minOf(buffer.size.toLong(), (expected ?: (limit + 1)) - bytes).toInt())
                if (count <= 0) break
                bytes += count
                if (bytes > limit) throw VideoDownloadFailure(KaraokeVideoFailure.TOO_LARGE)
                output.write(buffer, 0, count)
                progress(bytes, expected)
            }
        }
        if (bytes == 0L || (expected != null && bytes != expected)) throw VideoDownloadFailure(KaraokeVideoFailure.INCOMPLETE)
        return bytes
    }

    private fun hasTrack(file: File, mimePrefix: String): Boolean = MediaExtractor().let { extractor ->
        try {
            extractor.setDataSource(file.absolutePath)
            (0 until extractor.trackCount).any { index ->
                extractor.getTrackFormat(index).getString(MediaFormat.KEY_MIME)?.startsWith(mimePrefix) == true
            }
        } finally {
            extractor.release()
        }
    }

    private fun refreshCatalog() {
        val versions = root.listFiles().orEmpty().sortedByDescending { File(it, MANIFEST).lastModified() }
            .mapNotNull { readVersion(it.name) }
        val fileSizes = versions.associate { it.song.id to (it.audioBytes + (it.videoBytes ?: 0L)) }
        sizes.value = fileSizes
        storage.value = fileSizes.values.sum()
        catalog.value = versions.map { it.song }
    }

    suspend fun remove(ids: Set<String>, inUse: (String) -> Boolean = { false }): Set<String> = withContext(Dispatchers.IO) {
        lock.withLock {
            val removed = ids.filterTo(mutableSetOf()) { id ->
                if (!validId.matches(id) || id in pending.value || inUse(id) || readVersion(id) == null) return@filterTo false
                val folder = File(root, id)
                // Remove the manifest first so a partial filesystem failure cannot advertise offline playback.
                if (!File(folder, MANIFEST).delete()) return@filterTo false
                File(folder, AUDIO).delete()
                File(folder, VIDEO).delete()
                folder.delete()
                true
            }
            refreshCatalog()
            removed
        }
    }

    private fun readVersion(id: String): KaraokeVideoVersion? {
        if (!validId.matches(id)) return null
        val folder = File(root, id)
        return runCatching {
            val version = json.decodeFromString<KaraokeVideoVersion>(File(folder, MANIFEST).readText())
            version.takeIf {
                it.song.id == id && File(folder, AUDIO).length() == it.audioBytes && it.audioBytes > 0 &&
                    (it.videoBytes == null || (it.videoBytes > 0 && File(folder, VIDEO).length() == it.videoBytes))
            }
        }.getOrNull()
    }

    @Serializable
    private data class KaraokeVideoVersion(
        val song: SongItem,
        val audioBytes: Long,
        val videoBytes: Long?,
        val audioMime: String?,
        val videoMime: String?,
    )

    private companion object {
        val validId = Regex("[A-Za-z0-9_-]{11}")
        const val AUDIO = "audio.media"
        const val VIDEO = "video.media"
        const val MANIFEST = "version.json"
    }
}

internal data class KaraokeVideoTransfer(
    val song: SongItem,
    val failure: KaraokeVideoFailure? = null,
    val bytesWritten: Long = 0,
    val totalBytes: Long? = null,
) {
    val progress: Float? get() = totalBytes?.takeIf { it > 0 }?.let { (bytesWritten.toDouble() / it).coerceIn(0.0, 1.0).toFloat() }
}

private fun combinedTransferSize(audio: Long?, video: Long?): Long? =
    if (audio != null && video != null && audio <= Long.MAX_VALUE - video) audio + video else null

private const val KARAOKE_MAX_BYTES = 512L * 1024 * 1024

private fun positiveLength(primary: Long?, fallback: Long?): Long? =
    primary?.takeIf { it > 0 } ?: fallback?.takeIf { it > 0 }

private fun PlaybackResource.hasKaraokeSabrVideo(versionId: String): Boolean =
    videoId == versionId && musicVideoId == null && !isLive && isSabr && hasSabrVideo

internal fun karaokeVideoFailure(error: Throwable): KaraokeVideoFailure {
    generateSequence(error) { it.cause }.take(16).filterIsInstance<VideoDownloadFailure>().firstOrNull()?.let { return it.reason }
    val status = error.findPlaybackHttpStatusCode() ?: error.findMedia3HttpStatusCode()
    if (status in setOf(401, 403, 404, 410, 416)) return KaraokeVideoFailure.SOURCE_REJECTED
    return when (downloadFailureCode(error)) {
        DownloadFailureCode.STORAGE_FULL, DownloadFailureCode.STORAGE_ACCESS -> KaraokeVideoFailure.STORAGE
        DownloadFailureCode.NETWORK -> KaraokeVideoFailure.NETWORK
        DownloadFailureCode.INCOMPLETE -> KaraokeVideoFailure.INCOMPLETE
        else -> if (error is DownloadTransferException) KaraokeVideoFailure.INCOMPLETE else KaraokeVideoFailure.RESOLVE
    }
}

internal fun karaokeProbeLength(status: Int, headers: Map<String, List<String>>): Long? {
    fun header(name: String) = headers.entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value?.firstOrNull()
    return when (status) {
        206 -> header("Content-Range")?.substringAfterLast('/', missingDelimiterValue = "")
        200 -> header("Content-Length")
        else -> null
    }?.toLongOrNull()?.takeIf { it > 0 }
}

/** The second length is absent when the first file already contains both tracks. */
internal fun PlaybackResource.karaokeDownloadSizes(versionId: String): Pair<Long, Long?>? {
    val video = directKaraokeVideo(versionId) ?: return null
    val audioBytes = contentLengthBytes ?: return null
    val videoBytes = if (video == url) null else videoContentLengthBytes ?: return null
    if (audioBytes !in 1..KARAOKE_MAX_BYTES || (videoBytes != null && videoBytes !in 1..(KARAOKE_MAX_BYTES - audioBytes))) return null
    return audioBytes to videoBytes
}

private fun PlaybackResource.directKaraokeVideo(versionId: String): String? {
    if (videoId != versionId || musicVideoId != null || isLive || !isDirectFile) return null
    val video = videoUrl ?: url.takeIf { isMuxedProgressive } ?: return null
    val path = video.substringBefore('?')
    val mime = videoMimeType.orEmpty()
    if (!url.startsWith("https://") || !video.startsWith("https://") ||
        path.endsWith(".m3u8", true) || path.endsWith(".mpd", true) ||
        mime.contains("mpegurl", true) || mime.contains("dash+xml", true)
    ) return null
    return video
}
