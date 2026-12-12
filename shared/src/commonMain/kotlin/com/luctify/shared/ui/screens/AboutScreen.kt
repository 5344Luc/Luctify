@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.luctify.shared.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luctify.shared.BuildConfig
import com.luctify.shared.generated.resources.Res
import com.luctify.shared.generated.resources.about
import com.luctify.shared.generated.resources.about_changelog_item_brand
import com.luctify.shared.generated.resources.about_changelog_item_eq
import com.luctify.shared.generated.resources.about_changelog_item_onboarding
import com.luctify.shared.generated.resources.about_changelog_item_player
import com.luctify.shared.generated.resources.about_changelog_item_privacy
import com.luctify.shared.generated.resources.about_changelog_section
import com.luctify.shared.generated.resources.about_changelog_v21011_brand
import com.luctify.shared.generated.resources.about_changelog_v21011_home
import com.luctify.shared.generated.resources.about_changelog_v21011_profile
import com.luctify.shared.generated.resources.about_changelog_v21011_theme
import com.luctify.shared.generated.resources.about_changelog_v300_local
import com.luctify.shared.generated.resources.about_changelog_v300_player
import com.luctify.shared.generated.resources.about_changelog_v300_profile
import com.luctify.shared.generated.resources.about_changelog_v300_ui
import com.luctify.shared.generated.resources.about_credits_innertubex_description
import com.luctify.shared.generated.resources.about_credits_innertubex_title
import com.luctify.shared.generated.resources.about_credits_metrolist_description
import com.luctify.shared.generated.resources.about_credits_metrolist_open
import com.luctify.shared.generated.resources.about_credits_metrolist_title
import com.luctify.shared.generated.resources.about_credits_section
import com.luctify.shared.generated.resources.about_developer_name
import com.luctify.shared.generated.resources.about_developer_role
import com.luctify.shared.generated.resources.about_developer_section
import com.luctify.shared.generated.resources.about_diagnostics_copied
import com.luctify.shared.generated.resources.about_footer
import com.luctify.shared.generated.resources.about_report_issue_description
import com.luctify.shared.generated.resources.about_report_issue_title
import com.luctify.shared.generated.resources.about_support_description
import com.luctify.shared.generated.resources.about_support_open
import com.luctify.shared.generated.resources.about_support_section
import com.luctify.shared.generated.resources.about_support_title
import com.luctify.shared.generated.resources.app_name
import com.luctify.shared.generated.resources.app_tagline
import com.luctify.shared.generated.resources.back
import com.luctify.shared.generated.resources.build_type_debug
import com.luctify.shared.generated.resources.build_type_release
import com.luctify.shared.generated.resources.devmode_already_active
import com.luctify.shared.generated.resources.devtools_enabled
import com.luctify.shared.generated.resources.open_github_profile
import com.luctify.shared.settings.Settings
import com.luctify.shared.ui.components.images.AsyncImage
import com.luctify.shared.ui.icons.LuctifyIcons
import com.luctify.shared.ui.icons.LuctifyIconsBrand
import com.luctify.shared.ui.theme.luctifyAccent
import com.luctify.shared.ui.utils.rememberCopyAppDiagnostics
import com.luctify.shared.ui.utils.verticalScrollWithDrag
import com.luctify.shared.utils.getAppArchitecture
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

private const val DEVELOPER_GITHUB_URL = "https://github.com/5344Luc"
private const val DEVELOPER_AVATAR_URL = "https://github.com/5344Luc.png"
private const val SUPPORT_KOFI_URL = "https://ko-fi.com/5344louie"
private const val LUCTIFY_ISSUES_URL = "https://github.com/5344Luc/Luctify/issues"
private const val UPSTREAM_METROLIST_URL = "https://github.com/MetrolistGroup/Metrolist"
private const val UPSTREAM_INNERTUBEX_URL = "https://github.com/MetrolistGroup"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    logo: Painter,
    modifier: Modifier = Modifier,
    appName: String = "",
    version: String = BuildConfig.APP_VERSION,
    architecture: String = remember { getAppArchitecture().uppercase() },
    isDebug: Boolean = BuildConfig.DEBUG,
    tintLogo: Boolean = true,
    colorScheme: ColorScheme = MaterialTheme.colorScheme,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    bottomInset: Dp = 0.dp,
    onNavigateBack: (() -> Unit)? = null,
    onDevtoolsUnlocked: () -> Unit = {},
    changelog: List<Pair<String, List<String>>>? = null,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    var logoClickCount by rememberSaveable { mutableIntStateOf(0) }
    var devtoolsUnlocked by remember { mutableStateOf(Settings.shared.devtoolsUnlocked) }
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val uriHandler = LocalUriHandler.current
    val devtoolsEnabledMessage = stringResource(Res.string.devtools_enabled)
    val devmodeAlreadyActiveMessage = stringResource(Res.string.devmode_already_active)
    val diagnosticsCopiedMessage = stringResource(Res.string.about_diagnostics_copied)
    val copyDiagnostics = rememberCopyAppDiagnostics(isSignedIn = Settings.shared.innerTubeCookie.isNotBlank())

    fun handleLogoClick() {
        if (devtoolsUnlocked) {
            coroutineScope.launch { snackbarHostState.showSnackbar(devmodeAlreadyActiveMessage) }
        } else if (++logoClickCount >= 3) {
            logoClickCount = 0
            devtoolsUnlocked = true
            Settings.shared.devtoolsUnlocked = true
            onDevtoolsUnlocked()
            coroutineScope.launch { snackbarHostState.showSnackbar(devtoolsEnabledMessage) }
        }
    }

    Scaffold(
        modifier =
            if (onNavigateBack != null) {
                modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
            } else {
                modifier
            },
        containerColor = if (onNavigateBack == null) Color.Transparent else colorScheme.surface,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            if (onNavigateBack != null) {
                LargeFlexibleTopAppBar(
                    title = { Text(stringResource(Res.string.about)) },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack, shapes = IconButtonDefaults.shapes()) {
                            Icon(
                                LuctifyIcons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(Res.string.back),
                            )
                        }
                    },
                    colors =
                        TopAppBarDefaults.topAppBarColors(
                            containerColor = colorScheme.surface,
                            scrolledContainerColor = colorScheme.surfaceContainerHigh,
                        ),
                    scrollBehavior = scrollBehavior,
                )
            }
        },
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = bottomInset),
            )
        },
    ) { paddingValues ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScrollWithDrag(rememberScrollState())
                    .padding(contentPadding)
                    .padding(bottom = bottomInset),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            AppHeaderCard(
                logo = logo,
                tintLogo = tintLogo,
                appName = appName,
                version = version,
                architecture = architecture,
                isDebug = isDebug,
                colorScheme = colorScheme,
                onLogoClick = ::handleLogoClick,
                onVersionClick = {
                    copyDiagnostics()
                    coroutineScope.launch { snackbarHostState.showSnackbar(diagnosticsCopiedMessage) }
                },
            )

            DeveloperSection(
                colorScheme = colorScheme,
                onOpenGitHub = { runCatching { uriHandler.openUri(DEVELOPER_GITHUB_URL) } },
            )

            SupportSection(
                colorScheme = colorScheme,
                onOpenSupport = { runCatching { uriHandler.openUri(SUPPORT_KOFI_URL) } },
            )

            if (changelog == null || changelog.isNotEmpty()) {
                ChangelogSection(changelog, colorScheme)
            }

            OpenSourceSection(
                colorScheme = colorScheme,
                onOpenUpstream = { runCatching { uriHandler.openUri(UPSTREAM_METROLIST_URL) } },
                onOpenInnerTubeX = { runCatching { uriHandler.openUri(UPSTREAM_INNERTUBEX_URL) } },
                onOpenIssues = { runCatching { uriHandler.openUri(LUCTIFY_ISSUES_URL) } },
            )

            Spacer(Modifier.height(4.dp))

            Text(
                text = "Luctify v$version\nMaintained by Louie (5344Luc) · GPL-3.0",
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun AppHeaderCard(
    logo: Painter,
    tintLogo: Boolean,
    appName: String,
    version: String,
    architecture: String,
    isDebug: Boolean,
    colorScheme: ColorScheme,
    onLogoClick: () -> Unit,
    onVersionClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 28.dp),
        ) {
            Surface(
                onClick = onLogoClick,
                shape = RoundedCornerShape(26.dp),
                color = if (tintLogo) colorScheme.primaryContainer else Color(0xFF151921),
                shadowElevation = 4.dp,
                border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.35f)),
                modifier = Modifier.size(92.dp),
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = logo,
                        contentDescription = stringResource(Res.string.app_name),
                        colorFilter =
                            if (tintLogo) {
                                ColorFilter.tint(colorScheme.onPrimaryContainer, BlendMode.SrcIn)
                            } else {
                                null
                            },
                        modifier = Modifier.size(if (tintLogo) 68.dp else 80.dp),
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            Text(
                text = appName.ifBlank { stringResource(Res.string.app_name) },
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.4).sp,
                color = colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(8.dp))

            Surface(
                shape = CircleShape,
                color = luctifyAccent().copy(alpha = 0.14f),
            ) {
                Text(
                    text = stringResource(Res.string.app_tagline),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }

            Spacer(Modifier.height(16.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                InfoBadge(
                    "v$version",
                    colorScheme.surfaceContainerHighest,
                    colorScheme.onSurfaceVariant,
                    onClick = onVersionClick,
                )
                InfoBadge(architecture, colorScheme.surfaceContainerHighest, colorScheme.onSurfaceVariant)
                InfoBadge(
                    stringResource(if (isDebug) Res.string.build_type_debug else Res.string.build_type_release),
                    colorScheme.secondaryContainer,
                    colorScheme.onSecondaryContainer,
                )
            }
        }
    }
}

@Composable
private fun DeveloperSection(
    colorScheme: ColorScheme,
    onOpenGitHub: () -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(Res.string.about_developer_section),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Medium,
            color = colorScheme.primary,
            modifier = Modifier.padding(start = 4.dp, bottom = 10.dp).semantics { heading() },
        )
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clickable(
                            role = Role.Button,
                            onClickLabel = stringResource(Res.string.open_github_profile),
                            onClick = onOpenGitHub,
                        ).padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = colorScheme.surfaceContainerHighest,
                    border = BorderStroke(1.dp, luctifyAccent().copy(alpha = 0.45f)),
                    modifier = Modifier.size(52.dp),
                ) {
                    AsyncImage(
                        url = DEVELOPER_AVATAR_URL,
                        contentDescription = stringResource(Res.string.about_developer_name),
                        shape = CircleShape,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(Res.string.about_developer_name),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(Res.string.about_developer_role),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = LuctifyIconsBrand.Github,
                    contentDescription = stringResource(Res.string.open_github_profile),
                    tint = colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
                Icon(
                    imageVector = LuctifyIcons.Outlined.ChevronRight,
                    contentDescription = null,
                    tint = colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun ChangelogSection(
    changelog: List<Pair<String, List<String>>>?,
    colorScheme: ColorScheme,
) {
    val releases =
        changelog ?: listOf(
            "v3.0.0" to
                listOf(
                    stringResource(Res.string.about_changelog_v300_ui),
                    stringResource(Res.string.about_changelog_v300_local),
                    stringResource(Res.string.about_changelog_v300_player),
                    stringResource(Res.string.about_changelog_v300_profile),
                ),
            "v2.101.1" to
                listOf(
                    stringResource(Res.string.about_changelog_v21011_theme),
                    stringResource(Res.string.about_changelog_v21011_brand),
                    stringResource(Res.string.about_changelog_v21011_home),
                    stringResource(Res.string.about_changelog_v21011_profile),
                ),
            "v1.100.0" to
                listOf(
                    stringResource(Res.string.about_changelog_item_brand),
                    stringResource(Res.string.about_changelog_item_onboarding),
                    stringResource(Res.string.about_changelog_item_player),
                    stringResource(Res.string.about_changelog_item_privacy),
                    stringResource(Res.string.about_changelog_item_eq),
                ),
        )
    Column(Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(Res.string.about_changelog_section),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Medium,
            color = colorScheme.primary,
            modifier = Modifier.padding(start = 4.dp, bottom = 10.dp).semantics { heading() },
        )
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                releases.forEachIndexed { index, (releaseTag, entries) ->
                    if (index > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp),
                            color = colorScheme.outlineVariant.copy(alpha = 0.35f),
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = luctifyAccent().copy(alpha = 0.14f),
                    ) {
                        Text(
                            text = releaseTag,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                    entries.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Box(
                                modifier =
                                    Modifier
                                        .padding(top = 7.dp)
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(luctifyAccent()),
                            )
                            Text(
                                text = item,
                                style = MaterialTheme.typography.bodyMedium,
                                lineHeight = 20.sp,
                                color = colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SupportSection(
    colorScheme: ColorScheme,
    onOpenSupport: () -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(Res.string.about_support_section),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Medium,
            color = colorScheme.primary,
            modifier = Modifier.padding(start = 4.dp, bottom = 10.dp).semantics { heading() },
        )
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = luctifyAccent().copy(alpha = 0.08f),
            border = BorderStroke(1.dp, luctifyAccent().copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clickable(
                            role = Role.Button,
                            onClickLabel = stringResource(Res.string.about_support_open),
                            onClick = onOpenSupport,
                        ).padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = luctifyAccent().copy(alpha = 0.18f),
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            imageVector = LuctifyIconsBrand.BuyMeACoffee,
                            contentDescription = null,
                            tint = luctifyAccent(),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(Res.string.about_support_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(Res.string.about_support_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = LuctifyIcons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = stringResource(Res.string.about_support_open),
                    tint = colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun OpenSourceSection(
    colorScheme: ColorScheme,
    onOpenUpstream: () -> Unit,
    onOpenInnerTubeX: () -> Unit,
    onOpenIssues: () -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(Res.string.about_credits_section),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Medium,
            color = colorScheme.primary,
            modifier = Modifier.padding(start = 4.dp, bottom = 10.dp).semantics { heading() },
        )
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clickable(
                            role = Role.Button,
                            onClickLabel = stringResource(Res.string.about_credits_metrolist_open),
                            onClick = onOpenUpstream,
                        ).padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = colorScheme.surfaceContainerHighest,
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            imageVector = LuctifyIconsBrand.Github,
                            contentDescription = null,
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(Res.string.about_credits_metrolist_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(Res.string.about_credits_metrolist_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = LuctifyIcons.Outlined.ChevronRight,
                    contentDescription = stringResource(Res.string.about_credits_metrolist_open),
                    tint = colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clickable(
                            role = Role.Button,
                            onClick = onOpenInnerTubeX,
                        ).padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = colorScheme.surfaceContainerHighest,
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            imageVector = LuctifyIconsBrand.Github,
                            contentDescription = null,
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(Res.string.about_credits_innertubex_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(Res.string.about_credits_innertubex_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = LuctifyIcons.Outlined.ChevronRight,
                    contentDescription = null,
                    tint = colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clickable(
                            role = Role.Button,
                            onClick = onOpenIssues,
                        ).padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = colorScheme.primaryContainer,
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            imageVector = LuctifyIcons.Outlined.Info,
                            contentDescription = null,
                            tint = colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(Res.string.about_report_issue_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(Res.string.about_report_issue_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = LuctifyIcons.Outlined.ChevronRight,
                    contentDescription = null,
                    tint = colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun InfoBadge(
    label: String,
    containerColor: Color,
    contentColor: Color,
    onClick: (() -> Unit)? = null,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        contentColor = contentColor,
        modifier = if (onClick != null) Modifier.clip(RoundedCornerShape(20.dp)).clickable(role = Role.Button, onClick = onClick) else Modifier,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}
