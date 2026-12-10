@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.luctify.android.ui.components

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.maxLengthReject
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luctify.android.BuildConfig
import com.luctify.android.cloud.CloudSyncProvider
import com.luctify.android.cloud.CloudSyncState
import com.luctify.android.cloud.LuctifyCloudSyncManager
import com.luctify.shared.auth.AuthManager
import com.luctify.shared.db.MusicDatabase
import org.koin.compose.koinInject
import com.luctify.shared.generated.resources.Res
import com.luctify.shared.generated.resources.about_support_description
import com.luctify.shared.generated.resources.about_support_open
import com.luctify.shared.generated.resources.about_support_title
import com.luctify.shared.generated.resources.account_login_with_token
import com.luctify.shared.generated.resources.account_login_with_token_hint
import com.luctify.shared.generated.resources.account_logout_confirm
import com.luctify.shared.generated.resources.account_user_icon
import com.luctify.shared.generated.resources.action_logout
import com.luctify.shared.generated.resources.cancel
import com.luctify.shared.generated.resources.integrations
import com.luctify.shared.generated.resources.karaoke_beta_badge
import com.luctify.shared.generated.resources.karaoke_mode_drawer_desc_off
import com.luctify.shared.generated.resources.karaoke_mode_drawer_desc_on
import com.luctify.shared.generated.resources.karaoke_mode_title
import com.luctify.shared.generated.resources.listen_together
import com.luctify.shared.generated.resources.profile_backup_sync
import com.luctify.shared.generated.resources.profile_change_photo
import com.luctify.shared.generated.resources.profile_connect_account
import com.luctify.shared.generated.resources.profile_drawer_footer
import com.luctify.shared.generated.resources.profile_edit_local_name
import com.luctify.shared.generated.resources.profile_google_warning_continue
import com.luctify.shared.generated.resources.profile_google_warning_message
import com.luctify.shared.generated.resources.profile_google_warning_stay_local
import com.luctify.shared.generated.resources.profile_google_warning_title
import com.luctify.shared.generated.resources.profile_local_badge
import com.luctify.shared.generated.resources.profile_local_default_name
import com.luctify.shared.generated.resources.profile_local_name_label
import com.luctify.shared.generated.resources.profile_remove_photo
import com.luctify.shared.generated.resources.save
import com.luctify.shared.generated.resources.statistics
import com.luctify.shared.generated.resources.youtube_music
import com.luctify.shared.settings.Settings
import com.luctify.shared.ui.components.AlertDialog
import com.luctify.shared.ui.components.CartoonAvatar
import com.luctify.shared.ui.components.CartoonAvatarPreset
import com.luctify.shared.ui.components.LocalProfileAvatar
import com.luctify.shared.ui.components.PopupVisibility
import com.luctify.shared.ui.components.images.AsyncImage
import com.luctify.shared.ui.icons.LuctifyIcons
import com.luctify.shared.ui.icons.LuctifyIconsBrand
import com.luctify.shared.ui.utils.rememberCopyAppDiagnostics
import org.jetbrains.compose.resources.stringResource
import java.io.File

private const val LUCTIFY_KOFI_URL = "https://ko-fi.com/5344louie"
private val DrawerMaxWidth = 320.dp
private val DrawerCornerRadius = 24.dp

@Composable
fun ProfileDrawerSheet(
    onClose: () -> Unit,
    onNavigateToLogin: () -> Unit,
    onNavigateToTokenLogin: () -> Unit,
    onNavigateToSwitchChannel: () -> Unit,
    onNavigateToBackupRestore: () -> Unit,
    onNavigateToStatistics: () -> Unit,
    onNavigateToIntegrations: () -> Unit,
    onNavigateToListenTogether: () -> Unit = {},
    onLogout: () -> Unit,
    isKaraokeMode: Boolean = false,
    onToggleKaraokeMode: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val authManager = remember(context) { AuthManager() }
    val uriHandler = LocalUriHandler.current
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    val drawerWidth = (screenWidth * 0.8f).coerceAtMost(DrawerMaxWidth)
    val isSignedIn = authManager.isLoggedIn
    val cloudState by LuctifyCloudSyncManager.state.collectAsState()
    val database: MusicDatabase = koinInject()
    var localProfileName by remember { mutableStateOf(Settings.shared.localProfileName) }
    var localProfileAvatarUri by remember { mutableStateOf(Settings.shared.localProfileAvatarUri) }
    var showEditLocalNameDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var pendingGoogleAuthAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val copyDiagnostics = rememberCopyAppDiagnostics(isSignedIn = isSignedIn)

    val effectiveAvatarUrl =
        if (isSignedIn) {
            authManager.accountThumbnail.takeIf { it.isNotBlank() }
        } else {
            localProfileAvatarUri
                .takeIf { uri ->
                    uri.isNotBlank() &&
                        (!uri.startsWith("file://") || runCatching { File(Uri.parse(uri).path.orEmpty()).exists() }.getOrDefault(false))
                }
        }

    val displayName =
        if (isSignedIn) {
            authManager.accountName.takeIf { it.isNotBlank() } ?: stringResource(Res.string.account_user_icon)
        } else {
            localProfileName.takeIf { it.isNotBlank() } ?: stringResource(Res.string.profile_local_default_name)
        }
    val displaySubtitle =
        if (isSignedIn) {
            authManager.accountChannelHandle
                .ifBlank { authManager.accountEmail }
                .takeIf { it.isNotBlank() }
                ?: stringResource(Res.string.youtube_music)
        } else {
            stringResource(Res.string.profile_local_badge)
        }

    ModalDrawerSheet(
        modifier = modifier.width(drawerWidth).fillMaxHeight(),
        drawerShape = RoundedCornerShape(topEnd = DrawerCornerRadius, bottomEnd = DrawerCornerRadius),
        drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        drawerContentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        ProfileDrawerContent(
            isSignedIn = isSignedIn,
            displayName = displayName,
            displaySubtitle = displaySubtitle,
            accountImageUrl = effectiveAvatarUrl,
            versionName = BuildConfig.VERSION_NAME,
            onHeaderClick = {
                if (isSignedIn) {
                    onClose()
                    onNavigateToSwitchChannel()
                } else {
                    showEditLocalNameDialog = true
                }
            },
            onSupportClick = {
                runCatching { uriHandler.openUri(LUCTIFY_KOFI_URL) }
            },
            onBackupSyncClick = {
                onClose()
                onNavigateToBackupRestore()
            },
            onStatisticsClick = {
                onClose()
                onNavigateToStatistics()
            },
            onIntegrationsClick = {
                onClose()
                onNavigateToIntegrations()
            },
            onListenTogetherClick =
                if (Settings.shared.listenTogetherEnabled) {
                    {
                        onClose()
                        onNavigateToListenTogether()
                    }
                } else {
                    null
                },
            onConnectAccountClick = {
                pendingGoogleAuthAction = onNavigateToLogin
            },
            onTokenLoginClick = {
                if (isSignedIn) {
                    onClose()
                    onNavigateToTokenLogin()
                } else {
                    pendingGoogleAuthAction = onNavigateToTokenLogin
                }
            },
            onLogoutClick = {
                showLogoutDialog = true
            },
            onFooterClick = copyDiagnostics,
            cloudSyncState = cloudState,
            onCloudSignInDiscord = {
                LuctifyCloudSyncManager.startOAuthSignIn(context, CloudSyncProvider.DISCORD)
            },
            onCloudSignInFacebook = {
                LuctifyCloudSyncManager.startOAuthSignIn(context, CloudSyncProvider.FACEBOOK)
            },
            onCloudSyncNow = {
                LuctifyCloudSyncManager.syncNow(context, database)
            },
            onCloudSignOut = {
                LuctifyCloudSyncManager.signOut(context)
            },
            isKaraokeMode = isKaraokeMode,
            onToggleKaraokeMode = {
                onClose()
                onToggleKaraokeMode()
            },
        )
    }

    PopupVisibility(visible = showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text(stringResource(Res.string.action_logout)) },
            text = { Text(stringResource(Res.string.account_logout_confirm)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutDialog = false
                        onClose()
                        onLogout()
                    },
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(stringResource(Res.string.action_logout), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }, shapes = ButtonDefaults.shapes()) {
                    Text(stringResource(Res.string.cancel))
                }
            },
        )
    }

    PopupVisibility(visible = pendingGoogleAuthAction != null) {
        AlertDialog(
            onDismissRequest = { pendingGoogleAuthAction = null },
            title = { Text(stringResource(Res.string.profile_google_warning_title)) },
            text = { Text(stringResource(Res.string.profile_google_warning_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val action = pendingGoogleAuthAction
                        pendingGoogleAuthAction = null
                        onClose()
                        action?.invoke()
                    },
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(stringResource(Res.string.profile_google_warning_continue), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingGoogleAuthAction = null }, shapes = ButtonDefaults.shapes()) {
                    Text(stringResource(Res.string.profile_google_warning_stay_local), fontWeight = FontWeight.SemiBold)
                }
            },
        )
    }

    PopupVisibility(visible = showEditLocalNameDialog) {
        val draftNameState = rememberTextFieldState(initialText = localProfileName)
        var draftAvatarUri by remember(showEditLocalNameDialog, localProfileAvatarUri) {
            mutableStateOf(localProfileAvatarUri)
        }
        val photoPickerLauncher =
            rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { pickedUri ->
                if (pickedUri != null) {
                    val savedUri = copyLocalProfileAvatar(context, pickedUri)
                    if (savedUri != null) {
                        draftAvatarUri = savedUri
                    }
                }
            }
        AlertDialog(
            onDismissRequest = { showEditLocalNameDialog = false },
            title = { Text(stringResource(Res.string.profile_edit_local_name)) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    LocalProfileAvatar(
                        avatarUri = draftAvatarUri.takeIf { it.isNotBlank() },
                        contentDescription = stringResource(Res.string.account_user_icon),
                        fallbackIconSize = 36.dp,
                        modifier =
                            Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.Button) {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    )
                                },
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        items(CartoonAvatarPreset.entries, key = { it.id }) { preset ->
                            val selected = draftAvatarUri == preset.uri
                            Box(
                                modifier =
                                    Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .then(
                                            if (selected) {
                                                Modifier.border(2.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                            } else {
                                                Modifier
                                            },
                                        ).padding(2.dp)
                                        .clickable(role = Role.Button) { draftAvatarUri = preset.uri },
                            ) {
                                CartoonAvatar(preset = preset, modifier = Modifier.fillMaxSize())
                            }
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilledTonalButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                            shape = CircleShape,
                        ) {
                            Text(stringResource(Res.string.profile_change_photo))
                        }
                        if (draftAvatarUri.isNotBlank()) {
                            TextButton(
                                onClick = { draftAvatarUri = "" },
                                shapes = ButtonDefaults.shapes(),
                            ) {
                                Text(stringResource(Res.string.profile_remove_photo))
                            }
                        }
                    }
                    OutlinedTextField(
                        state = draftNameState,
                        label = { Text(stringResource(Res.string.profile_local_name_label)) },
                        inputTransformation = InputTransformation.maxLengthReject(32),
                        lineLimits = TextFieldLineLimits.SingleLine,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val cleaned = draftNameState.text.toString().trim()
                        Settings.shared.localProfileName = cleaned
                        localProfileName = cleaned
                        Settings.shared.localProfileAvatarUri = draftAvatarUri
                        localProfileAvatarUri = draftAvatarUri
                        showEditLocalNameDialog = false
                    },
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(stringResource(Res.string.save), fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditLocalNameDialog = false }, shapes = ButtonDefaults.shapes()) {
                    Text(stringResource(Res.string.cancel))
                }
            },
        )
    }
}

@Composable
internal fun ProfileDrawerContent(
    isSignedIn: Boolean,
    displayName: String,
    displaySubtitle: String,
    accountImageUrl: String?,
    versionName: String,
    onHeaderClick: () -> Unit,
    onSupportClick: () -> Unit,
    onBackupSyncClick: () -> Unit,
    onStatisticsClick: () -> Unit,
    onIntegrationsClick: () -> Unit,
    onListenTogetherClick: (() -> Unit)? = null,
    onConnectAccountClick: () -> Unit,
    onTokenLoginClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onFooterClick: () -> Unit,
    modifier: Modifier = Modifier,
    cloudSyncState: CloudSyncState = CloudSyncState(),
    onCloudSignInDiscord: () -> Unit = {},
    onCloudSignInFacebook: () -> Unit = {},
    onCloudSyncNow: () -> Unit = {},
    onCloudSignOut: () -> Unit = {},
    isKaraokeMode: Boolean = false,
    onToggleKaraokeMode: () -> Unit = {},
) {
    val colorScheme = MaterialTheme.colorScheme

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
        ) {
            // a. Header
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(role = Role.Button, onClick = onHeaderClick)
                    .padding(vertical = 8.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LocalProfileAvatar(
                avatarUri = accountImageUrl,
                contentDescription = stringResource(Res.string.account_user_icon),
                fallbackIconSize = 26.dp,
                modifier = Modifier.size(52.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = displayName,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = displaySubtitle,
                    fontSize = 13.sp,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (isSignedIn) {
                IconButton(
                    onClick = onLogoutClick,
                    colors = IconButtonDefaults.iconButtonColors(contentColor = colorScheme.error),
                    shapes = IconButtonDefaults.shapes(),
                ) {
                    Icon(
                        imageVector = LuctifyIcons.AutoMirrored.Outlined.Logout,
                        contentDescription = stringResource(Res.string.action_logout),
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // b. Divider
        HorizontalDivider(
            thickness = 0.5.dp,
            color = colorScheme.onSurface.copy(alpha = 0.12f),
        )

        Spacer(Modifier.height(14.dp))

        // b2. Karaoke Mode (BETA) toggle card
        Surface(
            onClick = onToggleKaraokeMode,
            shape = RoundedCornerShape(16.dp),
            color = if (isKaraokeMode) colorScheme.primaryContainer else colorScheme.secondaryContainer.copy(alpha = 0.7f),
            contentColor = if (isKaraokeMode) colorScheme.onPrimaryContainer else colorScheme.onSecondaryContainer,
            border = BorderStroke(0.5.dp, colorScheme.primary.copy(alpha = if (isKaraokeMode) 0.45f else 0.2f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colorScheme.primary.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = LuctifyIcons.Rounded.Mic,
                        contentDescription = null,
                        tint = if (isKaraokeMode) colorScheme.onPrimaryContainer else colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = stringResource(Res.string.karaoke_mode_title),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = colorScheme.tertiaryContainer,
                            contentColor = colorScheme.onTertiaryContainer,
                        ) {
                            Text(
                                text = stringResource(Res.string.karaoke_beta_badge),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                    }
                    Text(
                        text =
                            stringResource(
                                if (isKaraokeMode) {
                                    Res.string.karaoke_mode_drawer_desc_on
                                } else {
                                    Res.string.karaoke_mode_drawer_desc_off
                                },
                            ),
                        fontSize = 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Switch(
                    checked = isKaraokeMode,
                    onCheckedChange = { onToggleKaraokeMode() },
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // c. Support card
        Surface(
            onClick = onSupportClick,
            shape = RoundedCornerShape(16.dp),
            color = colorScheme.tertiaryContainer,
            contentColor = colorScheme.onTertiaryContainer,
            border = BorderStroke(0.5.dp, colorScheme.onSurface.copy(alpha = 0.12f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colorScheme.onTertiaryContainer.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = LuctifyIconsBrand.BuyMeACoffee,
                        contentDescription = stringResource(Res.string.about_support_open),
                        tint = colorScheme.onTertiaryContainer,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.about_support_title),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = colorScheme.onTertiaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(Res.string.about_support_description),
                        fontSize = 13.sp,
                        color = colorScheme.onTertiaryContainer.copy(alpha = 0.85f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // d. Menu items
        ProfileDrawerMenuItem(
            label = stringResource(Res.string.profile_backup_sync),
            icon = LuctifyIcons.Outlined.SettingsBackupRestore,
            onClick = onBackupSyncClick,
        )
        ProfileDrawerMenuItem(
            label = stringResource(Res.string.statistics),
            icon = LuctifyIcons.Outlined.SsidChart,
            onClick = onStatisticsClick,
        )
        ProfileDrawerMenuItem(
            label = stringResource(Res.string.integrations),
            icon = LuctifyIcons.Outlined.Api,
            onClick = onIntegrationsClick,
        )
        if (onListenTogetherClick != null) {
            ProfileDrawerMenuItem(
                label = stringResource(Res.string.listen_together),
                icon = LuctifyIcons.Outlined.Group,
                onClick = onListenTogetherClick,
            )
        }
        }

        Spacer(Modifier.height(12.dp))

        // e. Luctify Cloud Sync (Discord + Facebook via Supabase)
        Text(
            text = "CLOUD SYNC",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.8.sp,
            color = colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
        )

        if (cloudSyncState.isSignedIn) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = cloudSyncState.displayName.ifBlank { "Connected" },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text =
                            cloudSyncState.statusMessage
                                ?: "Synced via ${cloudSyncState.provider.replaceFirstChar { it.uppercase() }}",
                        fontSize = 12.sp,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = onCloudSyncNow,
                            enabled = !cloudSyncState.isSyncing,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f).height(38.dp),
                        ) {
                            Text(
                                text = if (cloudSyncState.isSyncing) "Syncing…" else "Sync Now",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                        OutlinedButton(
                            onClick = onCloudSignOut,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.height(38.dp),
                        ) {
                            Text("Sign out", fontSize = 13.sp)
                        }
                    }
                }
            }
        } else {
            Button(
                onClick = onCloudSignInDiscord,
                modifier = Modifier.fillMaxWidth().height(42.dp),
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 16.dp),
            ) {
                Icon(
                    imageVector = LuctifyIconsBrand.Discord,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Continue with Discord",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onCloudSignInFacebook,
                modifier = Modifier.fillMaxWidth().height(42.dp),
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 16.dp),
            ) {
                Icon(
                    imageVector = LuctifyIcons.Outlined.Group,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Continue with Facebook",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // f. Centered footer
        Text(
            text = stringResource(Res.string.profile_drawer_footer, versionName),
            fontSize = 13.sp,
            color = colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onFooterClick)
                    .padding(vertical = 8.dp),
        )
    }
}

@Composable
private fun ProfileDrawerMenuItem(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    NavigationDrawerItem(
        label = {
            Text(
                text = label,
                fontSize = 15.sp,
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        selected = false,
        onClick = onClick,
        icon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
        },
        shape = CircleShape,
        colors =
            NavigationDrawerItemDefaults.colors(
                unselectedContainerColor = Color.Transparent,
                unselectedIconColor = colorScheme.primary,
                unselectedTextColor = colorScheme.onSurface,
            ),
        modifier = Modifier.fillMaxWidth().height(48.dp),
    )
}

private fun copyLocalProfileAvatar(
    context: Context,
    sourceUri: Uri,
): String? =
    runCatching {
        context.filesDir
            .listFiles { file -> file.name.startsWith("local_profile_avatar_") }
            ?.forEach { it.delete() }
        val destination = File(context.filesDir, "local_profile_avatar_${System.currentTimeMillis()}.jpg")
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            destination.outputStream().use { output ->
                input.copyTo(output)
            }
        } ?: return null
        Uri.fromFile(destination).toString()
    }.getOrNull()

@Preview(name = "ProfileDrawer Light", showBackground = true, widthDp = 320, heightDp = 720)
@Composable
private fun ProfileDrawerLightPreview() {
    MaterialTheme(colorScheme = lightColorScheme()) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
            ProfileDrawerContent(
                isSignedIn = false,
                displayName = "Local Listener",
                displaySubtitle = "Local profile · On-device",
                accountImageUrl = null,
                versionName = BuildConfig.VERSION_NAME,
                onHeaderClick = {},
                onSupportClick = {},
                onBackupSyncClick = {},
                onStatisticsClick = {},
                onIntegrationsClick = {},
                onConnectAccountClick = {},
                onTokenLoginClick = {},
                onLogoutClick = {},
                onFooterClick = {},
            )
        }
    }
}

@Preview(name = "ProfileDrawer Dark", showBackground = true, widthDp = 320, heightDp = 720)
@Composable
private fun ProfileDrawerDarkPreview() {
    MaterialTheme(colorScheme = darkColorScheme()) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
            ProfileDrawerContent(
                isSignedIn = false,
                displayName = "Local Listener",
                displaySubtitle = "Local profile · On-device",
                accountImageUrl = null,
                versionName = BuildConfig.VERSION_NAME,
                onHeaderClick = {},
                onSupportClick = {},
                onBackupSyncClick = {},
                onStatisticsClick = {},
                onIntegrationsClick = {},
                onConnectAccountClick = {},
                onTokenLoginClick = {},
                onLogoutClick = {},
                onFooterClick = {},
            )
        }
    }
}
