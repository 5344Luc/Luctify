package com.luctify.android.update

import android.content.res.AssetManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

internal data class ChangelogRelease(val version: String, val highlights: List<String>)

private val releaseHeading = Regex("""(?m)^## \[(v?\d+\.\d+\.\d+(?:[-+][\w.+-]+)?)\][^\r\n]*$""")

internal suspend fun loadBundledChangelog(assets: AssetManager): List<ChangelogRelease> =
    withContext(Dispatchers.IO) {
        try {
            assets.open("luctify-changelog.md").bufferedReader().use { reader ->
                parseBundledChangelog(reader.readText())
            }
        } catch (_: IOException) {
            emptyList()
        }
    }

internal fun parseBundledChangelog(markdown: String): List<ChangelogRelease> {
    val headings = releaseHeading.findAll(markdown).toList()
    return headings.mapIndexedNotNull { index, heading ->
        val end = headings.getOrNull(index + 1)?.range?.first ?: markdown.length
        val highlights = markdown.substring(heading.range.last + 1, end).lineSequence()
            .filter { it.startsWith("- ") }
            .map { it.removePrefix("- ").trim() }
            .filterNot { it.startsWith("**Version Code**") || it.startsWith("**Version Code:**") ||
                it.startsWith("**Upstream Baseline**") || it.startsWith("**Upstream Baseline:**") }
            .filter(String::isNotEmpty)
            .toList()
        if (highlights.isEmpty()) null else ChangelogRelease(heading.groupValues[1].removePrefix("v"), highlights)
    }
}

internal fun releaseNotesBody(remoteBody: String?, version: String, bundled: List<ChangelogRelease>): String {
    val cleanedBody = remoteBody.orEmpty().lineSequence()
        .filterNot { line ->
            val trimmed = line.trim()
            trimmed.startsWith("**Full Changelog**:", ignoreCase = true) ||
                trimmed.startsWith("Full Changelog:", ignoreCase = true)
        }.joinToString("\n").trim()
    if (cleanedBody.isNotBlank()) return cleanedBody

    val releaseVersion = version.removePrefix("v").substringBefore('+')
    return bundled.firstOrNull { it.version == releaseVersion }
        ?.highlights?.joinToString("\n") { "- $it" }.orEmpty()
}
