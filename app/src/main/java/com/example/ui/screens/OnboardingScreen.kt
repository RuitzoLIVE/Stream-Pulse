package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.ChannelProfileEntity
import com.example.domain.MetricFormatters
import com.example.domain.PlatformType
import com.example.ui.StreamPulseUiState
import com.example.ui.components.LivePulseBadge
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalPlatformColors

@Composable
fun OnboardingScreen(
    state: StreamPulseUiState,
    onTwitchSignIn: () -> Unit,
    onTwitchLogout: () -> Unit,
    onSaveKickUsername: (String) -> Unit,
    onYouTubeConnect: () -> Unit,
    onYouTubeDisconnect: () -> Unit,
    onOpenYouTubeStudio: () -> Unit,
    onInstagramConnect: () -> Unit,
    onInstagramDisconnect: () -> Unit,
    onOpenInstagramProfile: () -> Unit,
    onContinueToDashboard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val platformColors = LocalPlatformColors.current
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_onboarding_channels_1798632958056)
    } else {
        null
    }

    val twitchSyncing = PlatformType.TWITCH in state.syncingPlatforms
    val kickSyncing = PlatformType.KICK in state.syncingPlatforms
    val youtubeSyncing = PlatformType.YOUTUBE in state.syncingPlatforms
    val instagramSyncing = PlatformType.INSTAGRAM in state.syncingPlatforms

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Atmospheric Header Banner
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        AsyncImage(
                            model = R.drawable.img_onboarding_channels_1798632958056,
                            contentDescription = stringResource(R.string.onboarding_title),
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 8.5f)
                                .clip(RoundedCornerShape(24.dp)),
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0x220A0D12),
                                            Color(0xDD0A0D12),
                                        ),
                                    ),
                                ),
                        )
                        com.example.ui.components.PlatformLogoStrip(
                            itemSize = 26.dp,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(14.dp),
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(18.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.labelMedium,
                                color = platformColors.unified,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = stringResource(R.string.onboarding_title),
                                style = MaterialTheme.typography.headlineLarge,
                                color = Color.White,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.onboarding_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFD4DCE8),
                            )
                        }
                    }
                }
            }

            // Twitch OAuth Card
            item {
                OnboardingTwitchCard(
                    profile = state.twitchProfile,
                    isOAuthAvailable = state.isTwitchOAuthAvailable,
                    isOAuthConnected = state.isTwitchOAuthConnected,
                    isSyncing = twitchSyncing,
                    onSignIn = onTwitchSignIn,
                    onLogout = onTwitchLogout,
                )
            }

            // Kick Username Card
            item {
                OnboardingKickCard(
                    profile = state.kickProfile,
                    isSyncing = kickSyncing,
                    onConnect = onSaveKickUsername,
                )
            }

            // YouTube Google OAuth Card
            item {
                OnboardingYouTubeCard(
                    profile = state.youtubeProfile,
                    videoCount = state.youtubeVideoCount,
                    totalViews = state.youtubeTotalViews,
                    isConnected = state.isYouTubeConnected,
                    isSyncing = youtubeSyncing,
                    onConnect = onYouTubeConnect,
                    onDisconnect = onYouTubeDisconnect,
                    onOpenStudio = onOpenYouTubeStudio,
                )
            }

            // Instagram Login Card
            item {
                OnboardingInstagramCard(
                    profile = state.instagramProfile,
                    mediaCount = state.instagramMediaCount,
                    followsCount = state.instagramFollowsCount,
                    isConnected = state.isInstagramConnected,
                    isSyncing = instagramSyncing,
                    onConnect = onInstagramConnect,
                    onDisconnect = onInstagramDisconnect,
                    onOpenProfile = onOpenInstagramProfile,
                )
            }
        }

        // Bottom CTA Bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onContinueToDashboard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("onboarding_continue_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.hasAnyChannelConfigured) platformColors.unified else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (state.hasAnyChannelConfigured) Color(0xFF041D2D) else MaterialTheme.colorScheme.onSurface,
                    ),
                ) {
                    Text(
                        text = stringResource(
                            if (state.hasAnyChannelConfigured) R.string.onboarding_continue
                            else R.string.onboarding_skip,
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingTwitchCard(
    profile: ChannelProfileEntity?,
    isOAuthAvailable: Boolean,
    isOAuthConnected: Boolean,
    isSyncing: Boolean,
    onSignIn: () -> Unit,
    onLogout: () -> Unit,
) {
    val platformColors = LocalPlatformColors.current
    val connected = isOAuthConnected && profile != null && profile.username.isNotBlank()

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (connected) platformColors.twitch.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outline,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    com.example.ui.components.PlatformAvatarBadge(
                        platform = PlatformType.TWITCH,
                        avatarUrl = profile?.avatarUrl,
                        size = 46.dp,
                        showCornerBadge = true,
                    )
                    Column {
                        Text(
                            text = "Twitch",
                            style = MaterialTheme.typography.titleLarge,
                            color = platformColors.twitch,
                        )
                        Text(
                            text = if (connected) {
                                "@${profile?.displayName?.ifBlank { profile.username }}"
                            } else {
                                "Inicio de sesión oficial"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (connected) {
                    LivePulseBadge(isLive = profile?.isLive == true)
                }
            }

            if (connected) {
                MiniStatsBar(
                    viewers = profile?.currentViewers ?: 0,
                    followers = profile?.followers ?: 0,
                    accent = platformColors.twitch,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onSignIn,
                        enabled = !isSyncing,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("onboarding_twitch_switch_button"),
                    ) {
                        Text(stringResource(R.string.twitch_switch_account))
                    }
                    TextButton(
                        onClick = onLogout,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("onboarding_twitch_logout_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.error,
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.twitch_sign_out),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            } else {
                Text(
                    text = stringResource(R.string.onboarding_twitch_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = onSignIn,
                    enabled = !isSyncing,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = platformColors.twitch,
                        contentColor = Color.White,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("onboarding_twitch_signin_button"),
                ) {
                    if (isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = Color.White,
                        )
                    } else {
                        com.example.ui.components.PlatformLogo(
                            platform = PlatformType.TWITCH,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.twitch_sign_in),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }

                if (!isOAuthAvailable) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(platformColors.warning.copy(alpha = 0.12f))
                            .padding(10.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = platformColors.warning,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(R.string.twitch_oauth_missing_client_id),
                            style = MaterialTheme.typography.labelMedium,
                            color = platformColors.warning,
                        )
                    }
                }
            }

            if (!profile?.lastError.isNullOrBlank()) {
                InlineWarningBanner(profile?.lastError.orEmpty())
            }
        }
    }
}

@Composable
private fun OnboardingKickCard(
    profile: ChannelProfileEntity?,
    isSyncing: Boolean,
    onConnect: (String) -> Unit,
) {
    val platformColors = LocalPlatformColors.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var kickInput by remember(profile?.username) {
        mutableStateOf(profile?.username.orEmpty())
    }
    val connected = profile != null && profile.username.isNotBlank() && profile.lastSyncedAt > 0L

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (connected) platformColors.kick.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outline,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    com.example.ui.components.PlatformAvatarBadge(
                        platform = PlatformType.KICK,
                        avatarUrl = profile?.avatarUrl,
                        size = 46.dp,
                        showCornerBadge = true,
                    )
                    Column {
                        Text(
                            text = "Kick",
                            style = MaterialTheme.typography.titleLarge,
                            color = platformColors.kick,
                        )
                        Text(
                            text = if (connected) {
                                "@${profile?.displayName?.ifBlank { profile.username }}"
                            } else {
                                "Solo nombre de usuario"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (connected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Kick conectado",
                        tint = platformColors.kick,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            if (connected) {
                MiniStatsBar(
                    viewers = profile?.currentViewers ?: 0,
                    followers = profile?.followers ?: 0,
                    accent = platformColors.kick,
                )
            } else {
                Text(
                    text = stringResource(R.string.onboarding_kick_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            OutlinedTextField(
                value = kickInput,
                onValueChange = { kickInput = it },
                label = { Text(stringResource(R.string.channel_username_hint)) },
                placeholder = { Text("ej. westcol") },
                prefix = { Text("@") },
                trailingIcon = {
                    if (kickInput.isNotEmpty()) {
                        IconButton(onClick = { kickInput = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Limpiar",
                            )
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        keyboardController?.hide()
                        if (!isSyncing && kickInput.isNotBlank()) onConnect(kickInput)
                    },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_kick_input"),
            )

            Button(
                onClick = {
                    keyboardController?.hide()
                    onConnect(kickInput)
                },
                enabled = !isSyncing && kickInput.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = platformColors.kick,
                    contentColor = Color(0xFF0A1F06),
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("onboarding_kick_connect_button"),
            ) {
                if (isSyncing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = Color(0xFF0A1F06),
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = stringResource(R.string.kick_connect),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            if (!profile?.lastError.isNullOrBlank()) {
                InlineWarningBanner(profile?.lastError.orEmpty())
            }
        }
    }
}

@Composable
private fun OnboardingYouTubeCard(
    profile: ChannelProfileEntity?,
    videoCount: Int,
    totalViews: Long,
    isConnected: Boolean,
    isSyncing: Boolean,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onOpenStudio: () -> Unit,
) {
    val platformColors = LocalPlatformColors.current
    val accent = platformColors.youtube
    val hasProfile = isConnected && profile != null && profile.displayName.isNotBlank()

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (hasProfile) accent.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outline,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    com.example.ui.components.PlatformAvatarBadge(
                        platform = PlatformType.YOUTUBE,
                        avatarUrl = profile?.avatarUrl,
                        size = 46.dp,
                        showCornerBadge = true,
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.youtube_label),
                            style = MaterialTheme.typography.titleLarge,
                            color = accent,
                        )
                        Text(
                            text = if (hasProfile) {
                                profile?.displayName.orEmpty()
                            } else {
                                "Detección con cuenta Google"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (hasProfile) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = stringResource(R.string.youtube_status_connected),
                        tint = accent,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            if (hasProfile) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                        .padding(vertical = 10.dp, horizontal = 14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.metric_subscribers),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = MetricFormatters.formatCompact(profile?.followers ?: 0),
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.youtube_total_views_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = MetricFormatters.formatCompactLong(totalViews),
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.youtube_videos_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = MetricFormatters.formatCompact(videoCount),
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onConnect,
                        enabled = !isSyncing,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("onboarding_youtube_switch_button"),
                    ) {
                        Text(stringResource(R.string.youtube_switch_channel))
                    }
                    TextButton(
                        onClick = onDisconnect,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("onboarding_youtube_disconnect_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.youtube_disconnect),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            } else {
                Text(
                    text = stringResource(R.string.youtube_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = onConnect,
                    enabled = !isSyncing,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = Color.White,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("onboarding_youtube_connect_button"),
                ) {
                    if (isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = Color.White,
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Color.White),
                            contentAlignment = Alignment.Center,
                        ) {
                            com.example.ui.components.GoogleBrandLogo(
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.youtube_connect_google),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }

            OutlinedButton(
                onClick = onOpenStudio,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("onboarding_youtube_studio_button"),
            ) {
                com.example.ui.components.YouTubeStudioLogo(
                    contentDescription = stringResource(R.string.youtube_studio_cd),
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.youtube_open_studio))
            }

            if (!profile?.lastError.isNullOrBlank()) {
                InlineWarningBanner(profile?.lastError.orEmpty())
            }
        }
    }
}

@Composable
private fun OnboardingInstagramCard(
    profile: ChannelProfileEntity?,
    mediaCount: Int,
    followsCount: Int,
    isConnected: Boolean,
    isSyncing: Boolean,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onOpenProfile: () -> Unit,
) {
    val platformColors = LocalPlatformColors.current
    val accent = platformColors.instagram
    val hasProfile = isConnected && profile != null && profile.username.isNotBlank()

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (hasProfile) accent.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outline,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    com.example.ui.components.PlatformAvatarBadge(
                        platform = PlatformType.INSTAGRAM,
                        avatarUrl = profile?.avatarUrl,
                        size = 46.dp,
                        showCornerBadge = true,
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.instagram_label),
                            style = MaterialTheme.typography.titleLarge,
                            color = accent,
                        )
                        Text(
                            text = if (hasProfile) {
                                "@${profile?.username.orEmpty()}"
                            } else {
                                stringResource(R.string.instagram_status_ready)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (hasProfile) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = stringResource(R.string.instagram_status_connected),
                        tint = accent,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            if (hasProfile) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                        .padding(vertical = 10.dp, horizontal = 14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.metric_followers),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = MetricFormatters.formatCompact(profile?.followers ?: 0),
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.instagram_posts_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = MetricFormatters.formatCompact(mediaCount),
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.instagram_following_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = MetricFormatters.formatCompact(followsCount),
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onConnect,
                        enabled = !isSyncing,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("onboarding_instagram_reconnect_button"),
                    ) {
                        Text(stringResource(R.string.instagram_reconnect))
                    }
                    TextButton(
                        onClick = onDisconnect,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("onboarding_instagram_disconnect_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.youtube_disconnect),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            } else {
                Text(
                    text = stringResource(R.string.instagram_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = onConnect,
                    enabled = !isSyncing,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = Color.White,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("onboarding_instagram_connect_button"),
                ) {
                    if (isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = Color.White,
                        )
                    } else {
                        com.example.ui.components.PlatformLogo(
                            platform = PlatformType.INSTAGRAM,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.instagram_connect),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }

            OutlinedButton(
                onClick = onOpenProfile,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("onboarding_instagram_open_button"),
            ) {
                com.example.ui.components.PlatformLogo(
                    platform = PlatformType.INSTAGRAM,
                    contentDescription = stringResource(R.string.instagram_open_app_cd),
                    tint = accent,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.instagram_open_app))
            }

            if (!profile?.lastError.isNullOrBlank()) {
                InlineWarningBanner(profile?.lastError.orEmpty())
            }
        }
    }
}

@Composable
private fun ConnectedAvatar(
    avatarUrl: String?,
    accent: Color,
    contentDescription: String,
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.16f))
            .border(1.5.dp, accent.copy(alpha = 0.6f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (!avatarUrl.isNullOrBlank()) {
            AsyncImage(
                model = avatarUrl,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape),
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Person,
                contentDescription = contentDescription,
                tint = accent,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun MiniStatsBar(
    viewers: Int,
    followers: Int,
    accent: Color,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
            .padding(vertical = 10.dp, horizontal = 14.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Espectadores",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = MetricFormatters.formatCompact(viewers),
                style = MaterialTheme.typography.titleMedium,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                color = accent,
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Seguidores",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = MetricFormatters.formatCompact(followers),
                style = MaterialTheme.typography.titleMedium,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun InlineWarningBanner(message: String) {
    val platformColors = LocalPlatformColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(platformColors.warning.copy(alpha = 0.12f))
            .padding(10.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.ErrorOutline,
            contentDescription = null,
            tint = platformColors.warning,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = message,
            style = MaterialTheme.typography.labelMedium,
            color = platformColors.warning,
        )
    }
}
