package com.example.ui

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PlatformSyncOutcome
import com.example.data.StreamRepository
import com.example.data.TwitchDeviceCodeOutcome
import com.example.data.TwitchDevicePollOutcome
import com.example.data.YouTubeChannelInfo
import com.example.data.YouTubeChannelsOutcome
import com.example.data.firebase.OperationType
import com.example.data.firebase.StreamSnapshotRecord
import com.example.data.firebase.handleFirestoreError
import com.example.data.local.ChannelProfileEntity
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.remote.NetworkModule
import com.example.domain.HistoryRange
import com.example.domain.MetricsCalculator
import com.example.domain.PlatformFilter
import com.example.domain.PlatformType
import com.example.domain.UnifiedMetricsSummary
import com.example.ui.theme.ThemeMode
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class TwitchOAuthRequest(
    val authUrl: String,
    val expectedState: String,
)

data class TwitchDeviceAuthState(
    val deviceCode: String,
    val userCode: String,
    val verificationUri: String,
    val intervalSeconds: Int,
    val expiresAtMs: Long,
)

data class StreamPulseUiState(
    val isLoaded: Boolean = false,
    val hasCompletedOnboarding: Boolean = false,
    val showOnboardingOverlay: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val selectedFilter: PlatformFilter = PlatformFilter.ALL,
    val selectedRange: HistoryRange = HistoryRange.LAST_30,
    val accountDisplayName: String = "",
    val accountEmail: String = "",
    val accountPhotoUrl: String = "",
    val isCloudSyncActive: Boolean = false,
    val profiles: List<ChannelProfileEntity> = emptyList(),
    val allSnapshots: List<StreamSnapshotRecord> = emptyList(),
    val filteredSnapshots: List<StreamSnapshotRecord> = emptyList(),
    val summary: UnifiedMetricsSummary = UnifiedMetricsSummary(),
    val syncingPlatforms: Set<PlatformType> = emptySet(),
    val isTwitchApiReady: Boolean = false,
    val isTwitchOAuthAvailable: Boolean = false,
    val isTwitchOAuthConnected: Boolean = false,
    val isYouTubeConnected: Boolean = false,
    val youtubeChannelId: String = "",
    val youtubeVideoCount: Int = 0,
    val youtubeTotalViews: Long = 0L,
    val youtubeChannels: List<YouTubeChannelInfo> = emptyList(),
    val showYouTubeChannelPicker: Boolean = false,
    val isInstagramOAuthAvailable: Boolean = false,
    val isInstagramConnected: Boolean = false,
    val instagramMediaCount: Int = 0,
    val instagramFollowsCount: Int = 0,
    val instagramReach: Long = 0L,
    val showInstagramConnectDialog: Boolean = false,
    val pendingInstagramAuthUrl: String? = null,
    val activeTwitchOAuth: TwitchOAuthRequest? = null,
    val activeDeviceAuth: TwitchDeviceAuthState? = null,
    val showTwitchRedirectPasteDialog: Boolean = false,
    val showRecordDialog: Boolean = false,
    val recordDialogInitialPlatform: PlatformType = PlatformType.TWITCH,
) {
    val isSyncing: Boolean get() = syncingPlatforms.isNotEmpty()

    val shouldShowOnboarding: Boolean
        get() = isLoaded && (!hasCompletedOnboarding || showOnboardingOverlay)

    val twitchProfile: ChannelProfileEntity?
        get() = profiles.firstOrNull { it.platform == PlatformType.TWITCH.key }

    val kickProfile: ChannelProfileEntity?
        get() = profiles.firstOrNull { it.platform == PlatformType.KICK.key }

    val youtubeProfile: ChannelProfileEntity?
        get() = profiles.firstOrNull { it.platform == PlatformType.YOUTUBE.key }

    val instagramProfile: ChannelProfileEntity?
        get() = profiles.firstOrNull { it.platform == PlatformType.INSTAGRAM.key }

    val hasAnyChannelConfigured: Boolean
        get() = profiles.any { it.username.isNotBlank() }

    val hasAnyData: Boolean
        get() = hasAnyChannelConfigured || allSnapshots.isNotEmpty()
}

private data class TwitchAuthUiTransient(
    val activeTwitchOAuth: TwitchOAuthRequest? = null,
    val activeDeviceAuth: TwitchDeviceAuthState? = null,
    val showRedirectPasteDialog: Boolean = false,
)

private data class YouTubeUiTransient(
    val channels: List<YouTubeChannelInfo> = emptyList(),
    val showPicker: Boolean = false,
)

private data class InstagramUiTransient(
    val showConnectDialog: Boolean = false,
    val pendingAuthUrl: String? = null,
)

private data class TransientUiState(
    val syncingPlatforms: Set<PlatformType> = emptySet(),
    val showRecordDialog: Boolean = false,
    val recordDialogPlatform: PlatformType = PlatformType.TWITCH,
    val twitchAuth: TwitchAuthUiTransient = TwitchAuthUiTransient(),
    val youtube: YouTubeUiTransient = YouTubeUiTransient(),
    val instagram: InstagramUiTransient = InstagramUiTransient(),
    val showOnboardingOverlay: Boolean = false,
)

class StreamPulseViewModel(
    private val repository: StreamRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val currentUserId: String,
    private val accountDisplayName: String,
    private val accountEmail: String,
    private val accountPhotoUrl: String,
) : ViewModel() {

    private val syncingPlatforms = MutableStateFlow<Set<PlatformType>>(emptySet())
    private val showRecordDialog = MutableStateFlow(false)
    private val recordDialogPlatform = MutableStateFlow(PlatformType.TWITCH)
    private val activeTwitchOAuth = MutableStateFlow<TwitchOAuthRequest?>(null)
    private val activeDeviceAuth = MutableStateFlow<TwitchDeviceAuthState?>(null)
    private val showTwitchRedirectPasteDialog = MutableStateFlow(false)
    private val showOnboardingOverlay = MutableStateFlow(false)
    private val youtubeChannels = MutableStateFlow<List<YouTubeChannelInfo>>(emptyList())
    private val showYouTubeChannelPicker = MutableStateFlow(false)
    private val showInstagramConnectDialog = MutableStateFlow(false)
    private val pendingInstagramAuthUrl = MutableStateFlow<String?>(null)
    private var devicePollingJob: Job? = null
    private var lastImplicitOAuthState: String = ""

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val profilesFlow = repository.channelProfiles
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            if (rootError is Exception) {
                handleFirestoreError(rootError, OperationType.LIST, "users/$currentUserId/channels")
            } else {
                Log.w(TAG, "Error observing channels", rootError)
            }
            _events.tryEmit("No se pudieron cargar tus canales en la nube.")
            emit(emptyList())
        }

    private val snapshotsFlow = repository.allSnapshots
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            if (rootError is Exception) {
                handleFirestoreError(rootError, OperationType.LIST, "users/$currentUserId/snapshots")
            } else {
                Log.w(TAG, "Error observing snapshots", rootError)
            }
            _events.tryEmit("No se pudo sincronizar tu historial en la nube.")
            emit(emptyList())
        }

    private val twitchAuthTransientFlow = combine(
        activeTwitchOAuth,
        activeDeviceAuth,
        showTwitchRedirectPasteDialog,
    ) { oauthReq, deviceAuth, showPaste ->
        TwitchAuthUiTransient(
            activeTwitchOAuth = oauthReq,
            activeDeviceAuth = deviceAuth,
            showRedirectPasteDialog = showPaste,
        )
    }

    private val youtubeTransientFlow = combine(
        youtubeChannels,
        showYouTubeChannelPicker,
    ) { channels, showPicker ->
        YouTubeUiTransient(channels = channels, showPicker = showPicker)
    }

    private val instagramTransientFlow = combine(
        showInstagramConnectDialog,
        pendingInstagramAuthUrl,
    ) { showDialog, authUrl ->
        InstagramUiTransient(showConnectDialog = showDialog, pendingAuthUrl = authUrl)
    }

    private val dialogAndOverlayFlow = combine(
        showRecordDialog,
        recordDialogPlatform,
        showOnboardingOverlay,
        youtubeTransientFlow,
        instagramTransientFlow,
    ) { showDialog, dialogPlatform, onboardingOverlay, yt, ig ->
        DialogOverlayBundle(showDialog, dialogPlatform, onboardingOverlay, yt, ig)
    }

    private val transientFlow = combine(
        syncingPlatforms,
        twitchAuthTransientFlow,
        dialogAndOverlayFlow,
    ) { syncs, twitchAuth, bundle ->
        TransientUiState(
            syncingPlatforms = syncs,
            showRecordDialog = bundle.showRecordDialog,
            recordDialogPlatform = bundle.recordDialogPlatform,
            twitchAuth = twitchAuth,
            youtube = bundle.youtube,
            instagram = bundle.instagram,
            showOnboardingOverlay = bundle.showOnboardingOverlay,
        )
    }

    val uiState: StateFlow<StreamPulseUiState> = combine(
        preferencesRepository.preferencesFlow,
        profilesFlow,
        snapshotsFlow,
        transientFlow,
    ) { prefs, profiles, snapshots, transient ->
        val platformFiltered = when (prefs.defaultFilter) {
            PlatformFilter.ALL -> snapshots
            PlatformFilter.TWITCH -> snapshots.filter { it.platform == PlatformType.TWITCH.key }
            PlatformFilter.KICK -> snapshots.filter { it.platform == PlatformType.KICK.key }
            PlatformFilter.YOUTUBE -> snapshots.filter { it.platform == PlatformType.YOUTUBE.key }
            PlatformFilter.INSTAGRAM -> snapshots.filter { it.platform == PlatformType.INSTAGRAM.key }
        }
        val ranged = prefs.defaultRange.limit?.let { platformFiltered.take(it) } ?: platformFiltered

        val summary = MetricsCalculator.compute(
            profiles = profiles,
            allSnapshots = snapshots,
            filter = prefs.defaultFilter,
            range = prefs.defaultRange,
        )

        StreamPulseUiState(
            isLoaded = true,
            hasCompletedOnboarding = prefs.hasCompletedOnboarding,
            showOnboardingOverlay = transient.showOnboardingOverlay,
            themeMode = prefs.themeMode,
            selectedFilter = prefs.defaultFilter,
            selectedRange = prefs.defaultRange,
            accountDisplayName = accountDisplayName,
            accountEmail = accountEmail,
            accountPhotoUrl = accountPhotoUrl,
            isCloudSyncActive = repository.isCloudBacked,
            profiles = profiles,
            allSnapshots = snapshots,
            filteredSnapshots = ranged,
            summary = summary,
            syncingPlatforms = transient.syncingPlatforms,
            isTwitchApiReady = repository.isTwitchApiConfigured(prefs.twitchOAuthToken),
            isTwitchOAuthAvailable = repository.isTwitchOAuthAvailable(),
            isTwitchOAuthConnected = prefs.twitchOAuthToken.isNotBlank(),
            isYouTubeConnected = prefs.youtubeAccessToken.isNotBlank() ||
                profiles.any { it.platform == PlatformType.YOUTUBE.key && it.username.isNotBlank() },
            youtubeChannelId = prefs.youtubeChannelId,
            youtubeVideoCount = prefs.youtubeVideoCount,
            youtubeTotalViews = prefs.youtubeTotalViews,
            youtubeChannels = transient.youtube.channels,
            showYouTubeChannelPicker = transient.youtube.showPicker,
            isInstagramOAuthAvailable = repository.isInstagramOAuthAvailable(),
            isInstagramConnected = repository.isInstagramApiConfigured(prefs.instagramAccessToken) ||
                profiles.any { it.platform == PlatformType.INSTAGRAM.key && it.username.isNotBlank() },
            instagramMediaCount = prefs.instagramMediaCount,
            instagramFollowsCount = prefs.instagramFollowsCount,
            instagramReach = prefs.instagramReach,
            showInstagramConnectDialog = transient.instagram.showConnectDialog,
            pendingInstagramAuthUrl = transient.instagram.pendingAuthUrl,
            activeTwitchOAuth = transient.twitchAuth.activeTwitchOAuth,
            activeDeviceAuth = transient.twitchAuth.activeDeviceAuth,
            showTwitchRedirectPasteDialog = transient.twitchAuth.showRedirectPasteDialog,
            showRecordDialog = transient.showRecordDialog,
            recordDialogInitialPlatform = transient.recordDialogPlatform,
        )
    }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = StreamPulseUiState(
            isLoaded = false,
            accountDisplayName = accountDisplayName,
            accountEmail = accountEmail,
            accountPhotoUrl = accountPhotoUrl,
            isCloudSyncActive = repository.isCloudBacked,
            isTwitchApiReady = repository.isTwitchApiConfigured(),
            isTwitchOAuthAvailable = repository.isTwitchOAuthAvailable(),
            isInstagramOAuthAvailable = repository.isInstagramOAuthAvailable(),
        ),
    )

    fun selectFilter(filter: PlatformFilter) {
        viewModelScope.launch {
            preferencesRepository.setDefaultFilter(filter)
        }
    }

    fun selectRange(range: HistoryRange) {
        viewModelScope.launch {
            preferencesRepository.setDefaultRange(range)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            showOnboardingOverlay.value = false
            preferencesRepository.setOnboardingCompleted(true)
        }
    }

    fun reopenOnboarding() {
        showOnboardingOverlay.value = true
    }

    fun startTwitchOAuthLogin() {
        if (!repository.isTwitchOAuthAvailable()) {
            _events.tryEmit("Configura TWITCH_CLIENT_ID en Secrets de AI Studio para iniciar sesión con Twitch.")
            return
        }
        devicePollingJob?.cancel()
        viewModelScope.launch {
            syncingPlatforms.value = syncingPlatforms.value + PlatformType.TWITCH
            try {
                when (val outcome = repository.requestTwitchDeviceCode()) {
                    is TwitchDeviceCodeOutcome.Success -> {
                        val state = TwitchDeviceAuthState(
                            deviceCode = outcome.deviceCode,
                            userCode = outcome.userCode,
                            verificationUri = outcome.verificationUri,
                            intervalSeconds = outcome.intervalSeconds,
                            expiresAtMs = System.currentTimeMillis() + outcome.expiresInSeconds * 1000L,
                        )
                        activeDeviceAuth.value = state
                        showTwitchRedirectPasteDialog.value = false
                        activeTwitchOAuth.value = TwitchOAuthRequest(
                            authUrl = outcome.verificationUri,
                            expectedState = "",
                        )
                        startDevicePolling(state)
                    }
                    is TwitchDeviceCodeOutcome.Unavailable -> {
                        // Graceful fallback for Confidential Twitch apps: open Chrome Implicit Grant
                        // AND offer 1-tap paste of the redirect URL if Chrome lands on 404.
                        val stateToken = UUID.randomUUID().toString()
                        lastImplicitOAuthState = stateToken
                        preferencesRepository.savePendingOAuthState(stateToken)
                        activeDeviceAuth.value = null
                        showTwitchRedirectPasteDialog.value = true
                        activeTwitchOAuth.value = TwitchOAuthRequest(
                            authUrl = NetworkModule.buildTwitchOAuthUrl(stateToken),
                            expectedState = stateToken,
                        )
                    }
                }
            } finally {
                syncingPlatforms.value = syncingPlatforms.value - PlatformType.TWITCH
            }
        }
    }

    private fun startDevicePolling(state: TwitchDeviceAuthState) {
        devicePollingJob?.cancel()
        devicePollingJob = viewModelScope.launch {
            var currentIntervalMs = state.intervalSeconds.coerceAtLeast(3) * 1000L
            while (System.currentTimeMillis() < state.expiresAtMs) {
                delay(currentIntervalMs)
                when (val poll = repository.pollTwitchDeviceToken(state.deviceCode)) {
                    is TwitchDevicePollOutcome.Pending -> Unit
                    is TwitchDevicePollOutcome.SlowDown -> {
                        currentIntervalMs += 5000L
                    }
                    is TwitchDevicePollOutcome.Authorized -> {
                        activeDeviceAuth.value = null
                        syncingPlatforms.value = syncingPlatforms.value + PlatformType.TWITCH
                        try {
                            preferencesRepository.saveTwitchOAuthToken(
                                token = poll.accessToken,
                                refreshToken = poll.refreshToken,
                            )
                            val result = repository.syncTwitchAuthenticated(poll.accessToken)
                            emitSyncOutcome(result)
                        } finally {
                            syncingPlatforms.value = syncingPlatforms.value - PlatformType.TWITCH
                        }
                        return@launch
                    }
                    is TwitchDevicePollOutcome.Expired -> {
                        activeDeviceAuth.value = null
                        _events.tryEmit("El código de Twitch expiró. Intenta nuevamente.")
                        return@launch
                    }
                    is TwitchDevicePollOutcome.Error -> {
                        activeDeviceAuth.value = null
                        _events.tryEmit(poll.message)
                        return@launch
                    }
                }
            }
            activeDeviceAuth.value = null
            _events.tryEmit("El código de Twitch expiró. Intenta nuevamente.")
        }
    }

    fun reopenDeviceVerificationInChrome() {
        val current = activeDeviceAuth.value ?: return
        activeTwitchOAuth.value = TwitchOAuthRequest(
            authUrl = current.verificationUri,
            expectedState = "",
        )
    }

    fun reopenImplicitTwitchInChrome() {
        viewModelScope.launch {
            val stateToken = lastImplicitOAuthState.ifBlank {
                UUID.randomUUID().toString().also {
                    lastImplicitOAuthState = it
                    preferencesRepository.savePendingOAuthState(it)
                }
            }
            activeTwitchOAuth.value = TwitchOAuthRequest(
                authUrl = NetworkModule.buildTwitchOAuthUrl(stateToken),
                expectedState = stateToken,
            )
        }
    }

    fun notifyDeviceCodeCopied() {
        _events.tryEmit("Código copiado al portapapeles.")
    }

    fun dismissDeviceAuth() {
        devicePollingJob?.cancel()
        devicePollingJob = null
        activeDeviceAuth.value = null
    }

    fun dismissTwitchRedirectPasteDialog() {
        showTwitchRedirectPasteDialog.value = false
    }

    fun markTwitchOAuthLaunched() {
        activeTwitchOAuth.value = null
    }

    fun submitPastedTwitchRedirect(rawInput: String) {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) {
            _events.tryEmit("Pega el enlace de regreso de Chrome.")
            return
        }
        val params = when {
            trimmed.contains("#") -> parseFragmentOrQuery(trimmed.substringAfter("#"))
            trimmed.contains("?") -> parseFragmentOrQuery(trimmed.substringAfter("?"))
            trimmed.contains("access_token=") -> parseFragmentOrQuery(trimmed)
            else -> emptyMap()
        }
        val token = params["access_token"].orEmpty().ifBlank {
            trimmed.replaceFirst(Regex("^bearer\\s+", RegexOption.IGNORE_CASE), "").trim()
                .takeIf { !it.contains(" ") && !it.contains("://") && it.length >= 16 }
                .orEmpty()
        }
        val returnedState = params["state"].orEmpty()

        if (token.isBlank()) {
            _events.tryEmit("No se encontró un token válido en el enlace pegado.")
            return
        }

        viewModelScope.launch {
            val expectedState = lastImplicitOAuthState.ifBlank {
                preferencesRepository.preferencesFlow.first().twitchPendingOAuthState
            }
            if (returnedState.isNotBlank() && expectedState.isNotBlank() && returnedState != expectedState) {
                _events.tryEmit("El enlace pegado pertenece a otro intento de inicio de sesión.")
                return@launch
            }
            showTwitchRedirectPasteDialog.value = false
            syncingPlatforms.value = syncingPlatforms.value + PlatformType.TWITCH
            try {
                preferencesRepository.saveTwitchOAuthToken(token)
                emitSyncOutcome(repository.syncTwitchAuthenticated(token))
            } finally {
                syncingPlatforms.value = syncingPlatforms.value - PlatformType.TWITCH
            }
        }
    }

    fun handleTwitchRedirectUri(uri: Uri?) {
        if (uri == null) return
        if (!uri.scheme.equals("https", ignoreCase = true) ||
            !uri.host.equals(NetworkModule.TWITCH_OAUTH_REDIRECT_HOST, ignoreCase = true)
        ) {
            return
        }

        val fragment = uri.fragment.orEmpty()
        val params = parseFragmentOrQuery(fragment.ifBlank { uri.encodedQuery.orEmpty() })
        val error = params["error_description"] ?: params["error"]
        if (!error.isNullOrBlank()) {
            activeTwitchOAuth.value = null
            showTwitchRedirectPasteDialog.value = false
            _events.tryEmit("Inicio de sesión de Twitch cancelado.")
            return
        }

        val token = params["access_token"].orEmpty()
        val returnedState = params["state"].orEmpty()
        if (token.isBlank()) return

        viewModelScope.launch {
            val expectedState = lastImplicitOAuthState.ifBlank {
                preferencesRepository.preferencesFlow.first().twitchPendingOAuthState
            }

            if (expectedState.isNotBlank() && returnedState != expectedState) {
                activeTwitchOAuth.value = null
                _events.tryEmit("Validación de seguridad OAuth inválida. Intenta de nuevo.")
                return@launch
            }

            activeTwitchOAuth.value = null
            showTwitchRedirectPasteDialog.value = false
            syncingPlatforms.value = syncingPlatforms.value + PlatformType.TWITCH
            try {
                preferencesRepository.saveTwitchOAuthToken(token)
                emitSyncOutcome(repository.syncTwitchAuthenticated(token))
            } finally {
                syncingPlatforms.value = syncingPlatforms.value - PlatformType.TWITCH
            }
        }
    }

    private suspend fun syncTwitchWithAutoRefresh(): PlatformSyncOutcome {
        val prefs = preferencesRepository.preferencesFlow.first()
        val firstOutcome = repository.syncPlatform(PlatformType.TWITCH, prefs.twitchOAuthToken)
        if (firstOutcome is PlatformSyncOutcome.Error &&
            firstOutcome.isAuthExpired &&
            prefs.twitchOAuthRefreshToken.isNotBlank()
        ) {
            val refreshed = repository.refreshTwitchToken(prefs.twitchOAuthRefreshToken)
            if (refreshed != null) {
                val (newAccess, newRefresh) = refreshed
                preferencesRepository.saveTwitchOAuthToken(newAccess, newRefresh)
                return repository.syncTwitchAuthenticated(newAccess)
            }
        }
        return firstOutcome
    }

    private fun emitSyncOutcome(outcome: PlatformSyncOutcome) {
        when (outcome) {
            is PlatformSyncOutcome.Success -> _events.tryEmit(outcome.message)
            is PlatformSyncOutcome.Error -> _events.tryEmit(outcome.message)
            is PlatformSyncOutcome.Skipped -> _events.tryEmit(outcome.reason)
        }
    }

    private fun parseFragmentOrQuery(raw: String): Map<String, String> {
        if (raw.isBlank()) return emptyMap()
        return raw.split("&")
            .mapNotNull { pair ->
                val idx = pair.indexOf('=')
                if (idx <= 0) null
                else {
                    val key = Uri.decode(pair.substring(0, idx))
                    val value = Uri.decode(pair.substring(idx + 1))
                    key to value
                }
            }
            .toMap()
    }

    fun logoutTwitch() {
        devicePollingJob?.cancel()
        activeDeviceAuth.value = null
        showTwitchRedirectPasteDialog.value = false
        viewModelScope.launch {
            preferencesRepository.clearTwitchOAuthToken()
            repository.saveChannelUsername(PlatformType.TWITCH, "")
            _events.tryEmit("Sesión de Twitch cerrada.")
        }
    }

    fun onYouTubeAccessTokenReceived(accessToken: String, forceOpenPicker: Boolean = false) {
        val cleanToken = accessToken.trim()
        if (cleanToken.isBlank()) {
            _events.tryEmit("No se recibió permiso de lectura de YouTube.")
            return
        }
        viewModelScope.launch {
            syncingPlatforms.value = syncingPlatforms.value + PlatformType.YOUTUBE
            try {
                preferencesRepository.saveYouTubeAccessToken(cleanToken)
                when (val result = repository.fetchYouTubeChannels(cleanToken)) {
                    is YouTubeChannelsOutcome.Success -> {
                        val channels = result.channels
                        youtubeChannels.value = channels
                        when {
                            channels.isEmpty() -> {
                                _events.tryEmit("Esta cuenta de Google no tiene canales de YouTube creados.")
                            }
                            channels.size == 1 && !forceOpenPicker -> {
                                syncAndPersistYouTubeChannel(cleanToken, channels.first())
                            }
                            else -> {
                                showYouTubeChannelPicker.value = true
                            }
                        }
                    }
                    is YouTubeChannelsOutcome.Error -> {
                        if (result.isAuthExpired) {
                            preferencesRepository.saveYouTubeAccessToken("")
                        }
                        _events.tryEmit(result.message)
                    }
                }
            } finally {
                syncingPlatforms.value = syncingPlatforms.value - PlatformType.YOUTUBE
            }
        }
    }

    fun notifyMessage(message: String) {
        _events.tryEmit(message)
    }

    fun selectYouTubeChannel(channel: YouTubeChannelInfo) {
        showYouTubeChannelPicker.value = false
        viewModelScope.launch {
            syncingPlatforms.value = syncingPlatforms.value + PlatformType.YOUTUBE
            try {
                val token = preferencesRepository.preferencesFlow.first().youtubeAccessToken
                syncAndPersistYouTubeChannel(token, channel)
            } finally {
                syncingPlatforms.value = syncingPlatforms.value - PlatformType.YOUTUBE
            }
        }
    }

    private suspend fun syncAndPersistYouTubeChannel(token: String, channel: YouTubeChannelInfo) {
        val syncResult = repository.syncYouTubeChannel(
            rawAccessToken = token,
            channel = channel,
        )
        if (syncResult.outcome is PlatformSyncOutcome.Success) {
            preferencesRepository.saveYouTubeChannelStats(
                channelId = syncResult.channelId.ifBlank { channel.id },
                videoCount = syncResult.videoCount,
                totalViews = syncResult.totalViews,
            )
        }
        emitSyncOutcome(syncResult.outcome)
    }

    fun dismissYouTubeChannelPicker() {
        showYouTubeChannelPicker.value = false
    }

    fun disconnectYouTube() {
        youtubeChannels.value = emptyList()
        showYouTubeChannelPicker.value = false
        viewModelScope.launch {
            preferencesRepository.clearYouTubeSession()
            repository.saveChannelUsername(PlatformType.YOUTUBE, "")
            _events.tryEmit("Canal de YouTube desvinculado.")
        }
    }

    fun openInstagramConnectDialog() {
        showInstagramConnectDialog.value = true
    }

    fun dismissInstagramConnectDialog() {
        showInstagramConnectDialog.value = false
    }

    fun launchInstagramLoginInChrome() {
        if (!repository.isInstagramOAuthAvailable()) {
            _events.tryEmit("Configura INSTAGRAM_APP_ID en Secrets de AI Studio o pega tu User Access Token de Meta.")
            return
        }
        val stateToken = UUID.randomUUID().toString()
        pendingInstagramAuthUrl.value = NetworkModule.buildInstagramOAuthUrl(stateToken)
    }

    fun markInstagramOAuthLaunched() {
        pendingInstagramAuthUrl.value = null
    }

    fun submitInstagramTokenOrRedirect(rawInput: String) {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) {
            _events.tryEmit("Pega tu token de acceso de Instagram Login.")
            return
        }
        val params = when {
            trimmed.contains("#") -> parseFragmentOrQuery(trimmed.substringAfter("#"))
            trimmed.contains("?") -> parseFragmentOrQuery(trimmed.substringAfter("?"))
            trimmed.contains("access_token=") -> parseFragmentOrQuery(trimmed)
            else -> emptyMap()
        }
        if (params.containsKey("code") && params["access_token"].isNullOrBlank()) {
            _events.tryEmit("Meta devolvió un código (?code=). Por seguridad no se incluye App Secret en la app; usa el User Access Token generado en Meta Developers.")
            return
        }
        val token = params["access_token"].orEmpty().ifBlank {
            trimmed.replaceFirst(Regex("^bearer\\s+", RegexOption.IGNORE_CASE), "").trim()
                .takeIf { !it.contains(" ") && !it.contains("://") && it.length >= 20 }
                .orEmpty()
        }
        if (token.isBlank()) {
            _events.tryEmit("No se encontró un token válido de Instagram.")
            return
        }

        showInstagramConnectDialog.value = false
        viewModelScope.launch {
            syncingPlatforms.value = syncingPlatforms.value + PlatformType.INSTAGRAM
            try {
                preferencesRepository.saveInstagramAccessToken(token)
                val result = repository.syncInstagramAuthenticated(token)
                if (result.outcome is PlatformSyncOutcome.Success) {
                    preferencesRepository.saveInstagramStats(
                        userId = result.userId,
                        mediaCount = result.mediaCount,
                        followsCount = result.followsCount,
                        reach = result.reach,
                    )
                } else if (result.outcome is PlatformSyncOutcome.Error && result.outcome.isAuthExpired) {
                    preferencesRepository.saveInstagramAccessToken("")
                }
                emitSyncOutcome(result.outcome)
            } finally {
                syncingPlatforms.value = syncingPlatforms.value - PlatformType.INSTAGRAM
            }
        }
    }

    fun syncInstagramCurrent() {
        viewModelScope.launch {
            val prefs = preferencesRepository.preferencesFlow.first()
            if (!repository.isInstagramApiConfigured(prefs.instagramAccessToken)) {
                showInstagramConnectDialog.value = true
                return@launch
            }
            syncingPlatforms.value = syncingPlatforms.value + PlatformType.INSTAGRAM
            try {
                val result = repository.syncInstagramAuthenticated(prefs.instagramAccessToken)
                if (result.outcome is PlatformSyncOutcome.Success) {
                    preferencesRepository.saveInstagramStats(
                        userId = result.userId,
                        mediaCount = result.mediaCount,
                        followsCount = result.followsCount,
                        reach = result.reach,
                    )
                } else if (result.outcome is PlatformSyncOutcome.Error && result.outcome.isAuthExpired) {
                    preferencesRepository.saveInstagramAccessToken("")
                }
                emitSyncOutcome(result.outcome)
            } finally {
                syncingPlatforms.value = syncingPlatforms.value - PlatformType.INSTAGRAM
            }
        }
    }

    fun disconnectInstagram() {
        showInstagramConnectDialog.value = false
        viewModelScope.launch {
            preferencesRepository.clearInstagramSession()
            repository.saveChannelUsername(PlatformType.INSTAGRAM, "")
            _events.tryEmit("Cuenta de Instagram desvinculada.")
        }
    }

    fun openRecordDialog(platform: PlatformType = PlatformType.TWITCH) {
        recordDialogPlatform.value = platform
        showRecordDialog.value = true
    }

    fun dismissRecordDialog() {
        showRecordDialog.value = false
    }

    fun saveAndSyncChannel(platform: PlatformType, username: String) {
        viewModelScope.launch {
            syncingPlatforms.value = syncingPlatforms.value + platform
            try {
                val saved = repository.saveChannelUsername(platform, username)
                if (saved.isEmpty()) {
                    _events.tryEmit("Canal de ${platform.displayName} desvinculado.")
                } else {
                    val outcome = if (platform == PlatformType.TWITCH) {
                        syncTwitchWithAutoRefresh()
                    } else {
                        repository.syncPlatform(platform)
                    }
                    emitSyncOutcome(outcome)
                }
            } finally {
                syncingPlatforms.value = syncingPlatforms.value - platform
            }
        }
    }

    fun syncYouTubeCurrent() {
        viewModelScope.launch {
            val prefs = preferencesRepository.preferencesFlow.first()
            if (prefs.youtubeAccessToken.isBlank()) {
                _events.tryEmit("Conecta tu cuenta de Google en YouTube para sincronizar.")
                return@launch
            }
            syncingPlatforms.value = syncingPlatforms.value + PlatformType.YOUTUBE
            try {
                val result = repository.syncYouTubeChannel(
                    rawAccessToken = prefs.youtubeAccessToken,
                    channelId = prefs.youtubeChannelId,
                )
                if (result.outcome is PlatformSyncOutcome.Success) {
                    preferencesRepository.saveYouTubeChannelStats(
                        channelId = result.channelId,
                        videoCount = result.videoCount,
                        totalViews = result.totalViews,
                    )
                } else if (result.outcome is PlatformSyncOutcome.Error && result.outcome.isAuthExpired) {
                    preferencesRepository.saveYouTubeAccessToken("")
                }
                emitSyncOutcome(result.outcome)
            } finally {
                syncingPlatforms.value = syncingPlatforms.value - PlatformType.YOUTUBE
            }
        }
    }

    fun syncAllChannels() {
        viewModelScope.launch {
            val prefs = preferencesRepository.preferencesFlow.first()
            val hasYouTube = prefs.youtubeAccessToken.isNotBlank()
            val hasInstagram = repository.isInstagramApiConfigured(prefs.instagramAccessToken)
            if (!uiState.value.hasAnyChannelConfigured && prefs.twitchOAuthToken.isBlank() && !hasYouTube && !hasInstagram) {
                _events.tryEmit("Vincula un canal de Twitch, Kick, YouTube o Instagram primero.")
                return@launch
            }
            syncingPlatforms.value = buildSet {
                add(PlatformType.TWITCH)
                add(PlatformType.KICK)
                if (hasYouTube) add(PlatformType.YOUTUBE)
                if (hasInstagram) add(PlatformType.INSTAGRAM)
            }
            try {
                val twitchOutcome = syncTwitchWithAutoRefresh()
                val kickOutcome = repository.syncPlatform(PlatformType.KICK)
                val ytOutcome = if (hasYouTube) {
                    val ytResult = repository.syncYouTubeChannel(
                        rawAccessToken = prefs.youtubeAccessToken,
                        channelId = prefs.youtubeChannelId,
                    )
                    if (ytResult.outcome is PlatformSyncOutcome.Success) {
                        preferencesRepository.saveYouTubeChannelStats(
                            channelId = ytResult.channelId,
                            videoCount = ytResult.videoCount,
                            totalViews = ytResult.totalViews,
                        )
                    } else if (ytResult.outcome is PlatformSyncOutcome.Error && ytResult.outcome.isAuthExpired) {
                        preferencesRepository.saveYouTubeAccessToken("")
                    }
                    ytResult.outcome
                } else {
                    PlatformSyncOutcome.Skipped(PlatformType.YOUTUBE, "No vinculado")
                }
                val igOutcome = if (hasInstagram) {
                    val igResult = repository.syncInstagramAuthenticated(prefs.instagramAccessToken)
                    if (igResult.outcome is PlatformSyncOutcome.Success) {
                        preferencesRepository.saveInstagramStats(
                            userId = igResult.userId,
                            mediaCount = igResult.mediaCount,
                            followsCount = igResult.followsCount,
                            reach = igResult.reach,
                        )
                    } else if (igResult.outcome is PlatformSyncOutcome.Error && igResult.outcome.isAuthExpired) {
                        preferencesRepository.saveInstagramAccessToken("")
                    }
                    igResult.outcome
                } else {
                    PlatformSyncOutcome.Skipped(PlatformType.INSTAGRAM, "No vinculado")
                }

                val results = listOf(twitchOutcome, kickOutcome, ytOutcome, igOutcome)
                val successes = results.filterIsInstance<PlatformSyncOutcome.Success>()
                val firstError = results.filterIsInstance<PlatformSyncOutcome.Error>().firstOrNull()
                val message = when {
                    successes.size >= 2 && firstError == null ->
                        "${successes.joinToString(", ") { it.platform.displayName }} actualizados."
                    successes.isNotEmpty() && firstError != null ->
                        "${successes.size} canal(es) actualizado(s) · ${firstError.message}"
                    successes.size == 1 -> "${successes.first().platform.displayName} actualizado."
                    firstError != null -> firstError.message
                    else -> "No hay canales configurados."
                }
                _events.tryEmit(message)
            } finally {
                syncingPlatforms.value = emptySet()
            }
        }
    }

    fun recordManualSnapshot(
        platform: PlatformType,
        viewers: Int,
        followers: Int,
        streamTitle: String,
    ) {
        viewModelScope.launch {
            val result = repository.recordManualSnapshot(
                platform = platform,
                viewers = viewers.coerceAtLeast(0),
                followers = followers.coerceAtLeast(0),
                streamTitle = streamTitle,
            )
            result.fold(
                onSuccess = {
                    showRecordDialog.value = false
                    val savedMsg = if (repository.isCloudBacked) {
                        "Medición de ${platform.displayName} guardada en la nube."
                    } else {
                        "Medición de ${platform.displayName} guardada."
                    }
                    _events.tryEmit(savedMsg)
                },
                onFailure = {
                    _events.tryEmit("No se pudo guardar la medición. Revisa tu conexión.")
                },
            )
        }
    }

    fun deleteSnapshot(id: String) {
        viewModelScope.launch {
            repository.deleteSnapshot(id).fold(
                onSuccess = { _events.tryEmit("Medición eliminada.") },
                onFailure = { _events.tryEmit("No se pudo eliminar la medición.") },
            )
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearHistory().fold(
                onSuccess = { _events.tryEmit("Historial eliminado.") },
                onFailure = { _events.tryEmit("No se pudo borrar el historial.") },
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        devicePollingJob?.cancel()
    }

    private companion object {
        const val TAG = "StreamPulseVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}

private data class DialogOverlayBundle(
    val showRecordDialog: Boolean,
    val recordDialogPlatform: PlatformType,
    val showOnboardingOverlay: Boolean,
    val youtube: YouTubeUiTransient,
    val instagram: InstagramUiTransient,
)
