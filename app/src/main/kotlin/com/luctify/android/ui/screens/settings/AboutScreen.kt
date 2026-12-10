package com.luctify.android.ui.screens.settings

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.luctify.android.BuildConfig
import com.luctify.android.LocalMiniPlayerBottomInset
import com.luctify.android.R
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
    )
}
