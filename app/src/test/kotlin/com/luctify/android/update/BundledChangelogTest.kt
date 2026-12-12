package com.luctify.android.update

import org.junit.Assert.assertEquals
import org.junit.Test

class BundledChangelogTest {
    private val bundled = parseBundledChangelog(
        """
        # Changelog

        ## [4.2.0] - 2026-12-11
        - **Version Code** `4020000`
        - **Upstream Baseline** InnerTubeX `v0.14.0`
        ### Karaoke
        - **Host a room.**
        ---
        ## [3.0.0] - 2026-12-04
        - **Version Code:** `3000000`
        - **Upstream Baseline:** InnerTubeX `v0.13.2`
        - Fixed the top bar.
        """.trimIndent().replace("\n", "\r\n"),
    )

    @Test
    fun preservesReleaseVersionsAndSkipsBuildMetadata() {
        assertEquals(
            listOf(
                ChangelogRelease("4.2.0", listOf("**Host a room.**")),
                ChangelogRelease("3.0.0", listOf("Fixed the top bar.")),
            ),
            bundled,
        )
    }

    @Test
    fun usesOnlyMatchingBundledNotesWhenRemoteNotesAreEmpty() {
        assertEquals("- **Host a room.**", releaseNotesBody("Full Changelog: link", "v4.2.0+debug", bundled))
        assertEquals("- Fixed the top bar.", releaseNotesBody(null, "3.0.0", bundled))
        assertEquals("", releaseNotesBody(null, "5.0.0", bundled))
    }

    @Test
    fun keepsPublishedNotesWhenAvailable() {
        assertEquals("- Published details", releaseNotesBody("- Published details\n**Full Changelog**: link", "4.2.0", bundled))
    }
}
