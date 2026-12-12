package com.luctify.android.ui.screens.settings

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.luctify.android.BuildConfig
import com.luctify.android.LocalMiniPlayerBottomInset
import com.luctify.android.R
import com.luctify.android.update.ChangelogRelease
import com.luctify.android.update.loadBundledChangelog
import com.luctify.shared.generated.resources.Res
import com.luctify.shared.generated.resources.app_name
import com.luctify.shared.ui.screens.AboutScreen
import com.luctify.shared.ui.settings.LocalSettingsPageHasTopBar
import org.jetbrains.compose.resources.stringResource

@Composable
fun AndroidAboutScreen(
    onNavigateBack: () -> Unit,
    onDevtoolsUnlocked: () -> Unit = {},
) {
    val miniPlayerInset = LocalMiniPlayerBottomInset.current
    val releases = rememberBundledChangelog().orEmpty()

    AboutScreen(
        logo = painterResource(R.drawable.ic_launcher_monochrome),
        tintLogo = true,
        appName = stringResource(Res.string.app_name),
        version = BuildConfig.VERSION_NAME,
        isDebug = BuildConfig.DEBUG,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
        bottomInset = miniPlayerInset,
        onNavigateBack = onNavigateBack.takeUnless { LocalSettingsPageHasTopBar.current },
        onDevtoolsUnlocked = onDevtoolsUnlocked,
        changelog = releases.map { release ->
            "v${release.version}" to release.highlights.map { highlight ->
                highlight.replace("**", "").replace("*", "").replace("`", "")
            }
        },
    )
}

@Composable
internal fun rememberBundledChangelog(): List<ChangelogRelease>? {
    val assets = LocalContext.current.assets
    val releases by produceState<List<ChangelogRelease>?>(null, assets) {
        value = loadBundledChangelog(assets)
    }
    return releases
}
