package com.example.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.FirestoreMetricsStore
import com.example.data.LocalRoomMetricsStore
import com.example.data.StreamRepository
import com.example.data.firebase.FirestoreStreamRepository
import com.example.data.local.StreamDatabase
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.domain.PlatformFilter
import com.example.domain.PlatformType
import com.example.ui.auth.YouTubeAuthResult
import com.example.ui.auth.authStateFlow
import com.example.ui.auth.authorizeYouTube
import com.example.ui.auth.extractYouTubeTokenFromIntent
import com.example.ui.auth.openInstagramLoginInChrome
import com.example.ui.auth.openInstagramProfile
import com.example.ui.auth.openYouTubeStudio
import com.example.ui.auth.signOutFromGoogle
import com.example.ui.components.InstagramConnectDialog
import com.example.ui.components.RecordSnapshotDialog
import com.example.ui.components.TwitchDeviceAuthDialog
import com.example.ui.components.TwitchRedirectFallbackDialog
import com.example.ui.components.YouTubeChannelPickerDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PlatformsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.LocalPlatformColors
import com.example.ui.theme.StreamPulseTheme
import com.example.ui.theme.ThemeMode
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

enum class AppDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    Dashboard(
        route = "dashboard",
        labelRes = R.string.nav_dashboard,
        selectedIcon = Icons.Rounded.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
    ),
    Platforms(
        route = "platforms",
        labelRes = R.string.nav_platforms,
        selectedIcon = Icons.Rounded.Tv,
        unselectedIcon = Icons.Outlined.Tv,
    ),
    History(
        route = "history",
        labelRes = R.string.nav_history,
        selectedIcon = Icons.Rounded.History,
        unselectedIcon = Icons.Outlined.History,
    ),
    Settings(
        route = "settings",
        labelRes = R.string.nav_settings,
        selectedIcon = Icons.Rounded.Settings,
        unselectedIcon = Icons.Outlined.Settings,
    );

    companion object {
        val items: List<AppDestination> get() = entries
    }
}

@Composable
fun StreamPulseApp(
    pendingTwitchRedirectUri: Uri? = null,
    onConsumeTwitchRedirectUri: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val auth = remember { FirebaseAuth.getInstance() }
    val rootPrefsRepo = remember(context.applicationContext) {
        UserPreferencesRepository(context.applicationContext)
    }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val prefsState by rootPrefsRepo.preferencesFlow.collectAsStateWithLifecycle(initialValue = null)
    val user = currentUser
    val prefs = prefsState

    if (user == null && prefs == null) {
        StreamPulseTheme(themeMode = ThemeMode.DARK) {
            Box(modifier = Modifier.fillMaxSize())
        }
    } else if (user == null && prefs != null && !prefs.hasSkippedGoogleAuth) {
        StreamPulseTheme(themeMode = prefs.themeMode) {
            AuthScreen(
                onSkipSignIn = {
                    scope.launch {
                        rootPrefsRepo.setHasSkippedGoogleAuth(true)
                    }
                },
            )
        }
    } else if (user == null) {
        key("local_guest") {
            val localViewModel: StreamPulseViewModel = viewModel(
                key = "local_guest",
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val localDao = StreamDatabase.getInstance(app).metricsDao()
                        val streamRepo = StreamRepository(LocalRoomMetricsStore(localDao))
                        val prefsRepo = UserPreferencesRepository(app)
                        StreamPulseViewModel(
                            repository = streamRepo,
                            preferencesRepository = prefsRepo,
                            currentUserId = "local_guest",
                            accountDisplayName = "",
                            accountEmail = "",
                            accountPhotoUrl = "",
                        )
                    }
                },
            )
            AuthenticatedStreamPulseContent(
                viewModel = localViewModel,
                auth = auth,
                pendingTwitchRedirectUri = pendingTwitchRedirectUri,
                onConsumeTwitchRedirectUri = onConsumeTwitchRedirectUri,
            )
        }
    } else {
        key(user.uid) {
            val userViewModel: StreamPulseViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        val firestoreRepo = FirestoreStreamRepository(db, auth)
                        val streamRepo = StreamRepository(FirestoreMetricsStore(firestoreRepo, user.uid))
                        val prefsRepo = UserPreferencesRepository(app)
                        StreamPulseViewModel(
                            repository = streamRepo,
                            preferencesRepository = prefsRepo,
                            currentUserId = user.uid,
                            accountDisplayName = user.displayName.orEmpty(),
                            accountEmail = user.email.orEmpty(),
                            accountPhotoUrl = user.photoUrl?.toString().orEmpty(),
                        )
                    }
                },
            )
            AuthenticatedStreamPulseContent(
                viewModel = userViewModel,
                auth = auth,
                pendingTwitchRedirectUri = pendingTwitchRedirectUri,
                onConsumeTwitchRedirectUri = onConsumeTwitchRedirectUri,
            )
        }
    }
}

@Composable
private fun AuthenticatedStreamPulseContent(
    viewModel: StreamPulseViewModel,
    auth: FirebaseAuth,
    pendingTwitchRedirectUri: Uri?,
    onConsumeTwitchRedirectUri: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val youtubeAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { activityResult ->
        if (activityResult.resultCode == Activity.RESULT_OK) {
            when (val extracted = extractYouTubeTokenFromIntent(context, activityResult.data)) {
                is YouTubeAuthResult.Authorized -> {
                    viewModel.onYouTubeAccessTokenReceived(extracted.accessToken, forceOpenPicker = true)
                }
                is YouTubeAuthResult.Error -> {
                    viewModel.notifyMessage(extracted.message)
                }
                is YouTubeAuthResult.ResolutionRequired -> Unit
            }
        } else {
            viewModel.notifyMessage("Autorización de YouTube cancelada.")
        }
    }

    val startYouTubeConnection: () -> Unit = {
        scope.launch {
            when (val result = authorizeYouTube(context)) {
                is YouTubeAuthResult.Authorized -> {
                    viewModel.onYouTubeAccessTokenReceived(result.accessToken, forceOpenPicker = true)
                }
                is YouTubeAuthResult.ResolutionRequired -> {
                    runCatching {
                        youtubeAuthLauncher.launch(
                            IntentSenderRequest.Builder(result.pendingIntent.intentSender).build()
                        )
                    }.onFailure {
                        viewModel.notifyMessage("No se pudo abrir el permiso de Google para YouTube.")
                    }
                }
                is YouTubeAuthResult.Error -> {
                    viewModel.notifyMessage(result.message)
                }
            }
        }
    }

    val launchYouTubeStudio: () -> Unit = {
        val opened = openYouTubeStudio(context, state.youtubeChannelId)
        if (!opened) {
            viewModel.notifyMessage(context.getString(R.string.youtube_studio_error))
        }
    }

    val launchInstagramProfile: () -> Unit = {
        val opened = openInstagramProfile(context, state.instagramProfile?.username.orEmpty())
        if (!opened) {
            viewModel.notifyMessage(context.getString(R.string.instagram_open_error))
        }
    }

    LaunchedEffect(state.pendingInstagramAuthUrl) {
        val authUrl = state.pendingInstagramAuthUrl ?: return@LaunchedEffect
        val opened = openInstagramLoginInChrome(context, authUrl)
        if (!opened) {
            snackbarHostState.showSnackbar("No se encontró un navegador disponible para iniciar sesión.")
        }
        viewModel.markInstagramOAuthLaunched()
    }

    LaunchedEffect(pendingTwitchRedirectUri) {
        if (pendingTwitchRedirectUri != null) {
            viewModel.handleTwitchRedirectUri(pendingTwitchRedirectUri)
            onConsumeTwitchRedirectUri()
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(state.activeTwitchOAuth) {
        val request = state.activeTwitchOAuth ?: return@LaunchedEffect
        val uri = request.authUrl.toUri()
        val chromeIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage("com.android.chrome")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(chromeIntent)
        } catch (_: ActivityNotFoundException) {
            try {
                val fallbackIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallbackIntent)
            } catch (_: ActivityNotFoundException) {
                snackbarHostState.showSnackbar("No se encontró un navegador disponible para iniciar sesión.")
            }
        }
        viewModel.markTwitchOAuthLaunched()
    }

    StreamPulseTheme(themeMode = state.themeMode) {
        val platformColors = LocalPlatformColors.current

        if (!state.isLoaded) {
            Box(modifier = Modifier.fillMaxSize())
        } else if (state.shouldShowOnboarding) {
            if (state.showOnboardingOverlay) {
                BackHandler { viewModel.completeOnboarding() }
            }
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            ) { innerPadding ->
                OnboardingScreen(
                    state = state,
                    onTwitchSignIn = viewModel::startTwitchOAuthLogin,
                    onTwitchLogout = viewModel::logoutTwitch,
                    onSaveKickUsername = { username ->
                        viewModel.saveAndSyncChannel(PlatformType.KICK, username)
                    },
                    onYouTubeConnect = startYouTubeConnection,
                    onYouTubeDisconnect = viewModel::disconnectYouTube,
                    onOpenYouTubeStudio = launchYouTubeStudio,
                    onInstagramConnect = viewModel::openInstagramConnectDialog,
                    onInstagramDisconnect = viewModel::disconnectInstagram,
                    onOpenInstagramProfile = launchInstagramProfile,
                    onContinueToDashboard = viewModel::completeOnboarding,
                    modifier = Modifier.padding(innerPadding),
                )
            }
        } else {
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = navBackStackEntry?.destination?.route ?: AppDestination.Dashboard.route

            fun navigateTo(destination: AppDestination) {
                navController.navigate(destination.route) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    floatingActionButton = {
                        if (currentRoute == AppDestination.Dashboard.route || currentRoute == AppDestination.History.route) {
                            FloatingActionButton(
                                onClick = {
                                    val platform = when (state.selectedFilter) {
                                        PlatformFilter.KICK -> PlatformType.KICK
                                        PlatformFilter.YOUTUBE -> PlatformType.YOUTUBE
                                        PlatformFilter.INSTAGRAM -> PlatformType.INSTAGRAM
                                        else -> PlatformType.TWITCH
                                    }
                                    viewModel.openRecordDialog(platform)
                                },
                                containerColor = platformColors.twitch,
                                contentColor = Color.White,
                                modifier = Modifier.testTag("fab_record_snapshot"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = stringResource(R.string.action_add_snapshot),
                                )
                            }
                        }
                    },
                    bottomBar = {
                        if (!useRail) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                windowInsets = WindowInsets.navigationBars,
                            ) {
                                AppDestination.items.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateTo(dest) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = stringResource(dest.labelRes),
                                            )
                                        },
                                        label = { Text(stringResource(dest.labelRes)) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = platformColors.unified,
                                            selectedTextColor = platformColors.unified,
                                            indicatorColor = platformColors.unified.copy(alpha = 0.16f),
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        ),
                                        modifier = Modifier.testTag("nav_${dest.route}"),
                                    )
                                }
                            }
                        }
                    },
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    ) {
                        if (useRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .windowInsetsPadding(WindowInsets.navigationBars),
                            ) {
                                AppDestination.items.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateTo(dest) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = stringResource(dest.labelRes),
                                            )
                                        },
                                        label = { Text(stringResource(dest.labelRes)) },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = platformColors.unified,
                                            selectedTextColor = platformColors.unified,
                                            indicatorColor = platformColors.unified.copy(alpha = 0.16f),
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        ),
                                        modifier = Modifier.testTag("rail_${dest.route}"),
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            NavHost(
                                navController = navController,
                                startDestination = AppDestination.Dashboard.route,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 760.dp),
                            ) {
                                composable(AppDestination.Dashboard.route) {
                                    DashboardScreen(
                                        state = state,
                                        onSelectFilter = viewModel::selectFilter,
                                        onSelectRange = viewModel::selectRange,
                                        onSyncAll = viewModel::syncAllChannels,
                                        onOpenRecordDialog = viewModel::openRecordDialog,
                                        onNavigateToChannels = { navigateTo(AppDestination.Platforms) },
                                        onOpenYouTubeStudio = launchYouTubeStudio,
                                        onOpenInstagramProfile = launchInstagramProfile,
                                    )
                                }
                                composable(AppDestination.Platforms.route) {
                                    PlatformsScreen(
                                        state = state,
                                        onSaveAndSync = viewModel::saveAndSyncChannel,
                                        onTwitchSignIn = viewModel::startTwitchOAuthLogin,
                                        onTwitchLogout = viewModel::logoutTwitch,
                                        onYouTubeConnect = startYouTubeConnection,
                                        onYouTubeSync = viewModel::syncYouTubeCurrent,
                                        onYouTubeDisconnect = viewModel::disconnectYouTube,
                                        onOpenYouTubeStudio = launchYouTubeStudio,
                                        onInstagramConnect = viewModel::openInstagramConnectDialog,
                                        onInstagramSync = viewModel::syncInstagramCurrent,
                                        onInstagramDisconnect = viewModel::disconnectInstagram,
                                        onOpenInstagramProfile = launchInstagramProfile,
                                        onOpenRecordDialog = viewModel::openRecordDialog,
                                    )
                                }
                                composable(AppDestination.History.route) {
                                    HistoryScreen(
                                        state = state,
                                        onSelectFilter = viewModel::selectFilter,
                                        onDeleteSnapshot = viewModel::deleteSnapshot,
                                    )
                                }
                                composable(AppDestination.Settings.route) {
                                    SettingsScreen(
                                        state = state,
                                        onSelectTheme = viewModel::setThemeMode,
                                        onReopenOnboarding = viewModel::reopenOnboarding,
                                        onClearHistory = viewModel::clearAllHistory,
                                        onGoogleSignOut = {
                                            scope.launch {
                                                signOutFromGoogle(context, auth)
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (state.showRecordDialog) {
            RecordSnapshotDialog(
                initialPlatform = state.recordDialogInitialPlatform,
                currentTwitchFollowers = state.summary.twitchFollowers,
                currentKickFollowers = state.summary.kickFollowers,
                currentYouTubeSubscribers = state.summary.youtubeFollowers,
                currentInstagramFollowers = state.summary.instagramFollowers,
                onDismiss = viewModel::dismissRecordDialog,
                onSave = viewModel::recordManualSnapshot,
            )
        }

        if (state.showYouTubeChannelPicker && state.youtubeChannels.isNotEmpty()) {
            YouTubeChannelPickerDialog(
                channels = state.youtubeChannels,
                selectedChannelId = state.youtubeChannelId,
                onSelectChannel = viewModel::selectYouTubeChannel,
                onDismiss = viewModel::dismissYouTubeChannelPicker,
            )
        }

        if (state.showInstagramConnectDialog) {
            InstagramConnectDialog(
                isOAuthAvailable = state.isInstagramOAuthAvailable,
                onOpenInChrome = viewModel::launchInstagramLoginInChrome,
                onSubmitTokenOrRedirect = viewModel::submitInstagramTokenOrRedirect,
                onDismiss = viewModel::dismissInstagramConnectDialog,
            )
        }

        state.activeDeviceAuth?.let { deviceAuth ->
            TwitchDeviceAuthDialog(
                authState = deviceAuth,
                onOpenInChrome = viewModel::reopenDeviceVerificationInChrome,
                onCodeCopied = viewModel::notifyDeviceCodeCopied,
                onDismiss = viewModel::dismissDeviceAuth,
            )
        }

        if (state.showTwitchRedirectPasteDialog) {
            TwitchRedirectFallbackDialog(
                onReopenChrome = viewModel::reopenImplicitTwitchInChrome,
                onSubmitPastedRedirect = viewModel::submitPastedTwitchRedirect,
                onDismiss = viewModel::dismissTwitchRedirectPasteDialog,
            )
        }
    }
}
