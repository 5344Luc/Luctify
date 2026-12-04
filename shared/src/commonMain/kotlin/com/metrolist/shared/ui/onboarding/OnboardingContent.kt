@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.metrolist.shared.ui.onboarding

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.app_name
import com.metrolist.shared.generated.resources.app_tagline
import com.metrolist.shared.generated.resources.onboarding_notification_downloads
import com.metrolist.shared.generated.resources.onboarding_notification_playback
import com.metrolist.shared.generated.resources.onboarding_sentry_diagnostics
import com.metrolist.shared.generated.resources.onboarding_sentry_opt_in
import com.metrolist.shared.generated.resources.onboarding_sentry_private
import com.metrolist.shared.generated.resources.onboarding_step_of
import com.metrolist.shared.generated.resources.pause
import com.metrolist.shared.generated.resources.play
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.navigation.AdaptiveWidthBreakpoint
import com.metrolist.shared.ui.navigation.PredictiveNavigationContent
import com.metrolist.shared.ui.navigation.widthBreakpoint
import com.metrolist.shared.ui.theme.luctifyAccent
import com.metrolist.shared.ui.utils.verticalScrollWithDrag
import org.jetbrains.compose.resources.stringResource

enum class OnboardingPage {
    WELCOME,
    PROFILE_SETUP,
    FAVORITE_ARTISTS,
    MIGRATION,
    MIGRATION_COMPLETE,
    CRASH_REPORTS,
    NOTIFICATIONS,
    LANGUAGE_LYRICS,
    PLAYBACK,
    FINISH,
}

data class OnboardingPageContent(
    val page: OnboardingPage,
    val title: String,
    val description: String,
    val icon: ImageVector,
    val step: Int,
    val stepCount: Int,
    val primaryLabel: String,
    val secondaryLabel: String?,
    val isWorking: Boolean,
    val primaryEnabled: Boolean = true,
    val error: String?,
    val backLabel: String,
    val onPrimary: () -> Unit,
    val onSecondary: (() -> Unit)?,
    val onBack: (() -> Unit)?,
)

@Composable
fun OnboardingTransition(
    content: OnboardingPageContent,
    previousContent: OnboardingPageContent?,
    body: @Composable (OnboardingPageContent) -> Unit,
) {
    val history = remember { mutableMapOf<OnboardingPage, OnboardingPageContent>() }
    SideEffect {
        history[content.page] = content
        previousContent?.let { history[it.page] = it }
    }
    PredictiveNavigationContent(
        targetState = content.page,
        previousState = previousContent?.page ?: content.page,
        backEnabled = previousContent != null && content.onBack != null && !content.isWorking,
        onBack = { checkNotNull(content.onBack).invoke() },
        modifier = Modifier.fillMaxSize(),
    ) { page ->
        body(
            when (page) {
                content.page -> content
                previousContent?.page -> checkNotNull(previousContent)
                else -> history.getValue(page)
            },
        )
    }
}

@Composable
fun OnboardingContent(
    content: OnboardingPageContent,
    welcomeContent: @Composable (Modifier) -> Unit,
    featureContent: @Composable (OnboardingPage) -> Unit,
    modifier: Modifier = Modifier,
    preferredActionModifier: Modifier = Modifier,
    previousContent: OnboardingPageContent? = null,
) {
    var paused by rememberSaveable { mutableStateOf(false) }
    OnboardingTransition(content, previousContent) { page ->
        OnboardingPageLayout(page, welcomeContent, featureContent, modifier, preferredActionModifier, paused) { paused = it }
    }
}

@Composable
private fun OnboardingPageLayout(
    content: OnboardingPageContent,
    welcomeContent: @Composable (Modifier) -> Unit,
    featureContent: @Composable (OnboardingPage) -> Unit,
    modifier: Modifier = Modifier,
    preferredActionModifier: Modifier,
    paused: Boolean,
    onPausedChange: (Boolean) -> Unit,
) {
    val welcome = content.page == OnboardingPage.WELCOME
    val stepDescription = stringResource(Res.string.onboarding_step_of, content.step, content.stepCount)

    Box(
        modifier.fillMaxSize().clipToBounds().semantics {
            paneTitle = content.title
            stateDescription = stepDescription
        },
    ) {
        AnimatedVisibility(visible = welcome, enter = fadeIn(tween(360)), exit = fadeOut(tween(280))) {
            WelcomeBackdrop(paused)
        }
        AnimatedVisibility(visible = !welcome, enter = fadeIn(tween(320)), exit = fadeOut(tween(240))) {
            StepAmbientBackdrop()
        }
        BoxWithConstraints(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            val wide = maxWidth.widthBreakpoint >= AdaptiveWidthBreakpoint.EXPANDED && maxWidth > maxHeight
            val gutter = if (wide) 56.dp else 28.dp
            val stageWidth = minOf(maxWidth, 560.dp)
            val availableHeight = maxHeight
            Column(Modifier.width(stageWidth).fillMaxHeight().align(Alignment.Center)) {
                Box(Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
                    val pageContent = content
                    val pageWelcome = pageContent.page == OnboardingPage.WELCOME
                    val scrollState = rememberScrollState()
                    Column(Modifier.fillMaxSize().background(Color.Transparent)) {
                        if (pageWelcome) {
                            Row(
                                Modifier.fillMaxWidth().padding(start = gutter, end = gutter - 12.dp, top = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = stringResource(Res.string.app_name),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.4.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                                )
                                Spacer(Modifier.weight(1f))
                                IconButton(onClick = { onPausedChange(!paused) }, shapes = IconButtonDefaults.shapes()) {
                                    Icon(
                                        if (paused) MetrolistIcons.Filled.PlayArrow else MetrolistIcons.Filled.Pause,
                                        contentDescription = stringResource(if (paused) Res.string.play else Res.string.pause),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        } else {
                            OnboardingStepHeader(
                                step = pageContent.step,
                                stepCount = pageContent.stepCount,
                                modifier = Modifier.fillMaxWidth().padding(horizontal = gutter, vertical = 16.dp),
                            )
                        }
                        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                            val viewportHeight = maxHeight
                            if (pageWelcome) {
                                Column(
                                    Modifier
                                        .fillMaxWidth()
                                        .verticalScrollWithDrag(scrollState)
                                        .heightIn(min = viewportHeight)
                                        .padding(horizontal = gutter, vertical = if (availableHeight < 500.dp) 16.dp else 28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(28.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        shadowElevation = 6.dp,
                                        border =
                                            BorderStroke(
                                                1.dp,
                                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                            ),
                                        modifier = Modifier.size(96.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                            welcomeContent(Modifier.size(84.dp))
                                        }
                                    }

                                    Spacer(Modifier.height(32.dp))

                                    Surface(
                                        shape = CircleShape,
                                        color = luctifyAccent().copy(alpha = 0.14f),
                                    ) {
                                        Text(
                                            text = stringResource(Res.string.app_tagline),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                                        )
                                    }

                                    Spacer(Modifier.height(20.dp))

                                    Text(
                                        text = pageContent.title,
                                        style = MaterialTheme.typography.headlineLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 32.sp,
                                        lineHeight = 40.sp,
                                        letterSpacing = (-0.5).sp,
                                        textAlign = TextAlign.Center,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.widthIn(max = 460.dp).semantics { heading() },
                                    )

                                    Spacer(Modifier.height(12.dp))

                                    Text(
                                        text = pageContent.description,
                                        style = MaterialTheme.typography.bodyLarge,
                                        lineHeight = 24.sp,
                                        textAlign = TextAlign.Center,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.widthIn(max = 400.dp),
                                    )

                                    featureContent(pageContent.page)
                                    pageContent.error?.let {
                                        Text(
                                            it,
                                            color = MaterialTheme.colorScheme.error,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(top = 16.dp).semantics { liveRegion = LiveRegionMode.Polite },
                                        )
                                    }
                                }
                            } else {
                                Column(
                                    Modifier
                                        .fillMaxWidth()
                                        .verticalScrollWithDrag(scrollState)
                                        .heightIn(min = viewportHeight)
                                        .padding(
                                            horizontal = gutter,
                                            vertical = if (availableHeight < 500.dp) 12.dp else 20.dp,
                                        ),
                                    verticalArrangement = Arrangement.Top,
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border =
                                            BorderStroke(
                                                1.dp,
                                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                            ),
                                        modifier = Modifier.size(56.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                            Icon(
                                                pageContent.icon,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(26.dp),
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(24.dp))
                                    Text(
                                        text = pageContent.title,
                                        style = MaterialTheme.typography.headlineLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 30.sp,
                                        lineHeight = 38.sp,
                                        letterSpacing = (-0.4).sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.widthIn(max = 500.dp).semantics { heading() },
                                    )
                                    Text(
                                        text = pageContent.description,
                                        style = MaterialTheme.typography.bodyLarge,
                                        lineHeight = 24.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 12.dp).widthIn(max = 500.dp),
                                    )
                                    val details =
                                        when (pageContent.page) {
                                            OnboardingPage.CRASH_REPORTS -> {
                                                listOf(
                                                    MetrolistIcons.Outlined.Tune to stringResource(Res.string.onboarding_sentry_opt_in),
                                                    MetrolistIcons.Outlined.Info to stringResource(Res.string.onboarding_sentry_diagnostics),
                                                    MetrolistIcons.Rounded.Lock to stringResource(Res.string.onboarding_sentry_private),
                                                )
                                            }

                                            OnboardingPage.NOTIFICATIONS -> {
                                                listOf(
                                                    MetrolistIcons.Outlined.PlayArrow to
                                                        stringResource(Res.string.onboarding_notification_playback),
                                                    MetrolistIcons.Outlined.Download to
                                                        stringResource(Res.string.onboarding_notification_downloads),
                                                )
                                            }

                                            else -> {
                                                emptyList()
                                            }
                                        }
                                    if (details.isNotEmpty()) {
                                        Column(
                                            Modifier.fillMaxWidth().padding(top = 28.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            details.forEach { (icon, label) ->
                                                Surface(
                                                    shape = RoundedCornerShape(20.dp),
                                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                                    border =
                                                        BorderStroke(
                                                            1.dp,
                                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                                        ),
                                                    modifier = Modifier.fillMaxWidth(),
                                                ) {
                                                    Row(
                                                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                                    ) {
                                                        Surface(
                                                            shape = CircleShape,
                                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                                                            modifier = Modifier.size(38.dp),
                                                        ) {
                                                            Box(contentAlignment = Alignment.Center) {
                                                                Icon(
                                                                    icon,
                                                                    contentDescription = null,
                                                                    tint = MaterialTheme.colorScheme.primary,
                                                                    modifier = Modifier.size(20.dp),
                                                                )
                                                            }
                                                        }
                                                        Text(
                                                            text = label,
                                                            modifier = Modifier.weight(1f),
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            lineHeight = 20.sp,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    featureContent(pageContent.page)
                                    pageContent.error?.let {
                                        Text(
                                            it,
                                            color = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.padding(top = 16.dp).semantics { liveRegion = LiveRegionMode.Polite },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                OnboardingBottomActions(
                    content,
                    preferredActionModifier,
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = availableHeight * 0.45f)
                        .verticalScrollWithDrag(rememberScrollState())
                        .padding(horizontal = gutter, vertical = 20.dp),
                )
            }
        }
    }
}

@Composable
private fun OnboardingBottomActions(
    content: OnboardingPageContent,
    preferredActionModifier: Modifier,
    modifier: Modifier,
) {
    val secondaryWeight by animateFloatAsState(
        targetValue = if (content.secondaryLabel == null) 0f else 1f,
        animationSpec = tween(320),
        label = "Onboarding primary button width",
    )
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        content.onBack?.let { back ->
            IconButton(onClick = back, enabled = !content.isWorking, shapes = IconButtonDefaults.shapes()) {
                Icon(MetrolistIcons.AutoMirrored.Filled.ArrowBack, contentDescription = content.backLabel)
            }
        }
        if (content.page != OnboardingPage.WELCOME) {
            content.secondaryLabel?.let { secondary ->
                TextButton(
                    onClick = content.onSecondary ?: {},
                    enabled = !content.isWorking,
                    modifier = preferredActionModifier.weight(secondaryWeight.coerceAtLeast(0.001f)).heightIn(min = 56.dp),
                    shape = CircleShape,
                ) { Text(secondary, style = MaterialTheme.typography.titleSmall) }
            } ?: run {
                if (secondaryWeight > 0f) Spacer(Modifier.weight(secondaryWeight))
            }
        }
        Button(
            onClick = content.onPrimary,
            enabled = !content.isWorking && content.primaryEnabled,
            modifier =
                (if (content.secondaryLabel == null) preferredActionModifier else Modifier)
                    .weight(if (content.page == OnboardingPage.WELCOME) 1f else 3f - secondaryWeight)
                    .heightIn(min = 56.dp),
            shape = CircleShape,
        ) {
            Text(
                text = content.primaryLabel,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
            )
            if (content.page == OnboardingPage.WELCOME) {
                Spacer(Modifier.width(8.dp))
                Icon(
                    MetrolistIcons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun OnboardingStepHeader(
    step: Int,
    stepCount: Int,
    modifier: Modifier = Modifier,
) {
    val activeColor = luctifyAccent()
    val inactiveColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            for (index in 1..stepCount.coerceAtLeast(1)) {
                Box(
                    modifier =
                        Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(if (index <= step) activeColor else inactiveColor),
                )
            }
        }
        Text(
            text = stringResource(Res.string.onboarding_step_of, step, stepCount),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun StepAmbientBackdrop() {
    val surface = MaterialTheme.colorScheme.surface
    val accent = luctifyAccent()
    Canvas(Modifier.fillMaxSize().background(surface)) {
        val center = Offset(size.width * 0.85f, size.height * 0.06f)
        val radius = minOf(size.width, size.height) * 0.75f
        drawCircle(
            brush =
                Brush.radialGradient(
                    colors =
                        listOf(
                            accent.copy(alpha = 0.08f),
                            Color.Transparent,
                        ),
                    center = center,
                    radius = radius,
                ),
            radius = radius,
            center = center,
        )
    }
}

@Composable
private fun WelcomeBackdrop(paused: Boolean) {
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val motionEnabled = !paused && lifecycleState == Lifecycle.State.RESUMED
    val breath = remember { Animatable(0f) }
    val ringColor = MaterialTheme.colorScheme.outlineVariant
    val primaryTint = MaterialTheme.colorScheme.primary
    val accent = luctifyAccent()

    LaunchedEffect(motionEnabled) {
        if (motionEnabled) {
            breath.animateTo(
                targetValue = 1f,
                animationSpec =
                    infiniteRepeatable(
                        animation = tween(durationMillis = 5200, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse,
                    ),
            )
        }
    }

    Canvas(Modifier.fillMaxSize()) {
        val t = breath.value
        val lightCenter = Offset(size.width * 0.5f, size.height * 0.34f)
        val haloRadius = minOf(size.width, size.height) * (0.58f + t * 0.06f)

        // Subtle warm ambient halo evoking Luctify's "Shine a light on your sound"
        drawCircle(
            brush =
                Brush.radialGradient(
                    colors =
                        listOf(
                            accent.copy(alpha = 0.14f + t * 0.04f),
                            primaryTint.copy(alpha = 0.05f),
                            Color.Transparent,
                        ),
                    center = lightCenter,
                    radius = haloRadius,
                ),
            radius = haloRadius,
            center = lightCenter,
        )

        // Whisper-light concentric soundwave rings radiating gently from the emblem
        val baseRadius = minOf(size.width, size.height) * 0.24f
        val strokeWidth = 1.dp.toPx()
        for (i in 0..2) {
            val radius = baseRadius + i * (baseRadius * 0.42f) + t * 10.dp.toPx()
            val alpha = (0.28f - i * 0.08f).coerceAtLeast(0.05f)
            drawCircle(
                color = ringColor.copy(alpha = alpha),
                radius = radius,
                center = lightCenter,
                style = Stroke(width = strokeWidth),
            )
        }
    }
}
