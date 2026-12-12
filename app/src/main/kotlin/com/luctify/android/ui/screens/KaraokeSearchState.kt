package com.luctify.android.ui.screens

import com.luctify.shared.model.SongItem
import java.text.Normalizer
import java.util.Locale

internal enum class KaraokeSearchFilter(val label: String) {
    ALL("All"),
    DOWNLOADED("Downloaded"),
    SONGBOOK("Songbook"),
}

private val searchPunctuation = Regex("""[^\p{L}\p{N}]+""")
private val searchMarks = Regex("""\p{M}+""")
private val karaokeWords = Regex("""\b(karaoke(?: version)?|videoke|minus[ -]+one|instrumental|with lyrics|lyrics on screen)\b""", RegexOption.IGNORE_CASE)
private val emptyBrackets = Regex("""\(\s*\)|\[\s*\]""")
private val displayWhitespace = Regex("""\s+""")
private val videoQualityLabel = Regex("""\s*[\[(](?:hd|hq|4k|1080p|720p)[\])]""", RegexOption.IGNORE_CASE)
private val providerNames = setOf("sing king", "karafun", "karaoke version", "zoom karaoke", "easy karaoke")
private val versionLabels = listOf(
    "Lower key" to """\b(?:lower|low) key\b""",
    "Higher key" to """\b(?:higher|high) key\b""",
    "Original key" to """\boriginal key\b""",
    "Male version" to """\bmale (?:key|version)\b""",
    "Female version" to """\bfemale (?:key|version)\b""",
    "Duet" to """\bduet\b""",
    "Acoustic" to """\bacoustic\b""",
    "Piano" to """\bpiano\b""",
    "Guide vocals" to """\b(?:with )?guide vocals?\b""",
).map { (label, pattern) -> label to Regex(pattern, RegexOption.IGNORE_CASE) }

internal fun karaokeSearchKey(value: String): String =
    Normalizer.normalize(value.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        .replace(searchMarks, "").replace(searchPunctuation, " ").trim()

internal fun KaraokeSinger.recordKaraokeSearch(query: String): KaraokeSinger {
    val text = query.trim().take(160)
    if (!saveSearchHistory || text.isBlank()) return this
    val key = karaokeSearchKey(text)
    return copy(recentSearches = (listOf(text) + recentSearches.filterNot { karaokeSearchKey(it) == key }).take(30))
}

internal data class KaraokeSearchCredit(
    val title: String,
    val artist: String,
    val version: String?,
    val provider: String?,
)

internal fun karaokeSearchCredit(song: SongItem): KaraokeSearchCredit {
    val display = karaokeDisplay(song)
    val version = versionLabels.firstOrNull { (_, match) -> match.containsMatchIn(song.title) }
    val title = display.title.substringBefore(" | ").replace(karaokeWords, " ")
        .let { if (version != null) it.replace(version.second, " ") else it }
        .replace(videoQualityLabel, "")
        .replace(emptyBrackets, "")
        .replace(displayWhitespace, " ")
        .trim(' ', '-', '–', '—', ':', '|', '(', ')', '[', ']').ifBlank { display.title }
    val explicitProvider = song.title.substringAfterLast(" | ", "").trim().takeIf {
        it.isNotBlank() && !karaokeWords.matches(it)
    }
    val channel = display.artist.takeIf { karaokeSearchKey(it) in providerNames || karaokeTitle.containsMatchIn(it) }
    val provider = explicitProvider ?: channel
    val artist = display.artist.takeUnless { it.equals(provider, true) || karaokeWords.containsMatchIn(it) }.orEmpty()
    if (artist.isBlank() && channel != null) {
        val separator = Regex("""\s+[-–—]\s+""")
        val split = title.split(separator, limit = 2)
        if (split.size == 2 && split.all { it.isNotBlank() }) return KaraokeSearchCredit(split[1], split[0], version?.first, provider)
    }
    return KaraokeSearchCredit(title, artist, version?.first, provider)
}

internal fun SongItem.matchesKaraokeSearch(query: String): Boolean {
    val search = karaokeSearchKey(query)
    if (search.isBlank()) return true
    val metadata = karaokeSearchKey(listOf(title, karaokeDisplay(this).artist, genre.orEmpty()).joinToString(" "))
    return search.split(' ').all { it in metadata }
}

internal fun SongItem.isKaraokeSearchVersion(): Boolean =
    karaokeTitle.containsMatchIn(title) || title.contains("instrumental", true) ||
        artists.any { karaokeSearchKey(it.name) in providerNames || karaokeTitle.containsMatchIn(it.name) }

internal fun karaokeSearchBaseQuery(query: String): String =
    karaokeSearchKey(karaokeWords.replace(
        versionLabels.fold(karaokeSearchKey(query)) { text, (_, match) -> match.replace(text, "") }, "",
    ))

internal data class KaraokeSearchResults(val top: SongItem?, val versions: List<SongItem>, val other: List<SongItem>)

internal fun karaokeSearchResults(
    query: String,
    candidates: List<SongItem>,
    downloaded: Set<String>,
    saved: Set<String>,
    performed: Set<String>,
    genreSearch: Boolean,
): KaraokeSearchResults {
    val terms = karaokeSearchKey(query)
    val requestedVersion = versionLabels.firstOrNull { (_, match) -> match.containsMatchIn(terms) }?.first
    val baseQuery = karaokeSearchBaseQuery(query)
    val unique = candidates.distinctBy(SongItem::id)
    if (genreSearch || baseQuery.isBlank()) return KaraokeSearchResults(null, emptyList(), unique)
    val credits = unique.associate { it.id to karaokeSearchCredit(it) }
    fun relevance(credit: KaraokeSearchCredit): Int {
        val title = karaokeSearchKey(credit.title)
        val artist = karaokeSearchKey(credit.artist)
        return when {
            baseQuery == title -> 100
            artist.isNotBlank() && (baseQuery == "$title $artist" || baseQuery == "$artist $title") -> 120
            title.startsWith("$baseQuery ") -> 75
            artist == baseQuery -> 65
            baseQuery.length >= 3 && title.startsWith(baseQuery) -> 55
            else -> 0
        }
    }
    val ranked = unique.sortedByDescending { song ->
        val credit = credits.getValue(song.id)
        val relevant = relevance(credit)
        if (relevant == 0) 0 else relevant * 100 +
            (if (requestedVersion != null && requestedVersion == credit.version) 60 else 0) +
            (if (song.id in performed) 8 else 0) +
            (if (song.id in downloaded) 4 else 0) +
            (if (song.id in saved) 2 else 0)
    }
    val top = ranked.firstOrNull { !it.isUnavailable && relevance(credits.getValue(it.id)) > 0 }
        ?: return KaraokeSearchResults(null, emptyList(), ranked)
    val match = credits.getValue(top.id)
    val versions = ranked.filter { song ->
        val candidate = credits.getValue(song.id)
        if (song.id == top.id) return@filter false
        val candidateTitle = karaokeSearchKey(candidate.title)
        val title = karaokeSearchKey(match.title)
        val artist = karaokeSearchKey(match.artist)
        candidateTitle == title && (candidate.artist.isBlank() || match.artist.isBlank() || candidate.artist.equals(match.artist, true)) ||
            artist.isNotBlank() && (candidateTitle == "$artist $title" || candidateTitle == "$title $artist")
    }
    val versionIds = versions.mapTo(mutableSetOf(), SongItem::id)
    return KaraokeSearchResults(top, versions, ranked.filter { it.id != top.id && it.id !in versionIds })
}
