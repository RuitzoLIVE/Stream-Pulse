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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Sync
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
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
fun PlatformsScreen(
    state: StreamPulseUiState,
    onSaveAndSync: (PlatformType, String) -> Unit,
    onTwitchSignIn: () -> Unit,
    onTwitchLogout: () -> Unit,
    onYouTubeConnect: () -> Unit,
    onYouTubeSync: () -> Unit,
    onYouTubeDisconnect: () -> Unit,
    onOpenYouTubeStudio: () -> Unit,
    onInstagramConnect: () -> Unit,
    onInstagramSync: () -> Unit,
    onInstagramDisconnect: () -> Unit,
    onOpenInstagramProfile: () -> Unit,
    onOpenRecordDialog: (PlatformType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val platformColors = LocalPlatformColors.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column {
                Text(
                    text = stringResource(R.string.platforms_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = stringResource(R.string.platforms_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            ChannelConfigCard(
                platform = PlatformType.TWITCH,
                profile = state.twitchProfile,
                avgViewers = state.summary.twitchAvg,
                accentColor = platformColors.twitch,
                buttonTextColor = Color.White,
                isSyncing = PlatformType.TWITCH in state.syncingPlatforms,
                helperNote = when {
                    state.isTwitchOAuthConnected -> stringResource(R.string.twitch_oauth_connected)
                    state.isTwitchApiReady -> stringResource(R.string.twitch_api_ready)
                    else -> stringResource(R.string.twitch_oauth_missing_client_id)
                },
                isHelperWarning = !state.isTwitchApiReady && !state.isTwitchOAuthConnected,
                isOAuthConnected = state.isTwitchOAuthConnected,
                onOAuthSignIn = onTwitchSignIn,
                onOAuthLogout = onTwitchLogout,
                onSaveAndSync = { username -> onSaveAndSync(PlatformType.TWITCH, username) },
                onQuickRecord = { onOpenRecordDialog(PlatformType.TWITCH) },
            )
        }

        item {
            ChannelConfigCard(
                platform = PlatformType.KICK,
                profile = state.kickProfile,
                avgViewers = state.summary.kickAvg,
                accentColor = platformColors.kick,
                buttonTextColor = Color(0xFF0A1F06),
                isSyncing = PlatformType.KICK in state.syncingPlatforms,
                helperNote = stringResource(R.string.kick_public_hint),
                isHelperWarning = false,
                onSaveAndSync = { username -> onSaveAndSync(PlatformType.KICK, username) },
                onQuickRecord = { onOpenRecordDialog(PlatformType.KICK) },
            )
        }

        item {
            YouTubeConfigCard(
                profile = state.youtubeProfile,
                avgViewers = state.summary.youtubeAvg,
                videoCount = state.youtubeVideoCount,
                totalViews = state.youtubeTotalViews,
                isConnected = state.isYouTubeConnected,
                isSyncing = PlatformType.YOUTUBE in state.syncingPlatforms,
                onConnectWithGoogle = onYouTubeConnect,
                onSync = onYouTubeSync,
                onDisconnect = onYouTubeDisconnect,
                onOpenStudio = onOpenYouTubeStudio,
                onQuickRecord = { onOpenRecordDialog(PlatformType.YOUTUBE) },
            )
        }

        item {
            InstagramConfigCard(
                profile = state.instagramProfile,
                mediaCount = state.instagramMediaCount,
                followsCount = state.instagramFollowsCount,
                reach = state.instagramReach,
                isConnected = state.isInstagramConnected,
                isSyncing = PlatformType.INSTAGRAM in state.syncingPlatforms,
                onConnect = onInstagramConnect,
                onSync = onInstagramSync,
                onDisconnect = onInstagramDisconnect,
                onOpenProfile = onOpenInstagramProfile,
                onQuickRecord = { onOpenRecordDialog(PlatformType.INSTAGRAM) },
            )
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun YouTubeConfigCard(
    profile: ChannelProfileEntity?,
    avgViewers: Int,
    videoCount: Int,
    totalViews: Long,
    isConnected: Boolean,
    isSyncing: Boolean,
    onConnectWithGoogle: () -> Unit,
    onSync: () -> Unit,
    onDisconnect: () -> Unit,
    onOpenStudio: () -> Unit,
    onQuickRecord: () -> Unit,
) {
    val platformColors = LocalPlatformColors.current
    val accentColor = platformColors.youtube

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("platforms_youtube_card"),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (profile?.isLive == true) accentColor.copy(alpha = 0.6f)
            else if (isConnected) accentColor.copy(alpha = 0.4f)
            else MaterialTheme.colorScheme.outline,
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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    com.example.ui.components.PlatformAvatarBadge(
                        platform = PlatformType.YOUTUBE,
                        avatarUrl = profile?.avatarUrl,
                        size = 48.dp,
                        showCornerBadge = true,
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.youtube_label),
                            style = MaterialTheme.typography.titleLarge,
                            color = accentColor,
                        )
                        Text(
                            text = if (profile != null && profile.displayName.isNotBlank()) {
                                "${profile.displayName} · ${MetricFormatters.formatRelativeSync(profile.lastSyncedAt)}"
                            } else {
                                MetricFormatters.formatRelativeSync(profile?.lastSyncedAt ?: 0L)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                LivePulseBadge(isLive = profile?.isLive == true)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                    .padding(vertical = 10.dp, horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                ChannelStatColumn(
                    stringResource(R.string.metric_subscribers),
                    MetricFormatters.formatCompact(profile?.followers ?: 0),
                    accentColor,
                )
                ChannelStatColumn(
                    stringResource(R.string.youtube_total_views_label),
                    MetricFormatters.formatCompactLong(totalViews),
                    MaterialTheme.colorScheme.onSurface,
                )
                ChannelStatColumn(
                    stringResource(R.string.youtube_videos_label),
                    MetricFormatters.formatCompact(videoCount),
                    MaterialTheme.colorScheme.onSurface,
                )
            }

            if (avgViewers > 0 || (profile?.currentViewers ?: 0) > 0) {
                Text(
                    text = "En vivo: ${MetricFormatters.formatCompact(profile?.currentViewers ?: 0)} · AVG: ${MetricFormatters.formatCompact(avgViewers)}",
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onConnectWithGoogle,
                    enabled = !isSyncing,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("platforms_youtube_connect_button"),
                ) {
                    if (isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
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
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            if (isConnected) R.string.youtube_switch_channel
                            else R.string.youtube_connect_google,
                        ),
                    )
                }
                if (isConnected) {
                    OutlinedButton(
                        onClick = onDisconnect,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("platforms_youtube_disconnect_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = stringResource(R.string.youtube_disconnect),
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            if (isConnected) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onSync,
                        enabled = !isSyncing,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("platforms_youtube_sync_button"),
                    ) {
                        Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_sync))
                    }
                    OutlinedButton(
                        onClick = onQuickRecord,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("manual_record_youtube"),
                    ) {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.action_add_snapshot),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onOpenStudio,
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = accentColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("platforms_youtube_studio_button"),
            ) {
                com.example.ui.components.YouTubeStudioLogo(
                    contentDescription = stringResource(R.string.youtube_studio_cd),
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.youtube_open_studio))
            }

            if (!profile?.lastError.isNullOrBlank()) {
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
                        text = profile?.lastError.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = platformColors.warning,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.08f))
                    .padding(10.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(R.string.youtube_api_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun InstagramConfigCard(
    profile: ChannelProfileEntity?,
    mediaCount: Int,
    followsCount: Int,
    reach: Long,
    isConnected: Boolean,
    isSyncing: Boolean,
    onConnect: () -> Unit,
    onSync: () -> Unit,
    onDisconnect: () -> Unit,
    onOpenProfile: () -> Unit,
    onQuickRecord: () -> Unit,
) {
    val platformColors = LocalPlatformColors.current
    val accentColor = platformColors.instagram

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("platforms_instagram_card"),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (profile?.isLive == true) accentColor.copy(alpha = 0.6f)
            else if (isConnected) accentColor.copy(alpha = 0.4f)
            else MaterialTheme.colorScheme.outline,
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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    com.example.ui.components.PlatformAvatarBadge(
                        platform = PlatformType.INSTAGRAM,
                        avatarUrl = profile?.avatarUrl,
                        size = 48.dp,
                        showCornerBadge = true,
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.instagram_label),
                            style = MaterialTheme.typography.titleLarge,
                            color = accentColor,
                        )
                        Text(
                            text = if (profile != null && profile.username.isNotBlank()) {
                                "@${profile.username} · ${MetricFormatters.formatRelativeSync(profile.lastSyncedAt)}"
                            } else {
                                MetricFormatters.formatRelativeSync(profile?.lastSyncedAt ?: 0L)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                LivePulseBadge(isLive = profile?.isLive == true)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                    .padding(vertical = 10.dp, horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                ChannelStatColumn(
                    stringResource(R.string.metric_followers),
                    MetricFormatters.formatCompact(profile?.followers ?: 0),
                    accentColor,
                )
                ChannelStatColumn(
                    stringResource(R.string.instagram_posts_label),
                    MetricFormatters.formatCompact(mediaCount),
                    MaterialTheme.colorScheme.onSurface,
                )
                ChannelStatColumn(
                    stringResource(R.string.instagram_following_label),
                    MetricFormatters.formatCompact(followsCount),
                    MaterialTheme.colorScheme.onSurface,
                )
            }

            if (reach > 0L || (profile?.currentViewers ?: 0) > 0) {
                val statsLine = buildList {
                    if (reach > 0L) {
                        add("${stringResource(R.string.instagram_reach_label)}: ${MetricFormatters.formatCompactLong(reach)}")
                    }
                    if ((profile?.currentViewers ?: 0) > 0) {
                        add("En vivo: ${MetricFormatters.formatCompact(profile?.currentViewers ?: 0)}")
                    }
                }.joinToString(" · ")
                Text(
                    text = statsLine,
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onConnect,
                    enabled = !isSyncing,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("platforms_instagram_connect_button"),
                ) {
                    if (isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White,
                        )
                    } else {
                        com.example.ui.components.PlatformLogo(
                            platform = PlatformType.INSTAGRAM,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            if (isConnected) R.string.instagram_reconnect
                            else R.string.instagram_connect,
                        ),
                    )
                }
                if (isConnected) {
                    OutlinedButton(
                        onClick = onDisconnect,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("platforms_instagram_disconnect_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = stringResource(R.string.youtube_disconnect),
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            if (isConnected) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onSync,
                        enabled = !isSyncing,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("platforms_instagram_sync_button"),
                    ) {
                        Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_sync))
                    }
                    OutlinedButton(
                        onClick = onQuickRecord,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("manual_record_instagram"),
                    ) {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.action_add_snapshot),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onOpenProfile,
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = accentColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("platforms_instagram_open_button"),
            ) {
                com.example.ui.components.PlatformLogo(
                    platform = PlatformType.INSTAGRAM,
                    contentDescription = stringResource(R.string.instagram_open_app_cd),
                    tint = accentColor,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.instagram_open_app))
            }

            if (!profile?.lastError.isNullOrBlank()) {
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
                        text = profile?.lastError.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = platformColors.warning,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.08f))
                    .padding(10.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(R.string.instagram_api_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ChannelConfigCard(
    platform: PlatformType,
    profile: ChannelProfileEntity?,
    avgViewers: Int,
    accentColor: Color,
    buttonTextColor: Color,
    isSyncing: Boolean,
    helperNote: String,
    isHelperWarning: Boolean,
    isOAuthConnected: Boolean = false,
    onOAuthSignIn: (() -> Unit)? = null,
    onOAuthLogout: (() -> Unit)? = null,
    onSaveAndSync: (String) -> Unit,
    onQuickRecord: () -> Unit,
) {
    val platformColors = LocalPlatformColors.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var usernameInput by remember(profile?.username) {
        mutableStateOf(profile?.username.orEmpty())
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (profile?.isLive == true) accentColor.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline,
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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    com.example.ui.components.PlatformAvatarBadge(
                        platform = platform,
                        avatarUrl = profile?.avatarUrl,
                        size = 48.dp,
                        showCornerBadge = true,
                    )
                    Column {
                        Text(
                            text = platform.displayName,
                            style = MaterialTheme.typography.titleLarge,
                            color = accentColor,
                        )
                        Text(
                            text = MetricFormatters.formatRelativeSync(profile?.lastSyncedAt ?: 0L),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                LivePulseBadge(isLive = profile?.isLive == true)
            }

            // Stats snapshot bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                    .padding(vertical = 10.dp, horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                ChannelStatColumn("Espectadores", MetricFormatters.formatCompact(profile?.currentViewers ?: 0), accentColor)
                ChannelStatColumn("AVG", MetricFormatters.formatCompact(avgViewers), MaterialTheme.colorScheme.onSurface)
                ChannelStatColumn("Seguidores", MetricFormatters.formatCompact(profile?.followers ?: 0), MaterialTheme.colorScheme.onSurface)
            }

            if (onOAuthSignIn != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = onOAuthSignIn,
                        enabled = !isSyncing,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentColor,
                            contentColor = buttonTextColor,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("platforms_twitch_signin_button"),
                    ) {
                        com.example.ui.components.PlatformLogo(
                            platform = platform,
                            contentDescription = null,
                            tint = buttonTextColor,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(
                                if (isOAuthConnected) R.string.twitch_switch_account
                                else R.string.twitch_sign_in,
                            ),
                        )
                    }
                    if (isOAuthConnected && onOAuthLogout != null) {
                        OutlinedButton(
                            onClick = onOAuthLogout,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("platforms_twitch_logout_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = stringResource(R.string.twitch_sign_out),
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = usernameInput,
                onValueChange = { usernameInput = it },
                label = { Text(stringResource(R.string.channel_username_hint)) },
                placeholder = {
                    Text(if (platform == PlatformType.TWITCH) "ej. ibai o url de tu canal" else "ej. westcol")
                },
                prefix = { Text("@") },
                trailingIcon = {
                    if (usernameInput.isNotEmpty()) {
                        IconButton(
                            onClick = { usernameInput = "" },
                            modifier = Modifier.testTag("clear_username_${platform.key.lowercase()}"),
                        ) {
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
                        if (!isSyncing) onSaveAndSync(usernameInput)
                    },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("username_input_${platform.key.lowercase()}"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = {
                        keyboardController?.hide()
                        onSaveAndSync(usernameInput)
                    },
                    enabled = !isSyncing,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = buttonTextColor,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("save_sync_${platform.key.lowercase()}"),
                ) {
                    if (isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = buttonTextColor,
                        )
                    } else {
                        Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.save_and_sync))
                }
                OutlinedButton(
                    onClick = onQuickRecord,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("manual_record_${platform.key.lowercase()}"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }

            // Last error if any
            if (!profile?.lastError.isNullOrBlank()) {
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
                        text = profile?.lastError.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = platformColors.warning,
                    )
                }
            }

            // API info banner
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (isHelperWarning) MaterialTheme.colorScheme.surfaceVariant
                        else accentColor.copy(alpha = 0.08f),
                    )
                    .padding(10.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = if (isHelperWarning) Icons.Rounded.Info else Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = if (isHelperWarning) MaterialTheme.colorScheme.onSurfaceVariant else accentColor,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = helperNote,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ChannelStatColumn(
    label: String,
    value: String,
    valueColor: Color,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            color = valueColor,
        )
    }
}
