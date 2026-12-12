package com.luctify.android.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.luctify.android.R
import com.luctify.shared.ui.components.images.AsyncImage

@Composable
internal fun BookIcon(resource: Int, description: String? = null, modifier: Modifier = Modifier, tint: Color = LocalContentColor.current) {
    Icon(painterResource(resource), description, modifier, tint)
}

@Composable
internal fun bookAccent(accent: CollectionAccent): Color = when (accent) {
    CollectionAccent.PRIMARY -> MaterialTheme.colorScheme.primary
    CollectionAccent.SECONDARY -> MaterialTheme.colorScheme.secondary
    CollectionAccent.TERTIARY -> MaterialTheme.colorScheme.tertiary
}

internal fun collectionPreset(collection: KaraokeCollection): Int = when (collection.cover.type) {
    CollectionCoverType.SUNSET -> R.drawable.karaoke_book_sunset
    CollectionCoverType.CASSETTE -> R.drawable.karaoke_book_cassette
    CollectionCoverType.COAST -> R.drawable.karaoke_book_coast
    CollectionCoverType.STAGE -> R.drawable.karaoke_book_stage
    else -> {
        val identifying = (collection.name + " " + collection.songs.mapNotNull { it.genre }.joinToString(" ")).lowercase()
        when {
            "bisaya" in identifying || "cebuano" in identifying || "coast" in identifying -> R.drawable.karaoke_book_coast
            "classic" in identifying || "90s" in identifying || "retro" in identifying -> R.drawable.karaoke_book_cassette
            "opm" in identifying || "sunset" in identifying -> R.drawable.karaoke_book_sunset
            else -> R.drawable.karaoke_book_stage
        }
    }
}

@Composable
internal fun CollectionCoverArtwork(
    collection: KaraokeCollection,
    modifier: Modifier = Modifier,
    hero: Boolean = false,
    photoAlignment: Alignment = Alignment.Center,
) {
    val cover = collection.cover
    val thumbnails = collection.songs.asSequence().mapNotNull { it.thumbnail?.takeIf(String::isNotBlank) }.distinct().take(4).toList()
    val preset = collectionPreset(collection)
    val fallback = painterResource(if (hero && preset == R.drawable.karaoke_book_stage) R.drawable.karaoke_book_collection_stage else preset)
    val accent = bookAccent(cover.accent)
    Box(modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh), contentAlignment = Alignment.Center) {
        when {
            cover.type == CollectionCoverType.GRADIENT || cover.type == CollectionCoverType.ICON -> {
                Box(Modifier.matchParentSize().background(
                    Brush.linearGradient(listOf(MaterialTheme.colorScheme.surfaceContainerHighest, accent)),
                ))
                if (cover.type == CollectionCoverType.ICON) BookIcon(R.drawable.karaoke_symbol_mic_external_on_filled,
                    modifier = Modifier.align(Alignment.CenterEnd).size(64.dp), tint = MaterialTheme.colorScheme.inverseOnSurface)
            }
            cover.type == CollectionCoverType.COLLAGE && thumbnails.isNotEmpty() -> {
                Column(Modifier.matchParentSize()) {
                    thumbnails.chunked(2).forEach { row ->
                        Row(Modifier.weight(1f)) {
                            row.forEach { url -> AsyncImage(url, Modifier.weight(1f).fillMaxSize(), error = fallback) }
                        }
                    }
                }
            }
            cover.type in listOf(CollectionCoverType.PHOTO, CollectionCoverType.SONG) && !cover.reference.isNullOrBlank() ->
                AsyncImage(cover.reference, Modifier.matchParentSize(), alignment = photoAlignment, error = fallback)
            cover.type == CollectionCoverType.AUTO && thumbnails.isNotEmpty() ->
                AsyncImage(thumbnails.first(), Modifier.matchParentSize(), error = fallback)
            else -> Image(fallback, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop,
                alignment = if (hero && preset == R.drawable.karaoke_book_stage) Alignment.TopCenter else Alignment.Center)
        }
    }
}
