package com.metrolist.shared.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import com.metrolist.shared.ui.icons.MetrolistIcons
import org.jetbrains.compose.resources.painterResource

const val AUTO_PLAYLIST_ICON_PREFIX = "auto_playlist_icon_"
const val AUTO_PLAYLIST_ICON_LIKED = "auto_playlist_icon_liked"
const val AUTO_PLAYLIST_ICON_DOWNLOADED = "auto_playlist_icon_downloaded"
const val AUTO_PLAYLIST_ICON_TOP100 = "auto_playlist_icon_top100"
const val AUTO_PLAYLIST_ICON_UPLOADED = "auto_playlist_icon_uploaded"
const val AUTO_PLAYLIST_ICON_CACHED = "auto_playlist_icon_cached"

fun String?.isAutoPlaylistIcon(): Boolean = this?.startsWith(AUTO_PLAYLIST_ICON_PREFIX) == true

@Composable
fun AutoPlaylistThumbnail(
    iconIdentifier: String?,
    modifier: Modifier = Modifier,
    shape: Shape = RectangleShape,
) {
    libraryCover(iconIdentifier)?.let { cover ->
        Image(painterResource(cover), null, modifier.clip(shape), contentScale = ContentScale.Crop)
        return
    }
    val style = autoPlaylistIconStyle(iconIdentifier)
    BoxWithConstraints(
        modifier =
            modifier
                .clip(shape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(style.gradientStart, style.gradientEnd),
                    ),
                ),
        contentAlignment = Alignment.Center,
    ) {
        val minDimension = minOf(maxWidth, maxHeight)
        val badgeSize = minDimension * 0.56f
        val iconSize = minDimension * 0.34f
        Box(
            modifier =
                Modifier
                    .size(badgeSize)
                    .clip(CircleShape)
                    .background(style.badgeBackground),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = style.icon,
                contentDescription = null,
                tint = style.iconTint,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

private data class AutoPlaylistIconStyle(
    val icon: ImageVector,
    val iconTint: Color,
    val badgeBackground: Color,
    val gradientStart: Color,
    val gradientEnd: Color,
)

@Composable
private fun autoPlaylistIconStyle(iconIdentifier: String?): AutoPlaylistIconStyle {
    val colorScheme = MaterialTheme.colorScheme
    return when (iconIdentifier) {
        AUTO_PLAYLIST_ICON_LIKED -> {
            AutoPlaylistIconStyle(
                icon = MetrolistIcons.Filled.Favorite,
                iconTint = colorScheme.onPrimaryContainer,
                badgeBackground = colorScheme.onPrimaryContainer.copy(alpha = 0.12f),
                gradientStart = colorScheme.primaryContainer,
                gradientEnd = colorScheme.tertiaryContainer,
            )
        }

        "auto_playlist_icon_history" -> {
            AutoPlaylistIconStyle(
                icon = MetrolistIcons.Outlined.History,
                iconTint = colorScheme.onSecondaryContainer,
                badgeBackground = colorScheme.onSecondaryContainer.copy(alpha = 0.12f),
                gradientStart = colorScheme.secondaryContainer,
                gradientEnd = colorScheme.surfaceContainerHigh,
            )
        }

        "auto_playlist_icon_podcasts" -> {
            AutoPlaylistIconStyle(
                icon = MetrolistIcons.Filled.Podcasts,
                iconTint = colorScheme.onTertiaryContainer,
                badgeBackground = colorScheme.onTertiaryContainer.copy(alpha = 0.12f),
                gradientStart = colorScheme.tertiaryContainer,
                gradientEnd = colorScheme.secondaryContainer,
            )
        }

        AUTO_PLAYLIST_ICON_DOWNLOADED -> {
            AutoPlaylistIconStyle(
                icon = MetrolistIcons.Outlined.Download,
                iconTint = colorScheme.onSecondaryContainer,
                badgeBackground = colorScheme.onSecondaryContainer.copy(alpha = 0.12f),
                gradientStart = colorScheme.secondaryContainer,
                gradientEnd = colorScheme.primaryContainer.copy(alpha = 0.7f),
            )
        }

        AUTO_PLAYLIST_ICON_TOP100 -> {
            AutoPlaylistIconStyle(
                icon = MetrolistIcons.AutoMirrored.Outlined.TrendingUp,
                iconTint = colorScheme.onPrimaryContainer,
                badgeBackground = colorScheme.onPrimaryContainer.copy(alpha = 0.12f),
                gradientStart = colorScheme.primaryContainer,
                gradientEnd = colorScheme.secondaryContainer,
            )
        }

        AUTO_PLAYLIST_ICON_UPLOADED -> {
            AutoPlaylistIconStyle(
                icon = MetrolistIcons.Outlined.Backup,
                iconTint = colorScheme.onTertiaryContainer,
                badgeBackground = colorScheme.onTertiaryContainer.copy(alpha = 0.12f),
                gradientStart = colorScheme.tertiaryContainer,
                gradientEnd = colorScheme.surfaceContainerHigh,
            )
        }

        AUTO_PLAYLIST_ICON_CACHED -> {
            AutoPlaylistIconStyle(
                icon = MetrolistIcons.Outlined.Storage,
                iconTint = colorScheme.onSurfaceVariant,
                badgeBackground = colorScheme.onSurface.copy(alpha = 0.08f),
                gradientStart = colorScheme.surfaceContainerHigh,
                gradientEnd = colorScheme.surfaceContainerHighest,
            )
        }

        else -> {
            AutoPlaylistIconStyle(
                icon = MetrolistIcons.AutoMirrored.Rounded.QueueMusic,
                iconTint = colorScheme.primary,
                badgeBackground = colorScheme.primaryContainer.copy(alpha = 0.55f),
                gradientStart = colorScheme.surfaceContainerHigh,
                gradientEnd = colorScheme.secondaryContainer.copy(alpha = 0.65f),
            )
        }
    }
}
