package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.ChannelProfileEntity
import com.example.domain.MetricFormatters
import com.example.domain.PlatformFilter
import com.example.domain.PlatformType
import com.example.ui.theme.LocalPlatformColors
import com.example.ui.theme.MetricNumberStyle

@Composable
fun PlatformFilterSegmentedBar(
    selected: PlatformFilter,
    onSelect: (PlatformFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val platformColors = LocalPlatformColors.current
    val items = listOf(
        Triple(PlatformFilter.ALL, stringResource(R.string.filter_all), platformColors.unified),
        Triple(PlatformFilter.TWITCH, stringResource(R.string.filter_twitch), platformColors.twitch),
        Triple(PlatformFilter.KICK, stringResource(R.string.filter_kick), platformColors.kick),
        Triple(PlatformFilter.YOUTUBE, stringResource(R.string.filter_youtube), platformColors.youtube),
        Triple(PlatformFilter.INSTAGRAM, stringResource(R.string.filter_instagram), platformColors.instagram),
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            items.forEach { (filter, label, accent) ->
                val isSelected = selected == filter
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) accent.copy(alpha = 0.16f) else Color.Transparent,
                    animationSpec = tween(220),
                    label = "filter_bg",
                )
                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(220),
                    label = "filter_text",
                )
                val borderColor by animateColorAsState(
                    targetValue = if (isSelected) accent.copy(alpha = 0.55f) else Color.Transparent,
                    animationSpec = tween(220),
                    label = "filter_border",
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(bgColor)
                        .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                        .clickable { onSelect(filter) }
                        .testTag("filter_${filter.name.lowercase()}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        val platformForTab = when (filter) {
                            PlatformFilter.TWITCH -> PlatformType.TWITCH
                            PlatformFilter.KICK -> PlatformType.KICK
                            PlatformFilter.YOUTUBE -> PlatformType.YOUTUBE
                            PlatformFilter.INSTAGRAM -> PlatformType.INSTAGRAM
                            PlatformFilter.ALL -> null
                        }
                        if (platformForTab != null) {
                            PlatformLogo(
                                platform = platformForTab,
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(12.dp),
                            )
                            Spacer(Modifier.width(3.dp))
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LivePulseBadge(
    isLive: Boolean,
    modifier: Modifier = Modifier,
) {
    val platformColors = LocalPlatformColors.current
    val bg = if (isLive) platformColors.live.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant
    val fg = if (isLive) platformColors.live else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = bg,
        border = if (isLive) BorderStroke(1.dp, platformColors.live.copy(alpha = 0.45f)) else null,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            // Only allocate an infinite transition when actually live to avoid idle GPU/CPU wakeups.
            if (isLive) {
                AnimatedLiveDot(color = fg)
            } else {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .alpha(0.5f)
                        .clip(CircleShape)
                        .background(fg),
                )
            }
            Text(
                text = stringResource(if (isLive) R.string.status_live else R.string.status_offline),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = fg,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun AnimatedLiveDot(color: Color) {
    val infiniteTransition = rememberInfiniteTransition(label = "live_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.28f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_alpha",
    )
    Box(
        modifier = Modifier
            .size(7.dp)
            .alpha(pulseAlpha)
            .clip(CircleShape)
            .background(color),
    )
}

@Composable
fun MetricStatCard(
    label: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp),
                    )
                }
                if (badgeText != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = accentColor.copy(alpha = 0.12f),
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            maxLines = 1,
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MetricNumberStyle,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun PlatformBreakdownCard(
    platform: PlatformType,
    profile: ChannelProfileEntity?,
    avgViewers: Int,
    onQuickRecord: () -> Unit,
    onOpenChannels: () -> Unit,
    modifier: Modifier = Modifier,
    extraStatsLine: String? = null,
    onOpenExternalStudio: (() -> Unit)? = null,
) {
    val platformColors = LocalPlatformColors.current
    val accent = when (platform) {
        PlatformType.TWITCH -> platformColors.twitch
        PlatformType.KICK -> platformColors.kick
        PlatformType.YOUTUBE -> platformColors.youtube
        PlatformType.INSTAGRAM -> platformColors.instagram
    }
    val isConfigured = profile != null && profile.username.isNotBlank()

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
            .clickable { onOpenChannels() }
            .testTag("platform_card_${platform.key.lowercase()}"),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (profile?.isLive == true) accent.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    PlatformAvatarBadge(
                        platform = platform,
                        avatarUrl = profile?.avatarUrl,
                        size = 44.dp,
                        showCornerBadge = true,
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = platform.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                color = accent,
                            )
                            if (profile?.lastSyncedAt ?: 0L > 0L && profile?.lastError.isNullOrBlank()) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                        Text(
                            text = if (isConfigured) {
                                "@${profile?.displayName?.ifBlank { profile.username }}"
                            } else {
                                stringResource(R.string.status_not_connected)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                LivePulseBadge(isLive = profile?.isLive == true)
            }

            if (!profile?.streamTitle.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LiveTv,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = profile?.streamTitle.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                    .padding(vertical = 12.dp, horizontal = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                InlineMetricColumn(
                    label = stringResource(R.string.metric_live_viewers),
                    value = MetricFormatters.formatCompact(profile?.currentViewers ?: 0),
                    valueColor = if (profile?.isLive == true) accent else MaterialTheme.colorScheme.onSurface,
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(34.dp)
                        .background(MaterialTheme.colorScheme.outline),
                )
                InlineMetricColumn(
                    label = stringResource(R.string.metric_avg_viewers),
                    value = MetricFormatters.formatCompact(avgViewers),
                    valueColor = MaterialTheme.colorScheme.onSurface,
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(34.dp)
                        .background(MaterialTheme.colorScheme.outline),
                )
                InlineMetricColumn(
                    label = stringResource(
                        if (platform == PlatformType.YOUTUBE) R.string.metric_subscribers
                        else R.string.metric_followers
                    ),
                    value = MetricFormatters.formatCompact(profile?.followers ?: 0),
                    valueColor = MaterialTheme.colorScheme.onSurface,
                )
            }

            if (!extraStatsLine.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = extraStatsLine,
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = com.example.ui.theme.JetBrainsMonoFontFamily,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }

            if (!profile?.lastError.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(platformColors.warning.copy(alpha = 0.12f))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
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
                        style = MaterialTheme.typography.labelMedium,
                        color = platformColors.warning,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = MetricFormatters.formatRelativeSync(profile?.lastSyncedAt ?: 0L),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onOpenExternalStudio != null) {
                        TextButton(
                            onClick = onOpenExternalStudio,
                            modifier = Modifier.testTag("open_external_${platform.key.lowercase()}"),
                        ) {
                            if (platform == PlatformType.YOUTUBE) {
                                YouTubeStudioLogo(
                                    contentDescription = stringResource(R.string.youtube_studio_cd),
                                    modifier = Modifier.size(16.dp),
                                )
                            } else {
                                PlatformLogo(
                                    platform = platform,
                                    contentDescription = stringResource(R.string.instagram_open_app_cd),
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = stringResource(
                                    if (platform == PlatformType.YOUTUBE) R.string.youtube_open_studio_short
                                    else R.string.instagram_open_app_short
                                ),
                                color = accent,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                    TextButton(
                        onClick = onQuickRecord,
                        modifier = Modifier.testTag("quick_record_${platform.key.lowercase()}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = accent,
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.action_add_snapshot),
                            color = accent,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InlineMetricColumn(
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
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontFamily = com.example.ui.theme.JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 1,
        )
    }
}

@Composable
fun RecordSnapshotDialog(
    initialPlatform: PlatformType,
    currentTwitchFollowers: Int,
    currentKickFollowers: Int,
    currentYouTubeSubscribers: Int,
    currentInstagramFollowers: Int,
    onDismiss: () -> Unit,
    onSave: (PlatformType, Int, Int, String) -> Unit,
) {
    val platformColors = LocalPlatformColors.current
    var selectedPlatform by remember(initialPlatform) { mutableStateOf(initialPlatform) }
    var viewersText by remember { mutableStateOf("") }
    var followersText by remember(
        initialPlatform,
        currentTwitchFollowers,
        currentKickFollowers,
        currentYouTubeSubscribers,
        currentInstagramFollowers,
    ) {
        val seed = when (initialPlatform) {
            PlatformType.TWITCH -> currentTwitchFollowers
            PlatformType.KICK -> currentKickFollowers
            PlatformType.YOUTUBE -> currentYouTubeSubscribers
            PlatformType.INSTAGRAM -> currentInstagramFollowers
        }
        mutableStateOf(if (seed > 0) seed.toString() else "")
    }
    var titleText by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = stringResource(R.string.dialog_record_title),
                style = MaterialTheme.typography.headlineMedium,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.dialog_platform_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PlatformType.entries.forEach { platform ->
                        val accent = when (platform) {
                            PlatformType.TWITCH -> platformColors.twitch
                            PlatformType.KICK -> platformColors.kick
                            PlatformType.YOUTUBE -> platformColors.youtube
                            PlatformType.INSTAGRAM -> platformColors.instagram
                        }
                        val shortLabel = when (platform) {
                            PlatformType.TWITCH -> "TW"
                            PlatformType.KICK -> "Kick"
                            PlatformType.YOUTUBE -> "YT"
                            PlatformType.INSTAGRAM -> "IG"
                        }
                        val isSelected = selectedPlatform == platform
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clickable {
                                    selectedPlatform = platform
                                    val seed = when (platform) {
                                        PlatformType.TWITCH -> currentTwitchFollowers
                                        PlatformType.KICK -> currentKickFollowers
                                        PlatformType.YOUTUBE -> currentYouTubeSubscribers
                                        PlatformType.INSTAGRAM -> currentInstagramFollowers
                                    }
                                    if (followersText.isBlank() && seed > 0) {
                                        followersText = seed.toString()
                                    }
                                }
                                .testTag("dialog_platform_${platform.key.lowercase()}"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) accent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isSelected) accent else MaterialTheme.colorScheme.outline,
                            ),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    PlatformLogo(
                                        platform = platform,
                                        contentDescription = platform.displayName,
                                        tint = if (isSelected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = shortLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = viewersText,
                    onValueChange = {
                        viewersText = it.filter { ch -> ch.isDigit() }
                        errorText = null
                    },
                    label = { Text(stringResource(R.string.dialog_viewers_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_viewers_input"),
                )

                OutlinedTextField(
                    value = followersText,
                    onValueChange = {
                        followersText = it.filter { ch -> ch.isDigit() }
                        errorText = null
                    },
                    label = { Text(stringResource(R.string.dialog_followers_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_followers_input"),
                )

                OutlinedTextField(
                    value = titleText,
                    onValueChange = { titleText = it },
                    label = { Text(stringResource(R.string.dialog_stream_title_label)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_title_input"),
                )

                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("dialog_cancel_button"),
            ) {
                Text(stringResource(R.string.dialog_cancel))
            }
        },
        confirmButton = {
            val validationMsg = stringResource(R.string.validation_numbers)
            Button(
                onClick = {
                    val viewers = viewersText.toIntOrNull()
                    val followers = followersText.toIntOrNull()
                    if (viewers == null || viewers < 0 || followers == null || followers < 0) {
                        errorText = validationMsg
                    } else {
                        onSave(selectedPlatform, viewers, followers, titleText)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = when (selectedPlatform) {
                        PlatformType.TWITCH -> platformColors.twitch
                        PlatformType.KICK -> platformColors.kick
                        PlatformType.YOUTUBE -> platformColors.youtube
                        PlatformType.INSTAGRAM -> platformColors.instagram
                    },
                    contentColor = if (selectedPlatform == PlatformType.KICK) Color(0xFF0A1F06) else Color.White,
                ),
                modifier = Modifier.testTag("dialog_save_button"),
            ) {
                Text(stringResource(R.string.dialog_save))
            }
        },
    )
}
