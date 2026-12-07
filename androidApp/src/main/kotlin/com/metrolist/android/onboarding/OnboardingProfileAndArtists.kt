@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)

package com.metrolist.android.onboarding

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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.maxLengthReject
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.db.entities.ArtistEntity
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.account_user_icon
import com.metrolist.shared.generated.resources.audio_normalization
import com.metrolist.shared.generated.resources.lock_screen_player
import com.metrolist.shared.generated.resources.onboarding_artists_loading
import com.metrolist.shared.generated.resources.onboarding_artists_no_results
import com.metrolist.shared.generated.resources.onboarding_artists_offline_desc
import com.metrolist.shared.generated.resources.onboarding_artists_offline_title
import com.metrolist.shared.generated.resources.onboarding_artists_ready_count
import com.metrolist.shared.generated.resources.onboarding_artists_related_badge
import com.metrolist.shared.generated.resources.onboarding_artists_search_hint
import com.metrolist.shared.generated.resources.onboarding_artists_selected_count
import com.metrolist.shared.generated.resources.onboarding_avatar_presets
import com.metrolist.shared.generated.resources.onboarding_finish_default_name
import com.metrolist.shared.generated.resources.onboarding_finish_summary_artists
import com.metrolist.shared.generated.resources.onboarding_finish_summary_style
import com.metrolist.shared.generated.resources.onboarding_setup_lockscreen_desc
import com.metrolist.shared.generated.resources.onboarding_setup_notifications_desc
import com.metrolist.shared.generated.resources.onboarding_setup_notifications_title
import com.metrolist.shared.generated.resources.onboarding_setup_player_style
import com.metrolist.shared.generated.resources.onboarding_setup_quick_controls
import com.metrolist.shared.generated.resources.onboarding_setup_swipe_desc
import com.metrolist.shared.generated.resources.onboarding_setup_swipe_title
import com.metrolist.shared.generated.resources.onboarding_welcome_feature_gestures_desc
import com.metrolist.shared.generated.resources.onboarding_welcome_feature_gestures_title
import com.metrolist.shared.generated.resources.onboarding_welcome_feature_players_desc
import com.metrolist.shared.generated.resources.onboarding_welcome_feature_players_title
import com.metrolist.shared.generated.resources.onboarding_welcome_feature_privacy_desc
import com.metrolist.shared.generated.resources.onboarding_welcome_feature_privacy_title
import com.metrolist.shared.generated.resources.onboarding_welcome_feature_streaming_desc
import com.metrolist.shared.generated.resources.onboarding_welcome_feature_streaming_title
import com.metrolist.shared.generated.resources.player_type_classic
import com.metrolist.shared.generated.resources.player_type_luctify
import com.metrolist.shared.generated.resources.player_type_minimal
import com.metrolist.shared.generated.resources.player_type_modern
import com.metrolist.shared.generated.resources.player_type_vintage
import com.metrolist.shared.generated.resources.profile_change_photo
import com.metrolist.shared.generated.resources.profile_local_name_label
import com.metrolist.shared.generated.resources.retry
import com.metrolist.shared.generated.resources.skip_silence
import com.metrolist.shared.generated.resources.skip_silence_desc
import com.metrolist.shared.model.AlbumItem
import com.metrolist.shared.model.ArtistItem
import com.metrolist.shared.model.SearchFilter
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.settings.PlayerType
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.state.GlobalYouTubeRepository
import com.metrolist.shared.ui.components.CartoonAvatar
import com.metrolist.shared.ui.components.CartoonAvatarPreset
import com.metrolist.shared.ui.components.LocalProfileAvatar
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.icons.MetrolistIcons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import java.io.File
import kotlin.time.Clock

internal const val MIN_ONBOARDING_FAVORITE_ARTISTS = 6

internal data class OnboardingFavoriteArtist(
    val id: String,
    val name: String,
    val thumbnailUrl: String?,
    val isRelated: Boolean = false,
)

@Composable
internal fun OnboardingWelcomeFeatures() {
    val features =
        listOf(
            Triple(
                MetrolistIcons.Outlined.LibraryMusic,
                stringResource(Res.string.onboarding_welcome_feature_streaming_title),
                stringResource(Res.string.onboarding_welcome_feature_streaming_desc),
            ),
            Triple(
                MetrolistIcons.Outlined.Palette,
                stringResource(Res.string.onboarding_welcome_feature_players_title),
                stringResource(Res.string.onboarding_welcome_feature_players_desc),
            ),
            Triple(
                MetrolistIcons.Outlined.Lyrics,
                stringResource(Res.string.onboarding_welcome_feature_gestures_title),
                stringResource(Res.string.onboarding_welcome_feature_gestures_desc),
            ),
            Triple(
                MetrolistIcons.Rounded.Lock,
                stringResource(Res.string.onboarding_welcome_feature_privacy_title),
                stringResource(Res.string.onboarding_welcome_feature_privacy_desc),
            ),
        )
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        features.forEach { (icon, title, description) ->
            WelcomeFeatureRow(icon = icon, title = title, description = description)
        }
    }
}

@Composable
private fun WelcomeFeatureRow(
    icon: ImageVector,
    title: String,
    description: String,
) {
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
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    lineHeight = 18.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
internal fun OnboardingProfileSetupFeature(
    profileName: String,
    avatarUri: String,
    onProfileNameChange: (String) -> Unit,
    onAvatarUriChange: (String) -> Unit,
) {
    val context = LocalContext.current
    val nameState = rememberTextFieldState(initialText = profileName)
    LaunchedEffect(nameState.text) {
        onProfileNameChange(nameState.text.toString())
    }
    val photoPickerLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { pickedUri ->
            if (pickedUri != null) {
                val savedUri = saveOnboardingProfilePhoto(context, pickedUri)
                if (savedUri != null) {
                    onAvatarUriChange(savedUri)
                }
            }
        }

    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        LocalProfileAvatar(
            avatarUri = avatarUri.takeIf { it.isNotBlank() },
            contentDescription = stringResource(Res.string.account_user_icon),
            fallbackIconSize = 40.dp,
            modifier =
                Modifier
                    .size(92.dp)
                    .clip(CircleShape)
                    .border(3.dp, MaterialTheme.colorScheme.primary, CircleShape),
        )

        Text(
            text = stringResource(Res.string.onboarding_avatar_presets),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items(CartoonAvatarPreset.entries, key = { it.id }) { preset ->
                val selected = avatarUri == preset.uri
                Box(
                    modifier =
                        Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .then(
                                if (selected) {
                                    Modifier.border(2.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                } else {
                                    Modifier
                                },
                            ).padding(2.dp)
                            .clickable(role = Role.Button) { onAvatarUriChange(preset.uri) },
                ) {
                    CartoonAvatar(preset = preset, modifier = Modifier.fillMaxSize())
                }
            }
        }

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

        OutlinedTextField(
            state = nameState,
            label = { Text(stringResource(Res.string.profile_local_name_label)) },
            inputTransformation = InputTransformation.maxLengthReject(32),
            lineLimits = TextFieldLineLimits.SingleLine,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
internal fun OnboardingFavoriteArtistsFeature(
    selectedArtists: Map<String, OnboardingFavoriteArtist>,
    onToggleArtist: (OnboardingFavoriteArtist) -> Unit,
    onLoadFailedChange: (Boolean) -> Unit = {},
) {
    val searchState = rememberTextFieldState()
    val query = searchState.text.toString().trim()
    val scope = rememberCoroutineScope()
    var discoveredArtists by remember { mutableStateOf<List<OnboardingFavoriteArtist>>(emptyList()) }
    var searchResults by remember { mutableStateOf<List<OnboardingFavoriteArtist>>(emptyList()) }
    var isLoadingInitial by remember { mutableStateOf(true) }
    var isSearching by remember { mutableStateOf(false) }
    var isExpandingRelated by remember { mutableStateOf(false) }
    var loadFailed by remember { mutableStateOf(false) }
    var retryToken by remember { mutableIntStateOf(0) }
    val expandedArtistIds = remember { mutableSetOf<String>() }

    LaunchedEffect(retryToken) {
        isLoadingInitial = true
        loadFailed = false
        onLoadFailedChange(false)
        val fetched = fetchDynamicStarterArtists()
        discoveredArtists = fetched
        isLoadingInitial = false
        loadFailed = fetched.isEmpty()
        onLoadFailedChange(loadFailed)
    }

    LaunchedEffect(query) {
        if (query.isBlank()) {
            searchResults = emptyList()
            isSearching = false
            return@LaunchedEffect
        }
        delay(320L)
        isSearching = true
        val fetched =
            withContext(Dispatchers.IO) {
                runCatching {
                    GlobalYouTubeRepository.instance
                        .searchFiltered(query, SearchFilter.ARTIST, recordSearchHistory = false)
                        .items
                        .filterIsInstance<ArtistItem>()
                        .map { item ->
                            OnboardingFavoriteArtist(
                                id = item.id,
                                name = item.title,
                                thumbnailUrl = item.thumbnail,
                            )
                        }.distinctBy { it.id }
                        .take(18)
                }.getOrDefault(emptyList())
            }
        searchResults = fetched
        isSearching = false
    }

    val displayedArtists =
        remember(query, discoveredArtists, searchResults) {
            if (query.isNotBlank()) searchResults else discoveredArtists
        }

    fun handleArtistTap(artist: OnboardingFavoriteArtist) {
        val wasSelected = artist.id in selectedArtists
        onToggleArtist(artist)
        if (!wasSelected && expandedArtistIds.add(artist.id)) {
            scope.launch {
                isExpandingRelated = true
                val related = fetchRelatedArtists(artist.id)
                if (related.isNotEmpty()) {
                    val existingIds = discoveredArtists.mapTo(mutableSetOf()) { it.id }
                    val additions = related.filter { it.id !in existingIds }.take(6)
                    if (additions.isNotEmpty()) {
                        discoveredArtists = discoveredArtists + additions
                    }
                }
                isExpandingRelated = false
            }
        }
    }

    val meetsMinimum = selectedArtists.size >= MIN_ONBOARDING_FAVORITE_ARTISTS

    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color =
                    if (meetsMinimum) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
            ) {
                Text(
                    text =
                        if (meetsMinimum) {
                            stringResource(Res.string.onboarding_artists_ready_count, selectedArtists.size)
                        } else {
                            stringResource(Res.string.onboarding_artists_selected_count, selectedArtists.size)
                        },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color =
                        if (meetsMinimum) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
            if (isLoadingInitial || isSearching || isExpandingRelated) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            }
        }

        if (selectedArtists.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items(selectedArtists.values.toList(), key = { it.id }) { picked ->
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier =
                            Modifier
                                .clip(CircleShape)
                                .clickable(role = Role.Button) { onToggleArtist(picked) },
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 10.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = picked.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Icon(
                                imageVector = MetrolistIcons.Outlined.Close,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.75f),
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }
            }
        }

        OutlinedTextField(
            state = searchState,
            placeholder = { Text(stringResource(Res.string.onboarding_artists_search_hint), fontSize = 14.sp) },
            leadingIcon = {
                Icon(
                    imageVector = MetrolistIcons.Outlined.Search,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            },
            lineLimits = TextFieldLineLimits.SingleLine,
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth(),
        )

        when {
            isLoadingInitial && displayedArtists.isEmpty() -> {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp, horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
                        Text(
                            text = stringResource(Res.string.onboarding_artists_loading),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            loadFailed && query.isBlank() && displayedArtists.isEmpty() -> {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = stringResource(Res.string.onboarding_artists_offline_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = stringResource(Res.string.onboarding_artists_offline_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        FilledTonalButton(
                            onClick = { retryToken++ },
                            shape = CircleShape,
                        ) {
                            Icon(
                                imageVector = MetrolistIcons.Outlined.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(Res.string.retry))
                        }
                    }
                }
            }

            query.isNotBlank() && !isSearching && displayedArtists.isEmpty() -> {
                Text(
                    text = stringResource(Res.string.onboarding_artists_no_results),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                )
            }

            else -> {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    displayedArtists.chunked(3).forEach { rowArtists ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            rowArtists.forEach { artist ->
                                val selected = artist.id in selectedArtists
                                OnboardingArtistTile(
                                    artist = artist,
                                    selected = selected,
                                    onClick = { handleArtistTap(artist) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            repeat(3 - rowArtists.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun OnboardingQuickSetupFeature(
    notificationsEnabled: Boolean,
    onNotificationsToggle: (Boolean) -> Unit,
    languageSection: @Composable () -> Unit,
) {
    var selectedPlayerType by remember { mutableStateOf(Settings.shared.playerType) }
    var swipeToSkip by remember { mutableStateOf(Settings.shared.swipeThumbnail && Settings.shared.swipeToSong) }
    var lockScreenControls by remember { mutableStateOf(Settings.shared.lockScreenPlayer) }
    var audioNormalization by remember { mutableStateOf(Settings.shared.audioNormalization) }
    var skipSilence by remember { mutableStateOf(Settings.shared.skipSilence) }

    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = stringResource(Res.string.onboarding_setup_player_style),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PlayerType.entries.forEach { type ->
                    val isSelected = selectedPlayerType == type
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            selectedPlayerType = type
                            Settings.shared.playerType = type
                        },
                        label = { Text(playerTypeLabel(type)) },
                        leadingIcon =
                            if (isSelected) {
                                {
                                    Icon(
                                        imageVector = MetrolistIcons.Filled.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            } else {
                                null
                            },
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(Res.string.onboarding_setup_quick_controls),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    QuickSetupToggleRow(
                        title = stringResource(Res.string.onboarding_setup_notifications_title),
                        description = stringResource(Res.string.onboarding_setup_notifications_desc),
                        checked = notificationsEnabled,
                        onCheckedChange = onNotificationsToggle,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    QuickSetupToggleRow(
                        title = stringResource(Res.string.onboarding_setup_swipe_title),
                        description = stringResource(Res.string.onboarding_setup_swipe_desc),
                        checked = swipeToSkip,
                        onCheckedChange = { enabled ->
                            swipeToSkip = enabled
                            Settings.shared.swipeThumbnail = enabled
                            Settings.shared.swipeToSong = enabled
                        },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    QuickSetupToggleRow(
                        title = stringResource(Res.string.lock_screen_player),
                        description = stringResource(Res.string.onboarding_setup_lockscreen_desc),
                        checked = lockScreenControls,
                        onCheckedChange = { enabled ->
                            lockScreenControls = enabled
                            Settings.shared.lockScreenPlayer = enabled
                        },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    QuickSetupToggleRow(
                        title = stringResource(Res.string.audio_normalization),
                        description = null,
                        checked = audioNormalization,
                        onCheckedChange = { enabled ->
                            audioNormalization = enabled
                            Settings.shared.audioNormalization = enabled
                        },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    QuickSetupToggleRow(
                        title = stringResource(Res.string.skip_silence),
                        description = stringResource(Res.string.skip_silence_desc),
                        checked = skipSilence,
                        onCheckedChange = { enabled ->
                            skipSilence = enabled
                            Settings.shared.skipSilence = enabled
                        },
                    )
                }
            }
        }

        languageSection()
    }
}

@Composable
private fun QuickSetupToggleRow(
    title: String,
    description: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Switch) { onCheckedChange(!checked) }
                .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (!description.isNullOrBlank()) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 16.sp,
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

@Composable
internal fun OnboardingFinishSummaryCard(
    profileName: String,
    avatarUri: String,
    selectedArtistCount: Int,
) {
    val displayName = profileName.trim().ifBlank { stringResource(Res.string.onboarding_finish_default_name) }
    val playerLabel = playerTypeLabel(Settings.shared.playerType)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            LocalProfileAvatar(
                avatarUri = avatarUri.takeIf { it.isNotBlank() },
                contentDescription = stringResource(Res.string.account_user_icon),
                fallbackIconSize = 26.dp,
                modifier =
                    Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (selectedArtistCount > 0) {
                    Text(
                        text = stringResource(Res.string.onboarding_finish_summary_artists, selectedArtistCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium,
                    )
                }
                Text(
                    text = stringResource(Res.string.onboarding_finish_summary_style, playerLabel),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun playerTypeLabel(type: PlayerType): String =
    when (type) {
        PlayerType.LUCTIFY -> stringResource(Res.string.player_type_luctify)
        PlayerType.MODERN -> stringResource(Res.string.player_type_modern)
        PlayerType.VINTAGE -> stringResource(Res.string.player_type_vintage)
        PlayerType.CLASSIC -> stringResource(Res.string.player_type_classic)
        PlayerType.MINIMAL -> stringResource(Res.string.player_type_minimal)
    }

@Composable
private fun OnboardingArtistTile(
    artist: OnboardingFavoriteArtist,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(
        modifier =
            modifier
                .clip(RoundedCornerShape(16.dp))
                .clickable(role = Role.Button, onClick = onClick)
                .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier.size(76.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(colorScheme.surfaceContainerHigh)
                        .then(
                            if (selected) {
                                Modifier.border(3.dp, colorScheme.primary, CircleShape)
                            } else {
                                Modifier
                            },
                        ),
                contentAlignment = Alignment.Center,
            ) {
                if (!artist.thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(
                        url = artist.thumbnailUrl,
                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                        shape = CircleShape,
                    )
                } else {
                    Text(
                        text = artist.name.take(1).uppercase(),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.primary,
                    )
                }
            }
            if (selected) {
                Box(
                    modifier =
                        Modifier
                            .align(Alignment.BottomEnd)
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = MetrolistIcons.Filled.Check,
                        contentDescription = null,
                        tint = colorScheme.onPrimary,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        }
        Text(
            text = artist.name,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) colorScheme.primary else colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 16.sp,
        )
        if (artist.isRelated && !selected) {
            Surface(
                shape = CircleShape,
                color = colorScheme.secondaryContainer.copy(alpha = 0.7f),
            ) {
                Text(
                    text = stringResource(Res.string.onboarding_artists_related_badge),
                    fontSize = 10.sp,
                    color = colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp),
                )
            }
        }
    }
}

private suspend fun fetchDynamicStarterArtists(): List<OnboardingFavoriteArtist> =
    withContext(Dispatchers.IO) {
        val repository = GlobalYouTubeRepository.instance
        val discovered = LinkedHashMap<String, OnboardingFavoriteArtist>()

        fun addArtistItem(item: ArtistItem) {
            if (item.id.isNotBlank() && item.title.isNotBlank()) {
                discovered.putIfAbsent(
                    item.id,
                    OnboardingFavoriteArtist(
                        id = item.id,
                        name = item.title,
                        thumbnailUrl = item.thumbnail,
                    ),
                )
            }
        }

        val browseIds = listOf("FEmusic_charts", "FEmusic_explore", "FEmusic_home")
        val fallbackArtistRefs = LinkedHashMap<String, Pair<String, String?>>()

        for (browseId in browseIds) {
            val page =
                runCatching {
                    repository.getHomePageData(browseId = browseId, setLogin = false)
                }.getOrNull() ?: continue

            page.sections.forEach { section ->
                section.items.forEach { item ->
                    when (item) {
                        is ArtistItem -> {
                            addArtistItem(item)
                        }

                        is SongItem -> {
                            item.artists.forEach { artist ->
                                val id = artist.id
                                if (!id.isNullOrBlank() && artist.name.isNotBlank()) {
                                    fallbackArtistRefs.putIfAbsent(id, artist.name to (artist.thumbnail ?: item.thumbnail))
                                }
                            }
                        }

                        is AlbumItem -> {
                            item.artists.forEach { artist ->
                                val id = artist.id
                                if (!id.isNullOrBlank() && artist.name.isNotBlank()) {
                                    fallbackArtistRefs.putIfAbsent(id, artist.name to (artist.thumbnail ?: item.thumbnail))
                                }
                            }
                        }

                        else -> {}
                    }
                }
            }
            if (discovered.size >= 18) break
        }

        if (discovered.size < 18) {
            fallbackArtistRefs.forEach { (id, nameAndThumb) ->
                if (discovered.size < 24 && id !in discovered) {
                    discovered[id] =
                        OnboardingFavoriteArtist(
                            id = id,
                            name = nameAndThumb.first,
                            thumbnailUrl = nameAndThumb.second,
                        )
                }
            }
        }

        discovered.values.take(24)
    }

private suspend fun fetchRelatedArtists(artistId: String): List<OnboardingFavoriteArtist> =
    withContext(Dispatchers.IO) {
        runCatching {
            GlobalYouTubeRepository.instance
                .getArtist(artistId)
                .sections
                .values
                .flatten()
                .filterIsInstance<ArtistItem>()
                .filter { it.id.isNotBlank() && it.id != artistId && it.title.isNotBlank() }
                .distinctBy { it.id }
                .map { item ->
                    OnboardingFavoriteArtist(
                        id = item.id,
                        name = item.title,
                        thumbnailUrl = item.thumbnail,
                        isRelated = true,
                    )
                }
        }.getOrDefault(emptyList())
    }

internal suspend fun persistOnboardingFavoriteArtists(
    database: MusicDatabase,
    artists: Collection<OnboardingFavoriteArtist>,
) {
    if (artists.isEmpty()) return
    withContext(Dispatchers.IO) {
        val now = Clock.System.now().toLocalDateTime(TimeZone.UTC)
        artists.forEach { artist ->
            runCatching {
                database.dao().upsert(
                    ArtistEntity(
                        id = artist.id,
                        name = artist.name,
                        thumbnailUrl = artist.thumbnailUrl,
                        lastUpdateTime = now,
                        bookmarkedAt = now,
                    ),
                )
            }
        }
    }
}

private fun saveOnboardingProfilePhoto(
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
