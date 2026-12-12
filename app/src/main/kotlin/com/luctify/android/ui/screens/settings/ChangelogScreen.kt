@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.luctify.android.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.luctify.android.BuildConfig
import com.luctify.android.ui.component.AdaptiveModalBottomSheet
import com.luctify.android.update.releaseNotesBody
import com.luctify.shared.generated.resources.Res
import com.luctify.shared.generated.resources.close
import com.luctify.shared.generated.resources.updates_release_notes_title
import com.luctify.shared.ui.update.GitHubMarkdown
import com.luctify.shared.ui.update.rememberReleaseNotesState
import com.mikepenz.markdown.model.State
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReleaseNotesSheet(
    version: String,
    remoteBody: String?,
    onDismiss: () -> Unit,
) {
    val bundled = rememberBundledChangelog()
    val body = if (version == BuildConfig.VERSION_NAME) {
        if (bundled == null) return
        releaseNotesBody(null, version, bundled)
            .ifBlank { releaseNotesBody(remoteBody, version, emptyList()) }
    } else {
        releaseNotesBody(remoteBody, version, bundled.orEmpty())
    }
    if (body.isBlank() && bundled == null) return
    val markdownState = rememberReleaseNotesState(body.ifBlank { "Release notes are unavailable for this version." })
    if (markdownState is State.Loading) return

    AdaptiveModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        dragHandle = { BottomSheetDefaults.DragHandle() },
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Text(
                    stringResource(Res.string.updates_release_notes_title, version),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            item { GitHubMarkdown(markdownState) }
            item {
                TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth(), shapes = ButtonDefaults.shapes()) {
                    Text(stringResource(Res.string.close))
                }
            }
        }
    }
}
