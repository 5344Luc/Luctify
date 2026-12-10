package com.luctify.android.cloud

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import android.util.Log
import android.widget.Toast
import com.luctify.shared.db.MusicDatabase
import com.luctify.shared.db.entities.PlaylistEntity
import com.luctify.shared.db.entities.PlaylistSongMap
import com.luctify.shared.db.entities.SongEntity
import com.luctify.shared.settings.Settings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import kotlin.time.Clock

enum class CloudSyncProvider(val id: String, val label: String) {
    DISCORD("discord", "Discord"),
    FACEBOOK("facebook", "Facebook"),
}

data class CloudSyncState(
    val isSignedIn: Boolean = false,
    val userId: String = "",
    val provider: String = "",
    val displayName: String = "",
    val avatarUrl: String = "",
    val isSyncing: Boolean = false,
    val lastSyncedAtMs: Long = 0L,
    val statusMessage: String? = null,
)

@Serializable
private data class SyncedTrackPayload(
    val id: String,
    val title: String,
    val duration: Int = -1,
    val thumbnailUrl: String? = null,
    val albumName: String? = null,
)

@Serializable
private data class SyncedPlaylistPayload(
    val id: String,
    val name: String,
    val songIds: List<String> = emptyList(),
)

object LuctifyCloudSyncManager {
    private const val TAG = "LuctifyCloudSync"
    private const val SUPABASE_URL = "https://iaybkijmndqacploumnh.supabase.co"
    private const val SUPABASE_KEY = "sb_publishable_lO7p9lHrD5XBL7ZwM8hCDQ_YmDpwnDJ"
    private const val REDIRECT_URI = "luctify-auth://supabase/callback"
    private const val PREFS_NAME = "luctify_cloud_sync"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private val _state = MutableStateFlow(CloudSyncState())
    val state: StateFlow<CloudSyncState> = _state.asStateFlow()

    fun initialize(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val token = prefs.getString("access_token", "").orEmpty()
        val uid = prefs.getString("user_id", "").orEmpty()
        if (token.isNotBlank() && uid.isNotBlank()) {
            _state.value =
                CloudSyncState(
                    isSignedIn = true,
                    userId = uid,
                    provider = prefs.getString("provider", "").orEmpty(),
                    displayName = prefs.getString("display_name", "").orEmpty(),
                    avatarUrl = prefs.getString("avatar_url", "").orEmpty(),
                    lastSyncedAtMs = prefs.getLong("last_synced_ms", 0L),
                )
        }
    }

    fun startOAuthSignIn(
        context: Context,
        provider: CloudSyncProvider,
    ) {
        val verifier = generatePkceVerifier()
        val challenge = sha256Base64Url(verifier)
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString("pkce_verifier", verifier)
            .putString("pending_provider", provider.id)
            .apply()

        val authUrl =
            "$SUPABASE_URL/auth/v1/authorize" +
                "?provider=${provider.id}" +
                "&redirect_to=${URLEncoder.encode(REDIRECT_URI, "UTF-8")}" +
                "&code_challenge=${URLEncoder.encode(challenge, "UTF-8")}" +
                "&code_challenge_method=s256"

        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(authUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }.onFailure {
            Toast.makeText(context, "Could not open browser for sign-in", Toast.LENGTH_SHORT).show()
        }
    }

    fun handleCallback(
        context: Context,
        intent: Intent?,
        database: MusicDatabase? = null,
    ): Boolean {
        val data = intent?.data ?: return false
        if (data.scheme != "luctify-auth" || data.host != "supabase") return false

        val appCtx = context.applicationContext
        val code = data.getQueryParameter("code")
        val fragment = data.fragment.orEmpty()
        val fragmentParams =
            fragment
                .split("&")
                .mapNotNull { part ->
                    val idx = part.indexOf('=')
                    if (idx > 0) part.substring(0, idx) to Uri.decode(part.substring(idx + 1)) else null
                }.toMap()

        scope.launch {
            try {
                val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val pendingProvider = prefs.getString("pending_provider", "").orEmpty()
                val tokenResult =
                    when {
                        !code.isNullOrBlank() -> {
                            val verifier = prefs.getString("pkce_verifier", "").orEmpty()
                            exchangePkceCode(code, verifier)
                        }
                        !fragmentParams["access_token"].isNullOrBlank() -> {
                            Pair(
                                fragmentParams["access_token"].orEmpty(),
                                fragmentParams["refresh_token"].orEmpty(),
                            )
                        }
                        else -> null
                    }

                if (tokenResult == null || tokenResult.first.isBlank()) {
                    showToast(appCtx, "Cloud sign-in failed. Check provider settings in Supabase.")
                    return@launch
                }

                val (accessToken, refreshToken) = tokenResult
                val userObj = fetchUser(accessToken)
                val userId = userObj?.get("id")?.jsonPrimitive?.contentOrNull.orEmpty()
                if (userId.isBlank()) {
                    showToast(appCtx, "Could not load user profile from Supabase.")
                    return@launch
                }

                val meta = userObj?.get("user_metadata")?.jsonObject
                val appMeta = userObj?.get("app_metadata")?.jsonObject
                val provider =
                    appMeta?.get("provider")?.jsonPrimitive?.contentOrNull
                        ?: pendingProvider.ifBlank { "cloud" }
                val displayName =
                    meta?.get("full_name")?.jsonPrimitive?.contentOrNull
                        ?: meta?.get("name")?.jsonPrimitive?.contentOrNull
                        ?: meta?.get("preferred_username")?.jsonPrimitive?.contentOrNull
                        ?: userObj?.get("email")?.jsonPrimitive?.contentOrNull
                        ?: "Luctify Listener"
                val avatarUrl =
                    meta?.get("avatar_url")?.jsonPrimitive?.contentOrNull
                        ?: meta?.get("picture")?.jsonPrimitive?.contentOrNull
                        ?: ""

                prefs.edit()
                    .putString("access_token", accessToken)
                    .putString("refresh_token", refreshToken)
                    .putString("user_id", userId)
                    .putString("provider", provider)
                    .putString("display_name", displayName)
                    .putString("avatar_url", avatarUrl)
                    .remove("pkce_verifier")
                    .apply()

                if (Settings.shared.localProfileName.isBlank() && displayName.isNotBlank()) {
                    Settings.shared.localProfileName = displayName
                }
                if (Settings.shared.localProfileAvatarUri.isBlank() && avatarUrl.isNotBlank()) {
                    Settings.shared.localProfileAvatarUri = avatarUrl
                }

                _state.value =
                    CloudSyncState(
                        isSignedIn = true,
                        userId = userId,
                        provider = provider,
                        displayName = displayName,
                        avatarUrl = avatarUrl,
                        lastSyncedAtMs = prefs.getLong("last_synced_ms", 0L),
                        statusMessage = "Connected via ${provider.replaceFirstChar { it.uppercase() }}",
                    )

                showToast(appCtx, "Connected to Luctify Cloud Sync as $displayName!")
                if (database != null) {
                    syncNow(appCtx, database)
                }
            } catch (t: Throwable) {
                Log.e(TAG, "Cloud OAuth callback failed", t)
                showToast(appCtx, "Cloud sign-in error: ${t.message}")
            }
        }
        return true
    }

    fun syncNow(
        context: Context,
        database: MusicDatabase,
    ) {
        val appCtx = context.applicationContext
        if (_state.value.isSyncing) return

        scope.launch {
            val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            var accessToken = prefs.getString("access_token", "").orEmpty()
            val refreshToken = prefs.getString("refresh_token", "").orEmpty()
            val userId = prefs.getString("user_id", "").orEmpty()

            if (accessToken.isBlank() || userId.isBlank()) {
                showToast(appCtx, "Sign in with Discord or Facebook first to sync.")
                return@launch
            }

            _state.value = _state.value.copy(isSyncing = true, statusMessage = "Syncing…")
            try {
                // 1. Fetch remote sync snapshot (refresh token automatically on 401)
                var remoteResp = httpRequest("GET", "$SUPABASE_URL/rest/v1/luctify_user_sync?user_id=eq.$userId&select=*", accessToken)
                if (remoteResp.first == 401 && refreshToken.isNotBlank()) {
                    val refreshed = refreshAccessToken(refreshToken)
                    if (refreshed != null) {
                        accessToken = refreshed.first
                        prefs.edit()
                            .putString("access_token", refreshed.first)
                            .putString("refresh_token", refreshed.second)
                            .apply()
                        remoteResp = httpRequest("GET", "$SUPABASE_URL/rest/v1/luctify_user_sync?user_id=eq.$userId&select=*", accessToken)
                    }
                }

                if (remoteResp.first !in 200..299) {
                    _state.value = _state.value.copy(isSyncing = false, statusMessage = "Sync failed (HTTP ${remoteResp.first})")
                    showToast(appCtx, "Cloud sync failed (HTTP ${remoteResp.first}). Did you run the SQL setup?")
                    return@launch
                }

                val remoteRows = runCatching { json.parseToJsonElement(remoteResp.second).jsonArray }.getOrNull()
                val remoteRow = remoteRows?.firstOrNull()?.jsonObject

                val remoteLiked =
                    remoteRow?.get("liked_songs_json")?.let {
                        runCatching { json.decodeFromString<List<SyncedTrackPayload>>(it.toString()) }.getOrDefault(emptyList())
                    }.orEmpty()
                val remotePlaylists =
                    remoteRow?.get("playlists_json")?.let {
                        runCatching { json.decodeFromString<List<SyncedPlaylistPayload>>(it.toString()) }.getOrDefault(emptyList())
                    }.orEmpty()

                // 2. Read local liked songs & playlists
                val dao = database.dao()
                val localLikedSongs = dao.likedSongsByCreateDateAsc().first()
                val localLikedIds = localLikedSongs.map { it.song.id }.toSet()

                // Merge remote liked songs into local Room DB
                val nowUtc = Clock.System.now().toLocalDateTime(TimeZone.UTC)
                val missingLiked =
                    remoteLiked.filter { it.id !in localLikedIds }.map { remote ->
                        SongEntity(
                            id = remote.id,
                            title = remote.title,
                            duration = remote.duration,
                            thumbnailUrl = remote.thumbnailUrl,
                            albumName = remote.albumName,
                            liked = true,
                            likedDate = nowUtc,
                            inLibrary = nowUtc,
                        )
                    }
                if (missingLiked.isNotEmpty()) {
                    dao.upsertSongEntities(missingLiked)
                }

                // Merge remote playlists into local Room DB
                val localPlaylists = dao.allPlaylists().first()
                val localPlaylistIds = localPlaylists.map { it.id }.toSet()
                remotePlaylists.filter { it.id !in localPlaylistIds }.forEach { remotePl ->
                    dao.upsert(PlaylistEntity(id = remotePl.id, name = remotePl.name))
                    remotePl.songIds.forEachIndexed { idx, songId ->
                        runCatching {
                            dao.insert(PlaylistSongMap(playlistId = remotePl.id, songId = songId, position = idx))
                        }
                    }
                }

                // 3. Build merged snapshot & upsert back to Supabase
                val mergedLiked =
                    (
                        localLikedSongs.map {
                            SyncedTrackPayload(
                                id = it.song.id,
                                title = it.song.title,
                                duration = it.song.duration,
                                thumbnailUrl = it.song.thumbnailUrl,
                                albumName = it.song.albumName,
                            )
                        } + remoteLiked
                    ).distinctBy { it.id }

                val refreshedLocalPlaylists = dao.allPlaylists().first()
                val mergedPlaylists =
                    refreshedLocalPlaylists.map { pl ->
                        val songs = runCatching { dao.playlistSongs(pl.id).first().map { it.song.id } }.getOrDefault(emptyList())
                        SyncedPlaylistPayload(id = pl.id, name = pl.name, songIds = songs)
                    }

                val payload =
                    buildJsonObject {
                        put("user_id", userId)
                        put("profile_name", Settings.shared.localProfileName.ifBlank { _state.value.displayName })
                        put("profile_avatar", Settings.shared.localProfileAvatarUri.ifBlank { _state.value.avatarUrl })
                        put("liked_songs_json", json.parseToJsonElement(json.encodeToString(mergedLiked)))
                        put("playlists_json", json.parseToJsonElement(json.encodeToString(mergedPlaylists)))
                    }

                val upsertResp =
                    httpRequest(
                        method = "POST",
                        urlString = "$SUPABASE_URL/rest/v1/luctify_user_sync?on_conflict=user_id",
                        accessToken = accessToken,
                        body = payload.toString(),
                        extraHeaders = mapOf("Prefer" to "resolution=merge-duplicates,return=minimal"),
                    )

                if (upsertResp.first in 200..299) {
                    val syncedMs = System.currentTimeMillis()
                    prefs.edit().putLong("last_synced_ms", syncedMs).apply()
                    _state.value =
                        _state.value.copy(
                            isSyncing = false,
                            lastSyncedAtMs = syncedMs,
                            statusMessage = "Synced ${mergedLiked.size} liked · ${mergedPlaylists.size} playlists",
                        )
                    showToast(appCtx, "Cloud synced (${mergedLiked.size} liked, ${mergedPlaylists.size} playlists)")
                } else {
                    _state.value = _state.value.copy(isSyncing = false, statusMessage = "Upload failed (HTTP ${upsertResp.first})")
                    showToast(appCtx, "Cloud sync upload failed (HTTP ${upsertResp.first})")
                }
            } catch (t: Throwable) {
                Log.e(TAG, "Cloud sync error", t)
                _state.value = _state.value.copy(isSyncing = false, statusMessage = "Sync error")
                showToast(appCtx, "Cloud sync error: ${t.message}")
            }
        }
    }

    fun signOut(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
        _state.value = CloudSyncState()
        Toast.makeText(context, "Signed out of Luctify Cloud Sync", Toast.LENGTH_SHORT).show()
    }

    private fun exchangePkceCode(
        code: String,
        verifier: String,
    ): Pair<String, String>? {
        val body =
            buildJsonObject {
                put("auth_code", code)
                put("code_verifier", verifier)
            }.toString()
        val (status, resp) = httpRequest("POST", "$SUPABASE_URL/auth/v1/token?grant_type=pkce", null, body)
        if (status !in 200..299) {
            Log.w(TAG, "PKCE exchange failed HTTP $status: $resp")
            return null
        }
        val obj = json.parseToJsonElement(resp).jsonObject
        val access = obj["access_token"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val refresh = obj["refresh_token"]?.jsonPrimitive?.contentOrNull.orEmpty()
        return if (access.isNotBlank()) Pair(access, refresh) else null
    }

    private fun refreshAccessToken(refreshToken: String): Pair<String, String>? {
        val body = buildJsonObject { put("refresh_token", refreshToken) }.toString()
        val (status, resp) = httpRequest("POST", "$SUPABASE_URL/auth/v1/token?grant_type=refresh_token", null, body)
        if (status !in 200..299) return null
        val obj = json.parseToJsonElement(resp).jsonObject
        val access = obj["access_token"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val refresh = obj["refresh_token"]?.jsonPrimitive?.contentOrNull.orEmpty()
        return if (access.isNotBlank()) Pair(access, refresh) else null
    }

    private fun fetchUser(accessToken: String): JsonObject? {
        val (status, resp) = httpRequest("GET", "$SUPABASE_URL/auth/v1/user", accessToken)
        if (status !in 200..299) return null
        return runCatching { json.parseToJsonElement(resp).jsonObject }.getOrNull()
    }

    private fun httpRequest(
        method: String,
        urlString: String,
        accessToken: String?,
        body: String? = null,
        extraHeaders: Map<String, String> = emptyMap(),
    ): Pair<Int, String> {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 12_000
            readTimeout = 15_000
            setRequestProperty("apikey", SUPABASE_KEY)
            setRequestProperty("Accept", "application/json")
            if (!accessToken.isNullOrBlank()) {
                setRequestProperty("Authorization", "Bearer $accessToken")
            }
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
            }
            extraHeaders.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        if (body != null) {
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body) }
        }
        val status = conn.responseCode
        val stream = if (status in 200..299) conn.inputStream else conn.errorStream
        val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        conn.disconnect()
        return Pair(status, text)
    }

    private fun generatePkceVerifier(): String {
        val bytes = ByteArray(48)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    private fun sha256Base64Url(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.US_ASCII))
        return Base64.encodeToString(digest, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    private suspend fun showToast(
        context: Context,
        message: String,
    ) {
        withContext(Dispatchers.Main) {
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }
}
