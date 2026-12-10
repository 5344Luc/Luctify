@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.luctify.shared.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.luctify.shared.generated.resources.Res
import com.luctify.shared.generated.resources.next
import com.luctify.shared.generated.resources.pause
import com.luctify.shared.generated.resources.play
import com.luctify.shared.generated.resources.player_play_from_folder
import com.luctify.shared.generated.resources.previous
import com.luctify.shared.generated.resources.repeat
import com.luctify.shared.generated.resources.shuffle
import com.luctify.shared.ui.icons.LuctifyIcons
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun LuctifyStudioControls(
    isPlaying: Boolean,
    isLoading: Boolean,
    shuffleEnabled: Boolean,
    repeatMode: Int,
    contentColor: Color,
    accentColor: Color,
    onAccentColor: Color,
    onToggleShuffle: () -> Unit,
    onSkipPrevious: () -> Unit,
    onTogglePlay: () -> Unit,
    onSkipNext: () -> Unit,
    onToggleRepeat: () -> Unit,
    playPauseFocusRequester: FocusRequester,
    modifier: Modifier = Modifier,
    localFolderLabel: String? = null,
    onPlayFromFolder: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onToggleShuffle,
            shapes = IconButtonDefaults.shapes(),
            modifier = Modifier.size(44.dp),
        ) {
            Icon(
                imageVector = LuctifyIcons.Rounded.Shuffle,
                contentDescription = stringResource(Res.string.shuffle),
                tint = if (shuffleEnabled) accentColor else contentColor.copy(alpha = 0.72f),
                modifier = Modifier.size(22.dp),
            )
        }

        IconButton(
            onClick = onSkipPrevious,
            shapes = IconButtonDefaults.shapes(),
            modifier = Modifier.size(48.dp),
        ) {
            Icon(
                imageVector = LuctifyIcons.Rounded.SkipPrevious,
                contentDescription = stringResource(Res.string.previous),
                tint = contentColor,
                modifier = Modifier.size(32.dp),
            )
        }

        Box(
            modifier =
                Modifier
                    .size(68.dp)
                    .focusRequester(playPauseFocusRequester)
                    .clip(RoundedCornerShape(22.dp))
                    .background(accentColor)
                    .clickable(role = Role.Button, onClick = onTogglePlay),
            contentAlignment = Alignment.Center,
        ) {
            if (isLoading) {
                LoadingIndicator(
                    color = onAccentColor,
                    modifier = Modifier.size(30.dp),
                )
            } else {
                Icon(
                    imageVector = if (isPlaying) LuctifyIcons.Rounded.Pause else LuctifyIcons.Rounded.PlayArrow,
                    contentDescription = stringResource(if (isPlaying) Res.string.pause else Res.string.play),
                    tint = onAccentColor,
                    modifier = Modifier.size(34.dp),
                )
            }
        }

        IconButton(
            onClick = onSkipNext,
            shapes = IconButtonDefaults.shapes(),
            modifier = Modifier.size(48.dp),
        ) {
            Icon(
                imageVector = LuctifyIcons.Rounded.SkipNext,
                contentDescription = stringResource(Res.string.next),
                tint = contentColor,
                modifier = Modifier.size(32.dp),
            )
        }

        IconButton(
            onClick = onToggleRepeat,
            shapes = IconButtonDefaults.shapes(),
            modifier = Modifier.size(44.dp),
        ) {
            val repeatIcon =
                if (repeatMode == 1) {
                    LuctifyIcons.Rounded.RepeatOne
                } else {
                    LuctifyIcons.Rounded.Repeat
                }
            Icon(
                imageVector = repeatIcon,
                contentDescription = stringResource(Res.string.repeat),
                tint = if (repeatMode != 0) accentColor else contentColor.copy(alpha = 0.72f),
                modifier = Modifier.size(22.dp),
            )
        }
    }

    if (!localFolderLabel.isNullOrBlank() && onPlayFromFolder != null) {
        Surface(
            shape = CircleShape,
            color = accentColor.copy(alpha = 0.16f),
            contentColor = contentColor,
            modifier =
                Modifier
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onPlayFromFolder),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = LuctifyIcons.Outlined.Storage,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "${stringResource(Res.string.player_play_from_folder)} · $localFolderLabel",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
    }
}

@Composable
internal fun MinimalPlayerControls(
    isPlaying: Boolean,
    isLoading: Boolean,
    contentColor: Color,
    onSkipPrevious: () -> Unit,
    onTogglePlay: () -> Unit,
    onSkipNext: () -> Unit,
    playPauseFocusRequester: FocusRequester,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onSkipPrevious,
            shapes = IconButtonDefaults.shapes(),
            modifier = Modifier.size(48.dp),
        ) {
            Icon(
                imageVector = LuctifyIcons.Rounded.SkipPrevious,
                contentDescription = stringResource(Res.string.previous),
                tint = contentColor,
                modifier = Modifier.size(30.dp),
            )
        }

        Box(
            modifier =
                Modifier
                    .size(62.dp)
                    .focusRequester(playPauseFocusRequester)
                    .clip(CircleShape)
                    .background(contentColor.copy(alpha = 0.16f))
                    .clickable(role = Role.Button, onClick = onTogglePlay),
            contentAlignment = Alignment.Center,
        ) {
            if (isLoading) {
                LoadingIndicator(
                    color = contentColor,
                    modifier = Modifier.size(28.dp),
                )
            } else {
                Icon(
                    imageVector = if (isPlaying) LuctifyIcons.Rounded.Pause else LuctifyIcons.Rounded.PlayArrow,
                    contentDescription = stringResource(if (isPlaying) Res.string.pause else Res.string.play),
                    tint = contentColor,
                    modifier = Modifier.size(32.dp),
                )
            }
        }

        IconButton(
            onClick = onSkipNext,
            shapes = IconButtonDefaults.shapes(),
            modifier = Modifier.size(48.dp),
        ) {
            Icon(
                imageVector = LuctifyIcons.Rounded.SkipNext,
                contentDescription = stringResource(Res.string.next),
                tint = contentColor,
                modifier = Modifier.size(30.dp),
            )
        }
    }
}
