@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.metrolist.android.onboarding

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.metrolist.shared.generated.resources.onboarding_artists_search_hint
import com.metrolist.shared.generated.resources.onboarding_artists_selected_count
import com.metrolist.shared.generated.resources.onboarding_avatar_presets
import com.metrolist.shared.generated.resources.profile_change_photo
import com.metrolist.shared.generated.resources.profile_local_name_label
import com.metrolist.shared.model.ArtistItem
import com.metrolist.shared.model.SearchFilter
import com.metrolist.shared.state.GlobalYouTubeRepository
import com.metrolist.shared.ui.components.CartoonAvatar
import com.metrolist.shared.ui.components.CartoonAvatarPreset
import com.metrolist.shared.ui.components.LocalProfileAvatar
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.icons.MetrolistIcons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import java.io.File
import kotlin.time.Clock

internal const val MIN_ONBOARDING_FAVORITE_ARTISTS = 3

internal data class OnboardingFavoriteArtist(
    val id: String,
    val name: String,
    val thumbnailUrl: String?,
)

private val FallbackStarterArtists =
    listOf(
        OnboardingFavoriteArtist("UC-9-kyTW8ZkZNDHQJ6FgpwQ", "The Weeknd", null),
        OnboardingFavoriteArtist("UC0C-w0YjGpqDXGB8IHb662A", "Ed Sheeran", null),
        OnboardingFavoriteArtist("UCqECaJ8Gagnn7YCbPEzWH6g", "Taylor Swift", null),
        OnboardingFavoriteArtist("UCByOQJjav0CUDwxCk-jVNRQ", "Drake", null),
        OnboardingFavoriteArtist("UCiGm_E4ZwYSHV3bcW1pnSeQ", "Billie Eilish", null),
        OnboardingFavoriteArtist("UC9CoOnJkIBMdeijd9qYoT_g", "Ariana Grande", null),
        OnboardingFavoriteArtist("UCmBA_wu8xGg1OfOkfW13Q0Q", "Bad Bunny", null),
        OnboardingFavoriteArtist("UCoUM-UJ7rirJYP8CQ0EIaHA", "Bruno Mars", null),
        OnboardingFavoriteArtist("UCDPM_n1atn2ijUwHd0NNRQw", "Coldplay", null),
    )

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
) {
    val searchState = rememberTextFieldState()
    val query = searchState.text.toString().trim()
    var artists by remember { mutableStateOf(FallbackStarterArtists) }
    var isSearching by remember { mutableStateOf(false) }

    LaunchedEffect(query) {
        if (query.isNotBlank()) {
            delay(320L)
        }
        isSearching = true
        val searchTerm = query.ifBlank { "popular music artists" }
        val fetched =
            withContext(Dispatchers.IO) {
                runCatching {
                    GlobalYouTubeRepository.instance
                        .searchFiltered(searchTerm, SearchFilter.ARTIST, recordSearchHistory = false)
                        .items
                        .filterIsInstance<ArtistItem>()
                        .map { item ->
                            OnboardingFavoriteArtist(
                                id = item.id,
                                name = item.title,
                                thumbnailUrl = item.thumbnail,
                            )
                        }.distinctBy { it.id }
                        .take(12)
                }.getOrDefault(emptyList())
            }
        artists = if (fetched.isNotEmpty()) fetched else FallbackStarterArtists
        isSearching = false
    }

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
                    if (selectedArtists.size >= MIN_ONBOARDING_FAVORITE_ARTISTS) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
            ) {
                Text(
                    text = stringResource(Res.string.onboarding_artists_selected_count, selectedArtists.size),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color =
                        if (selectedArtists.size >= MIN_ONBOARDING_FAVORITE_ARTISTS) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
            if (isSearching) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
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

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            artists.chunked(3).forEach { rowArtists ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    rowArtists.forEach { artist ->
                        val selected = artist.id in selectedArtists
                        OnboardingArtistTile(
                            artist = artist,
                            selected = selected,
                            onClick = { onToggleArtist(artist) },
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
    }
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
