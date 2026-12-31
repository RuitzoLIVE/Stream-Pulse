package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.HistoryRange
import com.example.domain.MetricFormatters
import com.example.domain.PlatformFilter
import com.example.domain.PlatformType
import com.example.ui.StreamPulseUiState
import com.example.ui.components.AudienceShareCard
import com.example.ui.components.LivePulseBadge
import com.example.ui.components.MetricStatCard
import com.example.ui.components.PlatformBreakdownCard
import com.example.ui.components.PlatformFilterSegmentedBar
import com.example.ui.components.ViewerTrendChartCard
import com.example.ui.theme.LocalPlatformColors
import com.example.ui.theme.MetricHeroStyle

@Composable
fun DashboardScreen(
    state: StreamPulseUiState,
    onSelectFilter: (PlatformFilter) -> Unit,
    onSelectRange: (HistoryRange) -> Unit,
    onSyncAll: () -> Unit,
    onOpenRecordDialog: (PlatformType) -> Unit,
    onNavigateToChannels: () -> Unit,
    onOpenYouTubeStudio: () -> Unit,
    onOpenInstagramProfile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val platformColors = LocalPlatformColors.current
    val summary = state.summary
    val isAnyLive = when (state.selectedFilter) {
        PlatformFilter.ALL -> summary.twitchLive || summary.kickLive || summary.youtubeLive || summary.instagramLive
        PlatformFilter.TWITCH -> summary.twitchLive
        PlatformFilter.KICK -> summary.kickLive
        PlatformFilter.YOUTUBE -> summary.youtubeLive
        PlatformFilter.INSTAGRAM -> summary.instagramLive
    }
    val activeAccent = when (state.selectedFilter) {
        PlatformFilter.ALL -> platformColors.unified
        PlatformFilter.TWITCH -> platformColors.twitch
        PlatformFilter.KICK -> platformColors.kick
        PlatformFilter.YOUTUBE -> platformColors.youtube
        PlatformFilter.INSTAGRAM -> platformColors.instagram
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Header Row
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, activeAccent.copy(alpha = 0.45f)),
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            com.example.ui.components.StreamPulseLogo(
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.dashboard_title),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "${stringResource(R.string.dashboard_subtitle)} · ${MetricFormatters.formatRelativeSync(summary.lastSyncedAt)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
                IconButton(
                    onClick = onSyncAll,
                    enabled = !state.isSyncing,
                    modifier = Modifier.testTag("sync_all_button"),
                ) {
                    if (state.isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp,
                            color = activeAccent,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.action_sync),
                            tint = activeAccent,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }
        }

        // Segmented Filter Bar
        item {
            PlatformFilterSegmentedBar(
                selected = state.selectedFilter,
                onSelect = onSelectFilter,
            )
        }

        // Hero Unified Viewers Card with Atmospheric Generated Art
        item {
            HeroViewersCard(
                viewers = summary.viewers,
                isLive = isAnyLive,
                filter = state.selectedFilter,
                twitchViewers = summary.twitchViewers,
                kickViewers = summary.kickViewers,
                youtubeViewers = summary.youtubeViewers,
                instagramViewers = summary.instagramViewers,
                accentColor = activeAccent,
                onRecord = {
                    val defaultPlatform = when (state.selectedFilter) {
                        PlatformFilter.KICK -> PlatformType.KICK
                        PlatformFilter.YOUTUBE -> PlatformType.YOUTUBE
                        PlatformFilter.INSTAGRAM -> PlatformType.INSTAGRAM
                        else -> PlatformType.TWITCH
                    }
                    onOpenRecordDialog(defaultPlatform)
                },
            )
        }

        // Dual KPI Grid: AVG + Followers
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MetricStatCard(
                    label = stringResource(R.string.metric_avg_viewers),
                    value = MetricFormatters.formatCompact(summary.avgViewers),
                    subtitle = "${summary.snapshotCount} ${stringResource(R.string.sessions_label).lowercase()}",
                    icon = Icons.AutoMirrored.Rounded.TrendingUp,
                    accentColor = platformColors.unified,
                    badgeText = if (summary.peakViewers > 0) "Pico ${MetricFormatters.formatCompact(summary.peakViewers)}" else null,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("kpi_avg_card"),
                )
                MetricStatCard(
                    label = stringResource(
                        if (state.selectedFilter == PlatformFilter.YOUTUBE) R.string.metric_subscribers
                        else R.string.metric_followers
                    ),
                    value = MetricFormatters.formatCompact(summary.followers),
                    subtitle = MetricFormatters.formatFull(summary.followers),
                    icon = Icons.Rounded.Group,
                    accentColor = when (state.selectedFilter) {
                        PlatformFilter.YOUTUBE -> platformColors.youtube
                        PlatformFilter.INSTAGRAM -> platformColors.instagram
                        else -> platformColors.kick
                    },
                    badgeText = if (summary.followerDelta != 0) MetricFormatters.formatDelta(summary.followerDelta) else null,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("kpi_followers_card"),
                )
            }
        }

        // Onboarding Empty Hero when nothing linked or recorded yet
        if (!state.hasAnyData) {
            item {
                AnimatedVisibility(visible = true, enter = fadeIn()) {
                    EmptyDashboardCallout(
                        onConnect = onNavigateToChannels,
                        onRecordManual = { onOpenRecordDialog(PlatformType.TWITCH) },
                    )
                }
            }
        }

        // Audience Share Bar (shown in Unified view)
        if (state.selectedFilter == PlatformFilter.ALL && state.hasAnyData) {
            item {
                val useFollowers = summary.twitchViewers + summary.kickViewers + summary.youtubeViewers + summary.instagramViewers == 0
                AudienceShareCard(
                    twitchValue = if (useFollowers) summary.twitchFollowers else summary.twitchViewers,
                    kickValue = if (useFollowers) summary.kickFollowers else summary.kickViewers,
                    youtubeValue = if (useFollowers) summary.youtubeFollowers else summary.youtubeViewers,
                    instagramValue = if (useFollowers) summary.instagramFollowers else summary.instagramViewers,
                    isFollowerFallback = useFollowers,
                )
            }
        }

        // Trend Line / Area Chart
        item {
            ViewerTrendChartCard(
                snapshots = state.filteredSnapshots,
                filter = state.selectedFilter,
                selectedRange = state.selectedRange,
                avgReference = summary.avgViewers,
                peakViewers = summary.peakViewers,
                onSelectRange = onSelectRange,
            )
        }

        // Section Header: Platforms
        item {
            Text(
                text = stringResource(R.string.section_platform_comparison),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        if (state.selectedFilter == PlatformFilter.ALL || state.selectedFilter == PlatformFilter.TWITCH) {
            item(key = "card_twitch") {
                PlatformBreakdownCard(
                    platform = PlatformType.TWITCH,
                    profile = state.twitchProfile,
                    avgViewers = summary.twitchAvg,
                    onQuickRecord = { onOpenRecordDialog(PlatformType.TWITCH) },
                    onOpenChannels = onNavigateToChannels,
                )
            }
        }

        if (state.selectedFilter == PlatformFilter.ALL || state.selectedFilter == PlatformFilter.KICK) {
            item(key = "card_kick") {
                PlatformBreakdownCard(
                    platform = PlatformType.KICK,
                    profile = state.kickProfile,
                    avgViewers = summary.kickAvg,
                    onQuickRecord = { onOpenRecordDialog(PlatformType.KICK) },
                    onOpenChannels = onNavigateToChannels,
                )
            }
        }

        if (state.selectedFilter == PlatformFilter.ALL || state.selectedFilter == PlatformFilter.YOUTUBE) {
            item(key = "card_youtube") {
                val extraLine = if (state.youtubeVideoCount > 0 || state.youtubeTotalViews > 0L) {
                    "${MetricFormatters.formatCompactLong(state.youtubeTotalViews)} vistas · ${MetricFormatters.formatCompact(state.youtubeVideoCount)} videos"
                } else {
                    null
                }
                PlatformBreakdownCard(
                    platform = PlatformType.YOUTUBE,
                    profile = state.youtubeProfile,
                    avgViewers = summary.youtubeAvg,
                    extraStatsLine = extraLine,
                    onOpenExternalStudio = onOpenYouTubeStudio,
                    onQuickRecord = { onOpenRecordDialog(PlatformType.YOUTUBE) },
                    onOpenChannels = onNavigateToChannels,
                )
            }
        }

        if (state.selectedFilter == PlatformFilter.ALL || state.selectedFilter == PlatformFilter.INSTAGRAM) {
            item(key = "card_instagram") {
                val extraParts = buildList {
                    if (state.instagramMediaCount > 0) {
                        add("${MetricFormatters.formatCompact(state.instagramMediaCount)} posts")
                    }
                    if (state.instagramReach > 0L) {
                        add("${MetricFormatters.formatCompactLong(state.instagramReach)} alcance/día")
                    }
                }
                PlatformBreakdownCard(
                    platform = PlatformType.INSTAGRAM,
                    profile = state.instagramProfile,
                    avgViewers = summary.instagramAvg,
                    extraStatsLine = extraParts.takeIf { it.isNotEmpty() }?.joinToString(" · "),
                    onOpenExternalStudio = onOpenInstagramProfile,
                    onQuickRecord = { onOpenRecordDialog(PlatformType.INSTAGRAM) },
                    onOpenChannels = onNavigateToChannels,
                )
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun HeroViewersCard(
    viewers: Int,
    isLive: Boolean,
    filter: PlatformFilter,
    twitchViewers: Int,
    kickViewers: Int,
    youtubeViewers: Int,
    instagramViewers: Int,
    accentColor: Color,
    onRecord: () -> Unit,
) {
    val platformColors = LocalPlatformColors.current
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_unified_1798632957792)
    } else {
        null
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hero_viewers_card"),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            AsyncImage(
                model = R.drawable.img_hero_unified_1798632957792,
                contentDescription = null,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(24.dp)),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xE00A0D12),
                                Color(0x990A0D12),
                                Color(0x260A0D12),
                            ),
                        ),
                    ),
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Visibility,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.metric_live_viewers).uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFDDE5F0),
                        )
                    }
                    LivePulseBadge(isLive = isLive)
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    text = MetricFormatters.formatFull(viewers),
                    style = MetricHeroStyle,
                    color = Color.White,
                    maxLines = 1,
                )

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (filter == PlatformFilter.ALL || filter == PlatformFilter.TWITCH) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                com.example.ui.components.PlatformLogo(
                                    platform = PlatformType.TWITCH,
                                    contentDescription = null,
                                    tint = platformColors.onTwitchContainer,
                                    modifier = Modifier.size(11.dp),
                                )
                                Text(
                                    text = MetricFormatters.formatCompact(twitchViewers),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = platformColors.onTwitchContainer,
                                )
                            }
                        }
                        if (filter == PlatformFilter.ALL || filter == PlatformFilter.KICK) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                com.example.ui.components.PlatformLogo(
                                    platform = PlatformType.KICK,
                                    contentDescription = null,
                                    tint = platformColors.kick,
                                    modifier = Modifier.size(11.dp),
                                )
                                Text(
                                    text = MetricFormatters.formatCompact(kickViewers),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = platformColors.kick,
                                )
                            }
                        }
                        if (filter == PlatformFilter.ALL || filter == PlatformFilter.YOUTUBE) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                com.example.ui.components.PlatformLogo(
                                    platform = PlatformType.YOUTUBE,
                                    contentDescription = null,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = MetricFormatters.formatCompact(youtubeViewers),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = platformColors.onYouTubeContainer,
                                )
                            }
                        }
                        if (filter == PlatformFilter.ALL || filter == PlatformFilter.INSTAGRAM) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                com.example.ui.components.PlatformLogo(
                                    platform = PlatformType.INSTAGRAM,
                                    contentDescription = null,
                                    tint = platformColors.onInstagramContainer,
                                    modifier = Modifier.size(12.dp),
                                )
                                Text(
                                    text = MetricFormatters.formatCompact(instagramViewers),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = platformColors.onInstagramContainer,
                                )
                            }
                        }
                    }
                    Surface(
                        onClick = onRecord,
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xCC18202E),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f)),
                        modifier = Modifier.testTag("hero_record_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.action_add_snapshot),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyDashboardCallout(
    onConnect: () -> Unit,
    onRecordManual: () -> Unit,
) {
    val platformColors = LocalPlatformColors.current
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_onboarding_channels_1798632958056)
    } else {
        null
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AsyncImage(
                model = R.drawable.img_onboarding_channels_1798632958056,
                contentDescription = stringResource(R.string.empty_dashboard_title),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(16.dp)),
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.empty_dashboard_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.empty_dashboard_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onConnect,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("empty_connect_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = platformColors.twitch,
                        contentColor = Color.White,
                    ),
                ) {
                    Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_connect_channels))
                }
                OutlinedButton(
                    onClick = onRecordManual,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("empty_manual_button"),
                ) {
                    Text(stringResource(R.string.action_add_snapshot))
                }
            }
        }
    }
}
