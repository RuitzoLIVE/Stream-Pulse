package com.example.data

import com.example.data.firebase.StreamSnapshotRecord
import com.example.data.local.ChannelProfileEntity
import com.example.data.local.MetricSnapshot
import com.example.data.remote.InstagramApiService
import com.example.data.remote.KickApiService
import com.example.data.remote.NetworkModule
import com.example.data.remote.TwitchApiService
import com.example.data.remote.TwitchAuthService
import com.example.data.remote.YouTubeApiService
import com.example.data.remote.YouTubeChannelItem
import com.example.domain.PlatformType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException

sealed class PlatformSyncOutcome {
    data class Success(val platform: PlatformType, val message: String) : PlatformSyncOutcome()
    data class Error(
        val platform: PlatformType,
        val message: String,
        val isAuthExpired: Boolean = false,
    ) : PlatformSyncOutcome()
    data class Skipped(val platform: PlatformType, val reason: String) : PlatformSyncOutcome()
}

sealed class TwitchDeviceCodeOutcome {
    data class Success(
        val deviceCode: String,
        val userCode: String,
        val verificationUri: String,
        val expiresInSeconds: Int,
        val intervalSeconds: Int,
    ) : TwitchDeviceCodeOutcome()

    data class Unavailable(val reason: String) : TwitchDeviceCodeOutcome()
}

sealed class TwitchDevicePollOutcome {
    data object Pending : TwitchDevicePollOutcome()
    data object SlowDown : TwitchDevicePollOutcome()
    data class Authorized(
        val accessToken: String,
        val refreshToken: String,
    ) : TwitchDevicePollOutcome()
    data object Expired : TwitchDevicePollOutcome()
    data class Error(val message: String) : TwitchDevicePollOutcome()
}

data class YouTubeChannelInfo(
    val id: String,
    val title: String,
    val handle: String,
    val avatarUrl: String,
    val subscribers: Int,
    val totalViews: Long,
    val videoCount: Int,
)

sealed class YouTubeChannelsOutcome {
    data class Success(val channels: List<YouTubeChannelInfo>) : YouTubeChannelsOutcome()
    data class Error(val message: String, val isAuthExpired: Boolean = false) : YouTubeChannelsOutcome()
}

data class YouTubeSyncResult(
    val outcome: PlatformSyncOutcome,
    val videoCount: Int = 0,
    val totalViews: Long = 0L,
    val channelId: String = "",
)

data class InstagramSyncResult(
    val outcome: PlatformSyncOutcome,
    val userId: String = "",
    val mediaCount: Int = 0,
    val followsCount: Int = 0,
    val reach: Long = 0L,
)

class StreamRepository(
    private val metricsStore: StreamMetricsStore,
    private val kickApi: KickApiService = NetworkModule.kickApi,
    private val twitchApi: TwitchApiService = NetworkModule.twitchApi,
    private val twitchAuthApi: TwitchAuthService = NetworkModule.twitchAuthApi,
    private val youTubeApi: YouTubeApiService = NetworkModule.youTubeApi,
    private val instagramApi: InstagramApiService = NetworkModule.instagramApi,
) {
    val isCloudBacked: Boolean get() = metricsStore.isCloudBacked
    val allSnapshots: Flow<List<StreamSnapshotRecord>> = metricsStore.allSnapshots
    val channelProfiles: Flow<List<ChannelProfileEntity>> = metricsStore.channelProfiles

    fun isTwitchOAuthAvailable(): Boolean = NetworkModule.hasTwitchClientId()

    fun isInstagramOAuthAvailable(): Boolean = NetworkModule.hasInstagramAppId()

    fun isInstagramApiConfigured(overrideUserToken: String = ""): Boolean =
        NetworkModule.hasInstagramAccessToken() || overrideUserToken.isNotBlank()

    fun isTwitchApiConfigured(overrideUserToken: String = ""): Boolean =
        NetworkModule.hasTwitchCredentials() ||
            (NetworkModule.hasTwitchClientId() && overrideUserToken.isNotBlank())

    fun sanitizeUsername(platform: PlatformType, rawInput: String): String {
        var value = rawInput.trim()
        if (value.isEmpty()) return ""

        value = value
            .replaceFirst(Regex("^https?://", RegexOption.IGNORE_CASE), "")
            .replaceFirst(Regex("^www\\.", RegexOption.IGNORE_CASE), "")

        when (platform) {
            PlatformType.TWITCH -> {
                value = value.replaceFirst(Regex("^(m\\.)?twitch\\.tv/", RegexOption.IGNORE_CASE), "")
            }
            PlatformType.KICK -> {
                value = value.replaceFirst(Regex("^kick\\.com/", RegexOption.IGNORE_CASE), "")
            }
            PlatformType.YOUTUBE -> {
                value = value.replaceFirst(Regex("^(m\\.)?youtube\\.com/(channel/|c/|@)?", RegexOption.IGNORE_CASE), "")
            }
            PlatformType.INSTAGRAM -> {
                value = value.replaceFirst(Regex("^(m\\.)?instagram\\.com/", RegexOption.IGNORE_CASE), "")
            }
        }

        value = value
            .substringBefore("?")
            .substringBefore("#")
            .trim('/')
            .substringBefore("/")
            .removePrefix("@")
            .trim()
            .lowercase()

        return value
    }

    private fun isValidUsernameFormat(platform: PlatformType, username: String): Boolean {
        return when (platform) {
            PlatformType.TWITCH -> Regex("^[a-z0-9_]{3,25}$").matches(username)
            PlatformType.KICK -> Regex("^[a-z0-9_-]{3,25}$").matches(username)
            PlatformType.YOUTUBE -> username.isNotBlank() && username.length <= 64
            PlatformType.INSTAGRAM -> Regex("^[a-z0-9._]{1,30}$").matches(username)
        }
    }

    private fun parseTwitchErrorMessage(rawErrorBody: String?): String? {
        if (rawErrorBody.isNullOrBlank()) return null
        return try {
            val json = JSONObject(rawErrorBody)
            json.optString("message").takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun requestTwitchDeviceCode(): TwitchDeviceCodeOutcome = withContext(Dispatchers.IO) {
        val clientId = NetworkModule.sanitizedTwitchClientId()
        if (!NetworkModule.hasTwitchClientId()) {
            return@withContext TwitchDeviceCodeOutcome.Unavailable(
                "Falta TWITCH_CLIENT_ID en Secrets de AI Studio."
            )
        }
        try {
            val response = twitchAuthApi.requestDeviceCode(
                clientId = clientId,
                scope = NetworkModule.TWITCH_OAUTH_SCOPE,
            )
            if (!response.isSuccessful) {
                val msg = parseTwitchErrorMessage(response.errorBody()?.string()).orEmpty()
                return@withContext TwitchDeviceCodeOutcome.Unavailable(
                    msg.ifBlank { "Twitch rechazó el flujo de código (${response.code()})." }
                )
            }
            val body = response.body()
                ?: return@withContext TwitchDeviceCodeOutcome.Unavailable("Respuesta vacía de Twitch.")
            TwitchDeviceCodeOutcome.Success(
                deviceCode = body.deviceCode,
                userCode = body.userCode,
                verificationUri = body.verificationUri,
                expiresInSeconds = body.expiresIn.coerceAtLeast(60),
                intervalSeconds = body.interval.coerceAtLeast(3),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            TwitchDeviceCodeOutcome.Unavailable("Sin conexión con Twitch. Revisa tu red.")
        } catch (_: Exception) {
            TwitchDeviceCodeOutcome.Unavailable("No se pudo iniciar el código de Twitch.")
        }
    }

    suspend fun pollTwitchDeviceToken(deviceCode: String): TwitchDevicePollOutcome =
        withContext(Dispatchers.IO) {
            val clientId = NetworkModule.sanitizedTwitchClientId()
            if (clientId.isBlank() || deviceCode.isBlank()) {
                return@withContext TwitchDevicePollOutcome.Error("Datos de autorización inválidos.")
            }
            try {
                val response = twitchAuthApi.pollDeviceToken(
                    clientId = clientId,
                    deviceCode = deviceCode,
                )
                if (response.isSuccessful) {
                    val body = response.body()
                    if (body != null && body.accessToken.isNotBlank()) {
                        return@withContext TwitchDevicePollOutcome.Authorized(
                            accessToken = body.accessToken,
                            refreshToken = body.refreshToken.orEmpty(),
                        )
                    }
                    return@withContext TwitchDevicePollOutcome.Error("Twitch no devolvió un token válido.")
                }
                val rawErr = response.errorBody()?.string()
                val msg = parseTwitchErrorMessage(rawErr).orEmpty().lowercase()
                when {
                    msg.contains("authorization_pending") -> TwitchDevicePollOutcome.Pending
                    msg.contains("slow_down") -> TwitchDevicePollOutcome.SlowDown
                    msg.contains("expired") || msg.contains("invalid device") -> TwitchDevicePollOutcome.Expired
                    msg.contains("access_denied") -> TwitchDevicePollOutcome.Error("Autorización cancelada en Twitch.")
                    else -> TwitchDevicePollOutcome.Error(
                        parseTwitchErrorMessage(rawErr) ?: "Error al verificar autorización (${response.code()})."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: IOException) {
                // Keep polling gracefully on transient network hiccups
                TwitchDevicePollOutcome.Pending
            } catch (_: Exception) {
                TwitchDevicePollOutcome.Error("No se pudo verificar la autorización con Twitch.")
            }
        }

    suspend fun refreshTwitchToken(refreshToken: String): Pair<String, String>? =
        withContext(Dispatchers.IO) {
            val clientId = NetworkModule.sanitizedTwitchClientId()
            val cleanRefresh = refreshToken.trim()
            if (!NetworkModule.hasTwitchClientId() || cleanRefresh.isBlank()) return@withContext null
            try {
                val response = twitchAuthApi.refreshToken(
                    clientId = clientId,
                    refreshToken = cleanRefresh,
                )
                if (!response.isSuccessful) return@withContext null
                val body = response.body() ?: return@withContext null
                if (body.accessToken.isBlank()) return@withContext null
                body.accessToken to (body.refreshToken ?: cleanRefresh)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
        }

    suspend fun saveChannelUsername(platform: PlatformType, rawUsername: String): String {
        val sanitized = sanitizeUsername(platform, rawUsername)
        if (sanitized.isEmpty()) {
            metricsStore.deleteChannel(platform.key)
            return ""
        }
        val existing = metricsStore.getChannel(platform.key)
        val formatError = if (!isValidUsernameFormat(platform, sanitized)) {
            if (platform == PlatformType.TWITCH) {
                "Usuario inválido. Usa solo letras, números o guion bajo (3–25 caracteres)."
            } else {
                "Usuario de Kick inválido. Usa solo letras, números, '-' o '_'."
            }
        } else {
            ""
        }

        val updated = existing?.copy(
            username = sanitized,
            displayName = if (existing.username == sanitized && existing.displayName.isNotBlank()) {
                existing.displayName
            } else {
                sanitized
            },
            lastError = formatError,
        ) ?: ChannelProfileEntity(
            platform = platform.key,
            username = sanitized,
            displayName = sanitized,
            lastError = formatError,
        )
        metricsStore.upsertChannel(updated)
        return sanitized
    }

    suspend fun syncPlatform(
        platform: PlatformType,
        overrideTwitchUserToken: String = "",
    ): PlatformSyncOutcome = withContext(Dispatchers.IO) {
        if (platform == PlatformType.TWITCH && overrideTwitchUserToken.isNotBlank()) {
            return@withContext syncTwitchAuthenticated(overrideTwitchUserToken)
        }
        val profile = metricsStore.getChannel(platform.key)
            ?: return@withContext PlatformSyncOutcome.Skipped(platform, "Canal no configurado")
        if (profile.username.isBlank()) {
            return@withContext PlatformSyncOutcome.Skipped(platform, "Canal vacío")
        }
        if (!isValidUsernameFormat(platform, profile.username)) {
            val err = if (platform == PlatformType.TWITCH) {
                "Usuario de Twitch inválido. Usa solo tu nombre de canal (ej. miusuario)."
            } else {
                "Usuario de Kick inválido. Usa solo tu nombre de canal."
            }
            metricsStore.upsertChannel(profile.copy(lastError = err))
            return@withContext PlatformSyncOutcome.Error(platform, err)
        }

        return@withContext when (platform) {
            PlatformType.KICK -> syncKick(profile)
            PlatformType.TWITCH -> syncTwitch(profile, overrideTwitchUserToken)
            PlatformType.YOUTUBE -> PlatformSyncOutcome.Skipped(
                PlatformType.YOUTUBE,
                "Conecta tu cuenta de Google para sincronizar YouTube.",
            )
            PlatformType.INSTAGRAM -> PlatformSyncOutcome.Skipped(
                PlatformType.INSTAGRAM,
                "Conecta tu cuenta profesional con Instagram Login para sincronizar.",
            )
        }
    }

    suspend fun syncAllConfigured(overrideTwitchUserToken: String = ""): List<PlatformSyncOutcome> {
        return listOf(
            syncPlatform(PlatformType.TWITCH, overrideTwitchUserToken),
            syncPlatform(PlatformType.KICK),
        )
    }

    suspend fun fetchYouTubeChannels(rawAccessToken: String): YouTubeChannelsOutcome =
        withContext(Dispatchers.IO) {
            val cleanToken = rawAccessToken.trim()
            if (cleanToken.isBlank()) {
                return@withContext YouTubeChannelsOutcome.Error(
                    "No se recibió un token válido de Google para YouTube."
                )
            }
            try {
                val response = youTubeApi.getMyChannels("Bearer $cleanToken")
                if (!response.isSuccessful) {
                    val code = response.code()
                    val apiMsg = parseYouTubeErrorMessage(response.errorBody()?.string())
                    val message = when (code) {
                        401 -> "La autorización de YouTube expiró. Vuelve a conectar con Google."
                        403 -> if (apiMsg?.contains("access_denied", ignoreCase = true) == true ||
                            apiMsg?.contains("Permission denied", ignoreCase = true) == true
                        ) {
                            "Acceso denegado a YouTube Data API v3 (403). Habilítala en Google Cloud Console y agrega tu correo como verificador."
                        } else {
                            apiMsg?.let { "YouTube API rechazó la consulta (403): $it" }
                                ?: "Habilita YouTube Data API v3 en Google Cloud Console o revisa la cuota."
                        }
                        else -> "Error al leer canales de YouTube ($code)."
                    }
                    return@withContext YouTubeChannelsOutcome.Error(
                        message = message,
                        isAuthExpired = code == 401,
                    )
                }
                val channels = response.body()?.items.orEmpty().map { it.toChannelInfo() }
                YouTubeChannelsOutcome.Success(channels)
            } catch (e: CancellationException) {
                throw e
            } catch (_: IOException) {
                YouTubeChannelsOutcome.Error("Sin conexión con YouTube. Revisa tu red.")
            } catch (_: Exception) {
                YouTubeChannelsOutcome.Error("No se pudieron cargar los canales de YouTube.")
            }
        }

    suspend fun syncYouTubeChannel(
        rawAccessToken: String,
        channel: YouTubeChannelInfo? = null,
        channelId: String = "",
    ): YouTubeSyncResult = withContext(Dispatchers.IO) {
        val cleanToken = rawAccessToken.trim()
        if (cleanToken.isBlank()) {
            return@withContext YouTubeSyncResult(
                outcome = PlatformSyncOutcome.Error(
                    PlatformType.YOUTUBE,
                    "Conecta Google para sincronizar tu canal de YouTube.",
                    isAuthExpired = true,
                )
            )
        }
        val authHeader = "Bearer $cleanToken"
        try {
            val resolvedChannel = if (channel != null) {
                channel
            } else {
                val targetId = channelId.trim()
                val response = if (targetId.isNotBlank()) {
                    youTubeApi.getChannelById(authHeader, targetId)
                } else {
                    youTubeApi.getMyChannels(authHeader)
                }
                if (!response.isSuccessful) {
                    val code = response.code()
                    val apiMsg = parseYouTubeErrorMessage(response.errorBody()?.string())
                    val err = when (code) {
                        401 -> "La autorización de YouTube expiró. Vuelve a conectar con Google."
                        403 -> if (apiMsg?.contains("access_denied", ignoreCase = true) == true ||
                            apiMsg?.contains("Permission denied", ignoreCase = true) == true
                        ) {
                            "Acceso denegado a YouTube Data API v3 (403). Habilítala en Google Cloud Console y agrega tu correo como verificador."
                        } else {
                            apiMsg?.let { "YouTube API rechazó la consulta (403): $it" }
                                ?: "Habilita YouTube Data API v3 en Google Cloud Console o revisa la cuota."
                        }
                        else -> "Error de YouTube ($code)."
                    }
                    metricsStore.getChannel(PlatformType.YOUTUBE.key)?.let {
                        metricsStore.upsertChannel(it.copy(lastError = err))
                    }
                    return@withContext YouTubeSyncResult(
                        outcome = PlatformSyncOutcome.Error(
                            platform = PlatformType.YOUTUBE,
                            message = err,
                            isAuthExpired = code == 401,
                        )
                    )
                }
                val item = response.body()?.items?.firstOrNull()
                    ?: return@withContext YouTubeSyncResult(
                        outcome = PlatformSyncOutcome.Error(
                            PlatformType.YOUTUBE,
                            "No se encontró el canal de YouTube seleccionado.",
                        )
                    )
                item.toChannelInfo()
            }

            // Optional live concurrent viewer check; gracefully skip on quota/403 errors.
            var isLive = false
            var viewers = 0
            var streamTitle = ""
            try {
                val searchRes = youTubeApi.findActiveLiveVideo(authHeader, resolvedChannel.id)
                val liveVideoId = if (searchRes.isSuccessful) {
                    searchRes.body()?.items?.firstOrNull()?.id?.videoId.orEmpty()
                } else {
                    ""
                }
                if (liveVideoId.isNotBlank()) {
                    val videoRes = youTubeApi.getVideoDetails(authHeader, liveVideoId)
                    val video = if (videoRes.isSuccessful) videoRes.body()?.items?.firstOrNull() else null
                    if (video != null) {
                        isLive = true
                        viewers = video.liveStreamingDetails?.concurrentViewers?.toIntOrNull() ?: 0
                        streamTitle = video.snippet?.title.orEmpty()
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Keep channel stats even if live stream search fails.
            }

            val cleanHandle = resolvedChannel.handle.removePrefix("@").ifBlank { resolvedChannel.id }
            val now = System.currentTimeMillis()
            metricsStore.upsertChannel(
                ChannelProfileEntity(
                    platform = PlatformType.YOUTUBE.key,
                    username = cleanHandle,
                    displayName = resolvedChannel.title,
                    avatarUrl = resolvedChannel.avatarUrl,
                    currentViewers = viewers,
                    followers = resolvedChannel.subscribers,
                    isLive = isLive,
                    streamTitle = streamTitle,
                    category = if (isLive) "YouTube Live" else "",
                    lastSyncedAt = now,
                    lastError = "",
                )
            )
            metricsStore.addSnapshot(
                platform = PlatformType.YOUTUBE,
                channelName = resolvedChannel.title,
                viewers = viewers,
                followers = resolvedChannel.subscribers,
                isLive = isLive,
                streamTitle = streamTitle,
                category = if (isLive) "YouTube Live" else "",
                source = MetricSnapshot.SOURCE_API,
                timestampMs = now,
            )
            YouTubeSyncResult(
                outcome = PlatformSyncOutcome.Success(
                    PlatformType.YOUTUBE,
                    "YouTube conectado: ${resolvedChannel.title}",
                ),
                videoCount = resolvedChannel.videoCount,
                totalViews = resolvedChannel.totalViews,
                channelId = resolvedChannel.id,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            YouTubeSyncResult(
                outcome = PlatformSyncOutcome.Error(
                    PlatformType.YOUTUBE,
                    "Sin conexión con YouTube. Revisa tu red.",
                )
            )
        } catch (_: Exception) {
            YouTubeSyncResult(
                outcome = PlatformSyncOutcome.Error(
                    PlatformType.YOUTUBE,
                    "No se pudieron sincronizar las métricas de YouTube.",
                )
            )
        }
    }

    private fun YouTubeChannelItem.toChannelInfo(): YouTubeChannelInfo {
        val title = snippet?.title?.takeIf { it.isNotBlank() } ?: id
        val handle = snippet?.customUrl?.takeIf { it.isNotBlank() }.orEmpty()
        val avatar = snippet?.thumbnails?.high?.url
            ?: snippet?.thumbnails?.medium?.url
            ?: snippet?.thumbnails?.default?.url
            ?: ""
        val subs = statistics?.subscriberCount?.toLongOrNull()?.coerceAtMost(Int.MAX_VALUE.toLong())?.toInt() ?: 0
        val views = statistics?.viewCount?.toLongOrNull() ?: 0L
        val videos = statistics?.videoCount?.toLongOrNull()?.coerceAtMost(Int.MAX_VALUE.toLong())?.toInt() ?: 0
        return YouTubeChannelInfo(
            id = id,
            title = title,
            handle = handle,
            avatarUrl = avatar,
            subscribers = subs,
            totalViews = views,
            videoCount = videos,
        )
    }

    private fun parseInstagramErrorMessage(rawErrorBody: String?): String? {
        if (rawErrorBody.isNullOrBlank()) return null
        return try {
            val json = JSONObject(rawErrorBody)
            json.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun syncInstagramAuthenticated(rawAccessToken: String): InstagramSyncResult =
        withContext(Dispatchers.IO) {
            val effectiveToken = rawAccessToken.trim()
                .ifBlank { NetworkModule.sanitizedInstagramAccessToken() }
                .replaceFirst(Regex("^bearer\\s+", RegexOption.IGNORE_CASE), "")
                .trim()
            if (effectiveToken.isBlank() || effectiveToken.startsWith("YOUR_", ignoreCase = true)) {
                return@withContext InstagramSyncResult(
                    outcome = PlatformSyncOutcome.Error(
                        platform = PlatformType.INSTAGRAM,
                        message = "Conecta tu cuenta profesional mediante Instagram Login.",
                        isAuthExpired = true,
                    )
                )
            }

            try {
                val meRes = instagramApi.getMe(accessToken = effectiveToken)
                if (!meRes.isSuccessful) {
                    val code = meRes.code()
                    val apiMsg = parseInstagramErrorMessage(meRes.errorBody()?.string())
                    val err = when (code) {
                        400, 401 -> "El token de Instagram expiró o no es válido ($code). Vuelve a conectar con Instagram Login."
                        403 -> apiMsg?.let { "Instagram rechazó la consulta (403): $it" }
                            ?: "Asegúrate de usar una cuenta Creador o Empresa con permiso instagram_business_basic."
                        else -> apiMsg?.let { "Error de Instagram ($code): $it" }
                            ?: "Error de Instagram ($code)."
                    }
                    metricsStore.getChannel(PlatformType.INSTAGRAM.key)?.let {
                        metricsStore.upsertChannel(it.copy(lastError = err))
                    }
                    return@withContext InstagramSyncResult(
                        outcome = PlatformSyncOutcome.Error(
                            platform = PlatformType.INSTAGRAM,
                            message = err,
                            isAuthExpired = code == 400 || code == 401,
                        )
                    )
                }

                val profile = meRes.body()
                    ?: return@withContext InstagramSyncResult(
                        outcome = PlatformSyncOutcome.Error(
                            PlatformType.INSTAGRAM,
                            "Instagram no devolvió datos del perfil.",
                        )
                    )

                val igUserId = profile.userId?.takeIf { it.isNotBlank() } ?: profile.id.orEmpty()
                val username = profile.username?.takeIf { it.isNotBlank() } ?: igUserId.ifBlank { "instagram" }
                val displayName = profile.name?.takeIf { it.isNotBlank() } ?: username
                val followers = (profile.followersCount ?: 0).coerceAtLeast(0)
                val follows = (profile.followsCount ?: 0).coerceAtLeast(0)
                val mediaCount = (profile.mediaCount ?: 0).coerceAtLeast(0)
                val accountTypeLabel = profile.accountType?.lowercase()?.replaceFirstChar { it.uppercase() }.orEmpty()

                // Optional account insights (requires >=100 followers + instagram_business_manage_insights).
                var reach = 0L
                var dailyViews = 0L
                if (igUserId.isNotBlank()) {
                    try {
                        val insightsRes = instagramApi.getAccountInsights(
                            userId = igUserId,
                            accessToken = effectiveToken,
                        )
                        if (insightsRes.isSuccessful) {
                            insightsRes.body()?.data.orEmpty().forEach { item ->
                                val value = item.totalValue?.value ?: 0L
                                when (item.name) {
                                    "reach" -> reach = value.coerceAtLeast(0L)
                                    "views" -> dailyViews = value.coerceAtLeast(0L)
                                }
                            }
                        }
                    } catch (_: Exception) {
                        // Gracefully skip if account has <100 followers or lacks insights permission.
                    }
                }

                // Optional active live_media check.
                var isLive = false
                var liveCaption = ""
                if (igUserId.isNotBlank()) {
                    try {
                        val liveRes = instagramApi.getLiveMedia(
                            userId = igUserId,
                            accessToken = effectiveToken,
                        )
                        val active = if (liveRes.isSuccessful) liveRes.body()?.data?.firstOrNull() else null
                        if (active != null) {
                            isLive = true
                            liveCaption = active.caption.orEmpty().take(120)
                        }
                    } catch (_: Exception) {
                        // Ignore gracefully if live_media is unavailable for this account.
                    }
                }

                val existing = metricsStore.getChannel(PlatformType.INSTAGRAM.key)
                val now = System.currentTimeMillis()
                val titleSummary = liveCaption.ifBlank {
                    buildString {
                        if (accountTypeLabel.isNotBlank()) append("Cuenta $accountTypeLabel")
                        if (dailyViews > 0L) {
                            if (isNotEmpty()) append(" · ")
                            append("$dailyViews vistas/día")
                        }
                    }
                }

                metricsStore.upsertChannel(
                    (existing ?: ChannelProfileEntity(
                        platform = PlatformType.INSTAGRAM.key,
                        username = username.lowercase(),
                    )).copy(
                        username = username.lowercase(),
                        displayName = displayName,
                        avatarUrl = profile.profilePictureUrl.orEmpty(),
                        currentViewers = if (isLive) (existing?.currentViewers ?: 0) else 0,
                        followers = followers,
                        isLive = isLive,
                        streamTitle = titleSummary,
                        category = accountTypeLabel.ifBlank { "Instagram" },
                        lastSyncedAt = now,
                        lastError = "",
                    )
                )
                metricsStore.addSnapshot(
                    platform = PlatformType.INSTAGRAM,
                    channelName = displayName,
                    viewers = if (isLive) (existing?.currentViewers ?: 0) else 0,
                    followers = followers,
                    isLive = isLive,
                    streamTitle = titleSummary,
                    category = accountTypeLabel.ifBlank { "Instagram" },
                    source = MetricSnapshot.SOURCE_API,
                    timestampMs = now,
                )

                InstagramSyncResult(
                    outcome = PlatformSyncOutcome.Success(
                        PlatformType.INSTAGRAM,
                        "Instagram conectado: @$username",
                    ),
                    userId = igUserId,
                    mediaCount = mediaCount,
                    followsCount = follows,
                    reach = reach,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: IOException) {
                InstagramSyncResult(
                    outcome = PlatformSyncOutcome.Error(
                        PlatformType.INSTAGRAM,
                        "Sin conexión con Instagram. Revisa tu red.",
                    )
                )
            } catch (_: Exception) {
                InstagramSyncResult(
                    outcome = PlatformSyncOutcome.Error(
                        PlatformType.INSTAGRAM,
                        "No se pudieron leer las métricas de Instagram.",
                    )
                )
            }
        }

    private fun parseYouTubeErrorMessage(rawErrorBody: String?): String? {
        if (rawErrorBody.isNullOrBlank()) return null
        return try {
            val root = JSONObject(rawErrorBody)
            root.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun syncTwitchAuthenticated(rawUserToken: String): PlatformSyncOutcome =
        withContext(Dispatchers.IO) {
            val clientId = NetworkModule.sanitizedTwitchClientId()
            val cleanToken = rawUserToken
                .trim()
                .replaceFirst(Regex("^bearer\\s+", RegexOption.IGNORE_CASE), "")
                .trim()

            if (!NetworkModule.hasTwitchClientId()) {
                return@withContext PlatformSyncOutcome.Error(
                    PlatformType.TWITCH,
                    "Falta TWITCH_CLIENT_ID en Secrets de AI Studio.",
                )
            }
            if (cleanToken.isBlank()) {
                return@withContext PlatformSyncOutcome.Error(
                    PlatformType.TWITCH,
                    "No se recibió un token de sesión válido de Twitch.",
                )
            }

            val authHeader = "Bearer $cleanToken"
            return@withContext try {
                val userResponse = twitchApi.getAuthenticatedUser(clientId, authHeader)
                if (!userResponse.isSuccessful) {
                    val apiMsg = parseTwitchErrorMessage(userResponse.errorBody()?.string())
                    val err = when (userResponse.code()) {
                        401 -> "La sesión de Twitch expiró. Vuelve a iniciar sesión."
                        else -> "Error al leer tu cuenta de Twitch (${userResponse.code()})${apiMsg?.let { ": $it" } ?: "."}"
                    }
                    metricsStore.getChannel(PlatformType.TWITCH.key)?.let {
                        metricsStore.upsertChannel(it.copy(lastError = err))
                    }
                    return@withContext PlatformSyncOutcome.Error(
                        platform = PlatformType.TWITCH,
                        message = err,
                        isAuthExpired = userResponse.code() == 401,
                    )
                }

                val user = userResponse.body()?.data?.firstOrNull()
                    ?: return@withContext PlatformSyncOutcome.Error(
                        PlatformType.TWITCH,
                        "No se encontró la cuenta de Twitch autenticada.",
                    )

                val existing = metricsStore.getChannel(PlatformType.TWITCH.key)
                val streamResponse = twitchApi.getStreamsByUserId(clientId, authHeader, user.id)
                val stream = if (streamResponse.isSuccessful) {
                    streamResponse.body()?.data?.firstOrNull()
                } else {
                    null
                }
                val followersResponse = twitchApi.getChannelFollowers(clientId, authHeader, user.id)
                val followers = if (followersResponse.isSuccessful) {
                    followersResponse.body()?.total ?: (existing?.followers ?: 0)
                } else {
                    existing?.followers ?: 0
                }

                val isLive = stream != null && stream.type == "live"
                val viewers = if (isLive) stream.viewerCount else 0
                val title = stream?.title.orEmpty()
                val category = stream?.gameName.orEmpty()
                val now = System.currentTimeMillis()

                metricsStore.upsertChannel(
                    ChannelProfileEntity(
                        platform = PlatformType.TWITCH.key,
                        username = user.login,
                        displayName = user.displayName,
                        avatarUrl = user.profileImageUrl.orEmpty(),
                        currentViewers = viewers,
                        followers = followers,
                        isLive = isLive,
                        streamTitle = title,
                        category = category,
                        lastSyncedAt = now,
                        lastError = "",
                    )
                )
                metricsStore.addSnapshot(
                    platform = PlatformType.TWITCH,
                    channelName = user.displayName,
                    viewers = viewers,
                    followers = followers,
                    isLive = isLive,
                    streamTitle = title,
                    category = category,
                    source = MetricSnapshot.SOURCE_API,
                    timestampMs = now,
                )
                PlatformSyncOutcome.Success(
                    PlatformType.TWITCH,
                    "Twitch conectado: @${user.displayName}",
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: IOException) {
                PlatformSyncOutcome.Error(PlatformType.TWITCH, "Sin conexión con Twitch. Revisa tu red.")
            } catch (_: Exception) {
                PlatformSyncOutcome.Error(PlatformType.TWITCH, "No se pudo importar tu cuenta de Twitch.")
            }
        }

    private suspend fun syncKick(existing: ChannelProfileEntity): PlatformSyncOutcome {
        return try {
            val response = kickApi.getChannel(existing.username)
            if (!response.isSuccessful) {
                val err = when (response.code()) {
                    404 -> "Canal de Kick '@${existing.username}' no encontrado."
                    403 -> "Kick bloqueó temporalmente la solicitud (403)."
                    429 -> "Límite de consultas de Kick alcanzado. Intenta más tarde."
                    else -> "Error de Kick (${response.code()})."
                }
                metricsStore.upsertChannel(existing.copy(lastError = err))
                return PlatformSyncOutcome.Error(PlatformType.KICK, err)
            }
            val body = response.body()
            if (body == null) {
                val err = "Respuesta vacía desde Kick."
                metricsStore.upsertChannel(existing.copy(lastError = err))
                return PlatformSyncOutcome.Error(PlatformType.KICK, err)
            }

            val isLive = body.livestream?.isLive == true || (body.livestream?.viewerCount ?: 0) > 0
            val viewers = if (isLive) (body.livestream?.viewerCount ?: 0) else 0
            val followers = body.followersCount ?: existing.followers
            val displayName = body.user?.username ?: body.slug ?: existing.username
            val avatarUrl = body.user?.profilePic ?: existing.avatarUrl
            val title = body.livestream?.sessionTitle.orEmpty()
            val category = body.livestream?.categories?.firstOrNull()?.name.orEmpty()
            val now = System.currentTimeMillis()

            metricsStore.upsertChannel(
                existing.copy(
                    displayName = displayName,
                    avatarUrl = avatarUrl,
                    currentViewers = viewers,
                    followers = followers,
                    isLive = isLive,
                    streamTitle = title,
                    category = category,
                    lastSyncedAt = now,
                    lastError = "",
                )
            )
            metricsStore.addSnapshot(
                platform = PlatformType.KICK,
                channelName = displayName,
                viewers = viewers,
                followers = followers,
                isLive = isLive,
                streamTitle = title,
                category = category,
                source = MetricSnapshot.SOURCE_API,
                timestampMs = now,
            )
            PlatformSyncOutcome.Success(PlatformType.KICK, "Kick actualizado")
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            val err = "Sin conexión con Kick. Revisa tu red."
            metricsStore.upsertChannel(existing.copy(lastError = err))
            PlatformSyncOutcome.Error(PlatformType.KICK, err)
        } catch (_: Exception) {
            val err = "No se pudo leer los datos de Kick."
            metricsStore.upsertChannel(existing.copy(lastError = err))
            PlatformSyncOutcome.Error(PlatformType.KICK, err)
        }
    }

    private suspend fun syncTwitch(
        existing: ChannelProfileEntity,
        overrideUserToken: String = "",
    ): PlatformSyncOutcome {
        val effectiveToken = overrideUserToken.trim().ifBlank { NetworkModule.sanitizedTwitchAccessToken() }
        if (!NetworkModule.hasTwitchClientId() || effectiveToken.isBlank() || effectiveToken.startsWith("YOUR_", ignoreCase = true)) {
            val err = "Canal @${existing.username} guardado. Inicia sesión con Twitch o configura Secrets para sincronizar en vivo."
            metricsStore.upsertChannel(existing.copy(lastError = err))
            return PlatformSyncOutcome.Error(PlatformType.TWITCH, err)
        }

        val clientId = NetworkModule.sanitizedTwitchClientId()
        val authHeader = "Bearer ${effectiveToken.replaceFirst(Regex("^bearer\\s+", RegexOption.IGNORE_CASE), "").trim()}"

        return try {
            val userResponse = twitchApi.getUsers(clientId, authHeader, existing.username)
            if (!userResponse.isSuccessful) {
                val apiMsg = parseTwitchErrorMessage(userResponse.errorBody()?.string())
                val err = when (userResponse.code()) {
                    400 -> "Solicitud inválida de Twitch: ${apiMsg ?: "revisa el nombre de usuario."}."
                    401 -> if (overrideUserToken.isNotBlank()) {
                        "La sesión de Twitch expiró (401). Vuelve a iniciar sesión con Twitch."
                    } else {
                        "El token global de Twitch expiró (401). Usa «Iniciar sesión con Twitch» para sincronizar con tu cuenta."
                    }
                    403 -> "Acceso denegado por Twitch (403)${apiMsg?.let { ": $it" } ?: "."}"
                    429 -> "Límite de consultas de Twitch alcanzado."
                    else -> "Error de Twitch (${userResponse.code()})${apiMsg?.let { ": $it" } ?: "."}"
                }
                metricsStore.upsertChannel(existing.copy(lastError = err))
                return PlatformSyncOutcome.Error(
                    platform = PlatformType.TWITCH,
                    message = err,
                    isAuthExpired = userResponse.code() == 401 && overrideUserToken.isNotBlank(),
                )
            }

            val user = userResponse.body()?.data?.firstOrNull()
            if (user == null) {
                val err = "Usuario de Twitch '@${existing.username}' no encontrado."
                metricsStore.upsertChannel(existing.copy(lastError = err))
                return PlatformSyncOutcome.Error(PlatformType.TWITCH, err)
            }

            val streamResponse = twitchApi.getStreams(clientId, authHeader, user.login)
            val stream = if (streamResponse.isSuccessful) {
                streamResponse.body()?.data?.firstOrNull()
            } else {
                null
            }
            val streamWarning = if (!streamResponse.isSuccessful) {
                "No se pudo leer el estado en vivo (${streamResponse.code()})."
            } else {
                ""
            }

            val followersResponse = twitchApi.getChannelFollowers(clientId, authHeader, user.id)
            val followers = if (followersResponse.isSuccessful) {
                followersResponse.body()?.total ?: existing.followers
            } else {
                existing.followers
            }
            val followersWarning = when {
                followersResponse.isSuccessful -> ""
                followersResponse.code() == 401 -> "Seguidores requieren un User Access Token válido (401)."
                else -> "No se pudo actualizar seguidores (${followersResponse.code()})."
            }

            val isLive = if (streamResponse.isSuccessful) {
                stream != null && stream.type == "live"
            } else {
                existing.isLive
            }
            val viewers = if (streamResponse.isSuccessful) {
                if (isLive) stream?.viewerCount ?: 0 else 0
            } else {
                existing.currentViewers
            }
            val title = if (streamResponse.isSuccessful) stream?.title.orEmpty() else existing.streamTitle
            val category = if (streamResponse.isSuccessful) stream?.gameName.orEmpty() else existing.category
            val now = System.currentTimeMillis()
            val combinedWarning = listOf(streamWarning, followersWarning)
                .filter { it.isNotBlank() }
                .joinToString(" ")

            metricsStore.upsertChannel(
                existing.copy(
                    displayName = user.displayName,
                    avatarUrl = user.profileImageUrl.orEmpty(),
                    currentViewers = viewers,
                    followers = followers,
                    isLive = isLive,
                    streamTitle = title,
                    category = category,
                    lastSyncedAt = now,
                    lastError = combinedWarning,
                )
            )
            metricsStore.addSnapshot(
                platform = PlatformType.TWITCH,
                channelName = user.displayName,
                viewers = viewers,
                followers = followers,
                isLive = isLive,
                streamTitle = title,
                category = category,
                source = MetricSnapshot.SOURCE_API,
                timestampMs = now,
            )
            if (combinedWarning.isNotBlank()) {
                PlatformSyncOutcome.Success(PlatformType.TWITCH, "Twitch actualizado · $combinedWarning")
            } else {
                PlatformSyncOutcome.Success(PlatformType.TWITCH, "Twitch actualizado")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            val err = "Sin conexión con Twitch. Revisa tu red."
            metricsStore.upsertChannel(existing.copy(lastError = err))
            PlatformSyncOutcome.Error(PlatformType.TWITCH, err)
        } catch (_: Exception) {
            val err = "No se pudo leer los datos de Twitch."
            metricsStore.upsertChannel(existing.copy(lastError = err))
            PlatformSyncOutcome.Error(PlatformType.TWITCH, err)
        }
    }

    suspend fun recordManualSnapshot(
        platform: PlatformType,
        viewers: Int,
        followers: Int,
        streamTitle: String,
    ): Result<String> {
        val now = System.currentTimeMillis()
        val existing = metricsStore.getChannel(platform.key)
        val channelName = existing?.displayName?.ifBlank { existing.username }
            ?: platform.displayName

        metricsStore.upsertChannel(
            (existing ?: ChannelProfileEntity(platform = platform.key, username = channelName.lowercase()))
                .copy(
                    displayName = channelName,
                    currentViewers = viewers,
                    followers = followers,
                    isLive = viewers > 0,
                    streamTitle = streamTitle.ifBlank { existing?.streamTitle.orEmpty() },
                    lastSyncedAt = now,
                    lastError = "",
                )
        )
        return metricsStore.addSnapshot(
            platform = platform,
            channelName = channelName,
            viewers = viewers,
            followers = followers,
            isLive = viewers > 0,
            streamTitle = streamTitle.trim(),
            category = "",
            source = MetricSnapshot.SOURCE_MANUAL,
            timestampMs = now,
        )
    }

    suspend fun deleteSnapshot(id: String): Result<Unit> =
        metricsStore.deleteSnapshot(id)

    suspend fun clearHistory(): Result<Unit> =
        metricsStore.clearAllSnapshots()
}
