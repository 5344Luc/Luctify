@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.metrolist.shared.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.next
import com.metrolist.shared.generated.resources.pause
import com.metrolist.shared.generated.resources.play
import com.metrolist.shared.generated.resources.previous
import com.metrolist.shared.generated.resources.repeat
import com.metrolist.shared.generated.resources.shuffle
import com.metrolist.shared.ui.icons.MetrolistIcons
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
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onToggleShuffle,
            shapes = IconButtonDefaults.shapes(),
            modifier = Modifier.size(44.dp),
        ) {
            Icon(
                imageVector = MetrolistIcons.Rounded.Shuffle,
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
                imageVector = MetrolistIcons.Rounded.SkipPrevious,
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
                    imageVector = if (isPlaying) MetrolistIcons.Rounded.Pause else MetrolistIcons.Rounded.PlayArrow,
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
                imageVector = MetrolistIcons.Rounded.SkipNext,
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
                    MetrolistIcons.Rounded.RepeatOne
                } else {
                    MetrolistIcons.Rounded.Repeat
                }
            Icon(
                imageVector = repeatIcon,
                contentDescription = stringResource(Res.string.repeat),
                tint = if (repeatMode != 0) accentColor else contentColor.copy(alpha = 0.72f),
                modifier = Modifier.size(22.dp),
            )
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
                imageVector = MetrolistIcons.Rounded.SkipPrevious,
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
                    imageVector = if (isPlaying) MetrolistIcons.Rounded.Pause else MetrolistIcons.Rounded.PlayArrow,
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
                imageVector = MetrolistIcons.Rounded.SkipNext,
                contentDescription = stringResource(Res.string.next),
                tint = contentColor,
                modifier = Modifier.size(30.dp),
            )
        }
    }
}
