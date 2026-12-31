package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.firebase.StreamSnapshotRecord
import com.example.domain.HistoryRange
import com.example.domain.MetricFormatters
import com.example.domain.PlatformFilter
import com.example.domain.PlatformType
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalPlatformColors
import kotlin.math.roundToInt

@Composable
fun AudienceShareCard(
    twitchValue: Int,
    kickValue: Int,
    youtubeValue: Int,
    instagramValue: Int,
    isFollowerFallback: Boolean,
    modifier: Modifier = Modifier,
) {
    val platformColors = LocalPlatformColors.current
    val sum = twitchValue + kickValue + youtubeValue + instagramValue
    val total = sum.coerceAtLeast(1)
    val rawTwitchShare = if (sum == 0) 0.25f else twitchValue.toFloat() / total.toFloat()
    val rawKickShare = if (sum == 0) 0.25f else kickValue.toFloat() / total.toFloat()
    val rawYouTubeShare = if (sum == 0) 0.25f else youtubeValue.toFloat() / total.toFloat()
    val animatedTwitch by animateFloatAsState(
        targetValue = rawTwitchShare.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 420),
        label = "audience_share_twitch",
    )
    val animatedKick by animateFloatAsState(
        targetValue = rawKickShare.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 420),
        label = "audience_share_kick",
    )
    val animatedYouTube by animateFloatAsState(
        targetValue = rawYouTubeShare.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 420),
        label = "audience_share_youtube",
    )
    val twitchPercent = if (sum == 0) 0 else (rawTwitchShare * 100f).roundToInt()
    val kickPercent = if (sum == 0) 0 else (rawKickShare * 100f).roundToInt()
    val youtubePercent = if (sum == 0) 0 else (rawYouTubeShare * 100f).roundToInt()
    val instagramPercent = if (sum == 0) 0 else (100 - twitchPercent - kickPercent - youtubePercent).coerceAtLeast(0)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.section_audience_share),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = if (isFollowerFallback) "Seguidores / Subs" else "Espectadores",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(14.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(RoundedCornerShape(999.dp)),
            ) {
                val width = size.width
                val height = size.height
                if (sum == 0) {
                    drawRect(
                        color = Color(0xFF253044),
                        size = size,
                    )
                } else {
                    val twitchW = width * animatedTwitch
                    val kickW = width * animatedKick
                    val ytW = width * animatedYouTube
                    val igW = (width - twitchW - kickW - ytW).coerceAtLeast(0f)
                    if (twitchW > 0f) {
                        drawRect(
                            color = platformColors.twitch,
                            topLeft = Offset.Zero,
                            size = androidx.compose.ui.geometry.Size(twitchW, height),
                        )
                    }
                    if (kickW > 0f) {
                        drawRect(
                            color = platformColors.kick,
                            topLeft = Offset(twitchW, 0f),
                            size = androidx.compose.ui.geometry.Size(kickW, height),
                        )
                    }
                    if (ytW > 0f) {
                        drawRect(
                            color = platformColors.youtube,
                            topLeft = Offset(twitchW + kickW, 0f),
                            size = androidx.compose.ui.geometry.Size(ytW, height),
                        )
                    }
                    if (igW > 0f) {
                        drawRect(
                            color = platformColors.instagram,
                            topLeft = Offset(twitchW + kickW + ytW, 0f),
                            size = androidx.compose.ui.geometry.Size(igW, height),
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                LegendShareItem(
                    label = "Twitch",
                    percent = twitchPercent,
                    value = MetricFormatters.formatCompact(twitchValue),
                    color = platformColors.twitch,
                    platform = PlatformType.TWITCH,
                )
                LegendShareItem(
                    label = "Kick",
                    percent = kickPercent,
                    value = MetricFormatters.formatCompact(kickValue),
                    color = platformColors.kick,
                    platform = PlatformType.KICK,
                    alignEnd = true,
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                LegendShareItem(
                    label = "YouTube",
                    percent = youtubePercent,
                    value = MetricFormatters.formatCompact(youtubeValue),
                    color = platformColors.youtube,
                    platform = PlatformType.YOUTUBE,
                )
                LegendShareItem(
                    label = "Instagram",
                    percent = instagramPercent,
                    value = MetricFormatters.formatCompact(instagramValue),
                    color = platformColors.instagram,
                    platform = PlatformType.INSTAGRAM,
                    alignEnd = true,
                )
            }
        }
    }
}

@Composable
private fun LegendShareItem(
    label: String,
    percent: Int,
    value: String,
    color: Color,
    platform: PlatformType,
    alignEnd: Boolean = false,
) {
    Column(horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (!alignEnd) {
                PlatformLogo(
                    platform = platform,
                    contentDescription = null,
                    tint = if (platform == PlatformType.YOUTUBE || platform == PlatformType.INSTAGRAM) null else color,
                    modifier = Modifier.size(12.dp),
                )
                Spacer(Modifier.width(5.dp))
            }
            Text(
                text = "$label · $percent%",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (alignEnd) {
                Spacer(Modifier.width(5.dp))
                PlatformLogo(
                    platform = platform,
                    contentDescription = null,
                    tint = if (platform == PlatformType.YOUTUBE || platform == PlatformType.INSTAGRAM) null else color,
                    modifier = Modifier.size(12.dp),
                )
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            fontFamily = JetBrainsMonoFontFamily,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun ViewerTrendChartCard(
    snapshots: List<StreamSnapshotRecord>,
    filter: PlatformFilter,
    selectedRange: HistoryRange,
    avgReference: Int,
    peakViewers: Int,
    onSelectRange: (HistoryRange) -> Unit,
    modifier: Modifier = Modifier,
) {
    val platformColors = LocalPlatformColors.current
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
    // Memoize sorting, series splitting, and scale calculation to avoid main-thread churn while scrolling.
    val chartData = remember(snapshots, avgReference) {
        val ordered = snapshots.sortedBy { it.timestamp }
        val maxValue = maxOf(
            ordered.maxOfOrNull { it.viewers } ?: 10,
            avgReference,
            10,
        ).toFloat() * 1.15f
        ChartSeriesData(
            ordered = ordered,
            twitchPoints = ordered.filter { it.platform == PlatformType.TWITCH.key },
            kickPoints = ordered.filter { it.platform == PlatformType.KICK.key },
            youtubePoints = ordered.filter { it.platform == PlatformType.YOUTUBE.key },
            instagramPoints = ordered.filter { it.platform == PlatformType.INSTAGRAM.key },
            maxValue = maxValue,
        )
    }
    val ordered = chartData.ordered
    val twitchPoints = chartData.twitchPoints
    val kickPoints = chartData.kickPoints
    val youtubePoints = chartData.youtubePoints
    val instagramPoints = chartData.instagramPoints
    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f) }
    val linePath = remember { Path() }
    val fillPath = remember { Path() }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.section_viewer_trend),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${stringResource(R.string.peak_label)}: ${MetricFormatters.formatFull(peakViewers)} · AVG: ${MetricFormatters.formatFull(avgReference)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = platformColors.unified,
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val rangeOptions = listOf(
                    HistoryRange.LAST_7 to stringResource(R.string.range_7),
                    HistoryRange.LAST_30 to stringResource(R.string.range_30),
                    HistoryRange.ALL to stringResource(R.string.range_all),
                )
                rangeOptions.forEach { (range, label) ->
                    val isSelected = selectedRange == range
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .clickable { onSelectRange(range) }
                            .padding(vertical = 6.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isSelected) platformColors.unified.copy(alpha = 0.16f)
                                else MaterialTheme.colorScheme.surfaceVariant,
                            )
                            .padding(horizontal = 12.dp)
                            .testTag("range_${range.name.lowercase()}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSelected) platformColors.unified else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            if (ordered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                        .padding(20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.empty_chart_message),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                val maxValue = chartData.maxValue

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(175.dp),
                ) {
                    val w = size.width
                    val h = size.height
                    val topPad = 10.dp.toPx()
                    val bottomPad = 10.dp.toPx()
                    val usableH = (h - topPad - bottomPad).coerceAtLeast(1f)
                    val strokePx = 2.6.dp.toPx()
                    val dotRadius = 3.5.dp.toPx()
                    val gridStrokePx = 1.dp.toPx()

                    // Horizontal guide lines
                    for (i in 0..3) {
                        val y = topPad + (usableH / 3f) * i
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = gridStrokePx,
                        )
                    }

                    // AVG dashed reference line
                    if (avgReference > 0) {
                        val avgY = topPad + usableH * (1f - (avgReference.toFloat() / maxValue).coerceIn(0f, 1f))
                        drawLine(
                            color = platformColors.unified.copy(alpha = 0.85f),
                            start = Offset(0f, avgY),
                            end = Offset(w, avgY),
                            strokeWidth = 1.5.dp.toPx(),
                            pathEffect = dashEffect,
                        )
                    }

                    fun drawSeries(points: List<StreamSnapshotRecord>, color: Color, drawArea: Boolean) {
                        if (points.isEmpty()) return
                        val coords = points.mapIndexed { idx, snap ->
                            val x = if (points.size == 1) w / 2f
                            else (idx.toFloat() / (points.size - 1).toFloat()) * w
                            val y = topPad + usableH * (1f - (snap.viewers.toFloat() / maxValue).coerceIn(0f, 1f))
                            Offset(x, y)
                        }
                        if (coords.size >= 2) {
                            linePath.reset()
                            linePath.moveTo(coords.first().x, coords.first().y)
                            for (i in 1 until coords.size) {
                                val prev = coords[i - 1]
                                val curr = coords[i]
                                val cx = (prev.x + curr.x) / 2f
                                linePath.cubicTo(cx, prev.y, cx, curr.y, curr.x, curr.y)
                            }
                            if (drawArea) {
                                fillPath.reset()
                                fillPath.addPath(linePath)
                                fillPath.lineTo(coords.last().x, topPad + usableH)
                                fillPath.lineTo(coords.first().x, topPad + usableH)
                                fillPath.close()
                                drawPath(
                                    path = fillPath,
                                    brush = Brush.verticalGradient(
                                        colors = listOf(color.copy(alpha = 0.22f), Color.Transparent),
                                        startY = topPad,
                                        endY = topPad + usableH,
                                    ),
                                )
                            }
                            drawPath(
                                path = linePath,
                                color = color,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round),
                            )
                        }
                        coords.forEach { pt ->
                            drawCircle(color = color, radius = dotRadius, center = pt)
                        }
                    }

                    when (filter) {
                        PlatformFilter.ALL -> {
                            drawSeries(twitchPoints, platformColors.twitch, drawArea = true)
                            drawSeries(kickPoints, platformColors.kick, drawArea = true)
                            drawSeries(youtubePoints, platformColors.youtube, drawArea = true)
                            drawSeries(instagramPoints, platformColors.instagram, drawArea = true)
                        }
                        PlatformFilter.TWITCH -> drawSeries(twitchPoints, platformColors.twitch, drawArea = true)
                        PlatformFilter.KICK -> drawSeries(kickPoints, platformColors.kick, drawArea = true)
                        PlatformFilter.YOUTUBE -> drawSeries(youtubePoints, platformColors.youtube, drawArea = true)
                        PlatformFilter.INSTAGRAM -> drawSeries(instagramPoints, platformColors.instagram, drawArea = true)
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = MetricFormatters.formatShortDate(ordered.first().timestamp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (filter == PlatformFilter.ALL || filter == PlatformFilter.TWITCH) {
                            MiniDotLegend("TW", platformColors.twitch)
                        }
                        if (filter == PlatformFilter.ALL || filter == PlatformFilter.KICK) {
                            MiniDotLegend("Kick", platformColors.kick)
                        }
                        if (filter == PlatformFilter.ALL || filter == PlatformFilter.YOUTUBE) {
                            MiniDotLegend("YT", platformColors.youtube)
                        }
                        if (filter == PlatformFilter.ALL || filter == PlatformFilter.INSTAGRAM) {
                            MiniDotLegend("IG", platformColors.instagram)
                        }
                        MiniDotLegend("AVG", platformColors.unified)
                    }
                    Text(
                        text = MetricFormatters.formatShortDate(ordered.last().timestamp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniDotLegend(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private data class ChartSeriesData(
    val ordered: List<StreamSnapshotRecord>,
    val twitchPoints: List<StreamSnapshotRecord>,
    val kickPoints: List<StreamSnapshotRecord>,
    val youtubePoints: List<StreamSnapshotRecord>,
    val instagramPoints: List<StreamSnapshotRecord>,
    val maxValue: Float,
)
