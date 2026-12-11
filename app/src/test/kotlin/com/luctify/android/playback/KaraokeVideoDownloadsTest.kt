package com.luctify.android.playback

import com.luctify.shared.playback.PlaybackHttpStatusCarrier
import com.luctify.shared.youtube.playback.PlaybackResource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.IOException
import java.net.SocketTimeoutException

class KaraokeVideoDownloadsTest {
    private val split = PlaybackResource(
        videoId = "karaoke",
        url = "https://example.test/audio",
        headers = emptyMap(),
        loudnessDb = null,
        expiresAt = null,
        contentLengthBytes = 100L,
        mimeType = "audio/mp4",
        videoUrl = "https://example.test/video",
        videoContentLengthBytes = 900L,
        videoMimeType = "video/mp4",
    )

    @Test
    fun acceptsExactSplitAndProgressiveVideo() {
        assertEquals(100L to 900L, split.karaokeDownloadSizes("karaoke"))
        val muxed = split.copy(videoUrl = null, mimeType = "video/mp4")
        assertEquals(100L to null, muxed.karaokeDownloadSizes("karaoke"))
    }

    @Test
    fun rejectsAlternateVersionsManifestsAndAudioOnly() {
        assertNull(split.copy(musicVideoId = "alternate").karaokeDownloadSizes("karaoke"))
        assertNull(split.copy(videoUrl = "https://example.test/video.m3u8").karaokeDownloadSizes("karaoke"))
        assertNull(split.copy(videoUrl = null).karaokeDownloadSizes("karaoke"))
        assertNull(split.copy(videoContentLengthBytes = null).karaokeDownloadSizes("karaoke"))
    }

    @Test
    fun rangeProbeUsesWholeFileLengthAndRejectsUnknownTotals() {
        assertEquals(5000L, karaokeProbeLength(206, mapOf("content-range" to listOf("bytes 0-0/5000"), "Content-Length" to listOf("1"))))
        assertEquals(5000L, karaokeProbeLength(200, mapOf("Content-Length" to listOf("5000"))))
        assertNull(karaokeProbeLength(206, mapOf("Content-Range" to listOf("bytes 0-0/*"), "Content-Length" to listOf("1"))))
    }

    @Test
    fun distinguishesServerRejectionFromConnectionFailureAndTruncatedVideo() {
        val rejected = object : IOException(), PlaybackHttpStatusCarrier {
            override val playbackHttpStatusCode = 403
        }
        assertEquals(KaraokeVideoFailure.SOURCE_REJECTED, karaokeVideoFailure(DownloadTransferException(rejected)))
        assertEquals(KaraokeVideoFailure.NETWORK, karaokeVideoFailure(DownloadTransferException(SocketTimeoutException())))
        assertEquals(KaraokeVideoFailure.INCOMPLETE, karaokeVideoFailure(DownloadTransferException(IOException())))
    }
}
