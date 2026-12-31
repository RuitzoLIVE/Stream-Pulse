package com.example.domain

import com.example.data.firebase.StreamSnapshotRecord
import com.example.data.local.ChannelProfileEntity
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

enum class PlatformType(val key: String, val displayName: String) {
    TWITCH("TWITCH", "Twitch"),
    KICK("KICK", "Kick"),
    YOUTUBE("YOUTUBE", "YouTube"),
    INSTAGRAM("INSTAGRAM", "Instagram");

    companion object {
        fun fromKey(key: String): PlatformType =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: TWITCH
    }
}

enum class PlatformFilter {
    ALL, TWITCH, KICK, YOUTUBE, INSTAGRAM
}

enum class HistoryRange(val limit: Int?) {
    LAST_7(7),
    LAST_30(30),
    ALL(null)
}

data class UnifiedMetricsSummary(
    val viewers: Int = 0,
    val avgViewers: Int = 0,
    val followers: Int = 0,
    val peakViewers: Int = 0,
    val twitchViewers: Int = 0,
    val kickViewers: Int = 0,
    val youtubeViewers: Int = 0,
    val instagramViewers: Int = 0,
    val twitchAvg: Int = 0,
    val kickAvg: Int = 0,
    val youtubeAvg: Int = 0,
    val instagramAvg: Int = 0,
    val twitchFollowers: Int = 0,
    val kickFollowers: Int = 0,
    val youtubeFollowers: Int = 0,
    val instagramFollowers: Int = 0,
    val twitchLive: Boolean = false,
    val kickLive: Boolean = false,
    val youtubeLive: Boolean = false,
    val instagramLive: Boolean = false,
    val viewerShareTwitch: Float = 0.25f,
    val viewerShareKick: Float = 0.25f,
    val viewerShareYouTube: Float = 0.25f,
    val viewerShareInstagram: Float = 0.25f,
    val followerShareTwitch: Float = 0.25f,
    val followerShareKick: Float = 0.25f,
    val followerShareYouTube: Float = 0.25f,
    val followerShareInstagram: Float = 0.25f,
    val followerDelta: Int = 0,
    val snapshotCount: Int = 0,
    val lastSyncedAt: Long = 0L,
)

object MetricsCalculator {
    fun compute(
        profiles: List<ChannelProfileEntity>,
        allSnapshots: List<StreamSnapshotRecord>,
        filter: PlatformFilter,
        range: HistoryRange,
    ): UnifiedMetricsSummary {
        val twitchProfile = profiles.firstOrNull { it.platform == PlatformType.TWITCH.key }
        val kickProfile = profiles.firstOrNull { it.platform == PlatformType.KICK.key }
        val youtubeProfile = profiles.firstOrNull { it.platform == PlatformType.YOUTUBE.key }
        val instagramProfile = profiles.firstOrNull { it.platform == PlatformType.INSTAGRAM.key }

        val twitchSnapshotsAll = allSnapshots.filter { it.platform == PlatformType.TWITCH.key }
        val kickSnapshotsAll = allSnapshots.filter { it.platform == PlatformType.KICK.key }
        val youtubeSnapshotsAll = allSnapshots.filter { it.platform == PlatformType.YOUTUBE.key }
        val instagramSnapshotsAll = allSnapshots.filter { it.platform == PlatformType.INSTAGRAM.key }

        val twitchSnapshots = range.limit?.let { twitchSnapshotsAll.take(it) } ?: twitchSnapshotsAll
        val kickSnapshots = range.limit?.let { kickSnapshotsAll.take(it) } ?: kickSnapshotsAll
        val youtubeSnapshots = range.limit?.let { youtubeSnapshotsAll.take(it) } ?: youtubeSnapshotsAll
        val instagramSnapshots = range.limit?.let { instagramSnapshotsAll.take(it) } ?: instagramSnapshotsAll

        val twitchAvg = calculateAvgViewers(twitchSnapshots)
        val kickAvg = calculateAvgViewers(kickSnapshots)
        val youtubeAvg = calculateAvgViewers(youtubeSnapshots)
        val instagramAvg = calculateAvgViewers(instagramSnapshots)

        val twitchViewers = twitchProfile?.currentViewers ?: 0
        val kickViewers = kickProfile?.currentViewers ?: 0
        val youtubeViewers = youtubeProfile?.currentViewers ?: 0
        val instagramViewers = instagramProfile?.currentViewers ?: 0
        val twitchFollowers = twitchProfile?.followers ?: 0
        val kickFollowers = kickProfile?.followers ?: 0
        val youtubeFollowers = youtubeProfile?.followers ?: 0
        val instagramFollowers = instagramProfile?.followers ?: 0

        val viewers = when (filter) {
            PlatformFilter.ALL -> twitchViewers + kickViewers + youtubeViewers + instagramViewers
            PlatformFilter.TWITCH -> twitchViewers
            PlatformFilter.KICK -> kickViewers
            PlatformFilter.YOUTUBE -> youtubeViewers
            PlatformFilter.INSTAGRAM -> instagramViewers
        }
        val avgViewers = when (filter) {
            PlatformFilter.ALL -> twitchAvg + kickAvg + youtubeAvg + instagramAvg
            PlatformFilter.TWITCH -> twitchAvg
            PlatformFilter.KICK -> kickAvg
            PlatformFilter.YOUTUBE -> youtubeAvg
            PlatformFilter.INSTAGRAM -> instagramAvg
        }
        val followers = when (filter) {
            PlatformFilter.ALL -> twitchFollowers + kickFollowers + youtubeFollowers + instagramFollowers
            PlatformFilter.TWITCH -> twitchFollowers
            PlatformFilter.KICK -> kickFollowers
            PlatformFilter.YOUTUBE -> youtubeFollowers
            PlatformFilter.INSTAGRAM -> instagramFollowers
        }

        val filteredSnapshots = when (filter) {
            PlatformFilter.ALL -> range.limit?.let { allSnapshots.take(it) } ?: allSnapshots
            PlatformFilter.TWITCH -> twitchSnapshots
            PlatformFilter.KICK -> kickSnapshots
            PlatformFilter.YOUTUBE -> youtubeSnapshots
            PlatformFilter.INSTAGRAM -> instagramSnapshots
        }

        val peakViewers = when (filter) {
            PlatformFilter.ALL -> maxOf(
                filteredSnapshots.maxOfOrNull { it.viewers } ?: 0,
                twitchViewers,
                kickViewers,
                youtubeViewers,
                instagramViewers,
            )
            PlatformFilter.TWITCH -> maxOf(twitchSnapshots.maxOfOrNull { it.viewers } ?: 0, twitchViewers)
            PlatformFilter.KICK -> maxOf(kickSnapshots.maxOfOrNull { it.viewers } ?: 0, kickViewers)
            PlatformFilter.YOUTUBE -> maxOf(youtubeSnapshots.maxOfOrNull { it.viewers } ?: 0, youtubeViewers)
            PlatformFilter.INSTAGRAM -> maxOf(instagramSnapshots.maxOfOrNull { it.viewers } ?: 0, instagramViewers)
        }

        val totalLive = twitchViewers + kickViewers + youtubeViewers + instagramViewers
        val totalAvg = twitchAvg + kickAvg + youtubeAvg + instagramAvg
        val totalFollowers = twitchFollowers + kickFollowers + youtubeFollowers + instagramFollowers
        val (viewerShareTwitch, viewerShareKick, viewerShareYouTube, viewerShareInstagram) = when {
            totalLive > 0 -> listOf(
                twitchViewers.toFloat() / totalLive,
                kickViewers.toFloat() / totalLive,
                youtubeViewers.toFloat() / totalLive,
                instagramViewers.toFloat() / totalLive,
            )
            totalAvg > 0 -> listOf(
                twitchAvg.toFloat() / totalAvg,
                kickAvg.toFloat() / totalAvg,
                youtubeAvg.toFloat() / totalAvg,
                instagramAvg.toFloat() / totalAvg,
            )
            totalFollowers > 0 -> listOf(
                twitchFollowers.toFloat() / totalFollowers,
                kickFollowers.toFloat() / totalFollowers,
                youtubeFollowers.toFloat() / totalFollowers,
                instagramFollowers.toFloat() / totalFollowers,
            )
            else -> listOf(0.25f, 0.25f, 0.25f, 0.25f)
        }
        val (followerShareTwitch, followerShareKick, followerShareYouTube, followerShareInstagram) = if (totalFollowers > 0) {
            listOf(
                twitchFollowers.toFloat() / totalFollowers,
                kickFollowers.toFloat() / totalFollowers,
                youtubeFollowers.toFloat() / totalFollowers,
                instagramFollowers.toFloat() / totalFollowers,
            )
        } else {
            listOf(0.25f, 0.25f, 0.25f, 0.25f)
        }

        val twitchDelta = calculateFollowerDelta(twitchSnapshots)
        val kickDelta = calculateFollowerDelta(kickSnapshots)
        val youtubeDelta = calculateFollowerDelta(youtubeSnapshots)
        val instagramDelta = calculateFollowerDelta(instagramSnapshots)
        val followerDelta = when (filter) {
            PlatformFilter.ALL -> twitchDelta + kickDelta + youtubeDelta + instagramDelta
            PlatformFilter.TWITCH -> twitchDelta
            PlatformFilter.KICK -> kickDelta
            PlatformFilter.YOUTUBE -> youtubeDelta
            PlatformFilter.INSTAGRAM -> instagramDelta
        }

        val lastSynced = listOfNotNull(
            twitchProfile?.lastSyncedAt,
            kickProfile?.lastSyncedAt,
            youtubeProfile?.lastSyncedAt,
            instagramProfile?.lastSyncedAt,
        ).maxOrNull() ?: 0L

        return UnifiedMetricsSummary(
            viewers = viewers,
            avgViewers = avgViewers,
            followers = followers,
            peakViewers = peakViewers,
            twitchViewers = twitchViewers,
            kickViewers = kickViewers,
            youtubeViewers = youtubeViewers,
            instagramViewers = instagramViewers,
            twitchAvg = twitchAvg,
            kickAvg = kickAvg,
            youtubeAvg = youtubeAvg,
            instagramAvg = instagramAvg,
            twitchFollowers = twitchFollowers,
            kickFollowers = kickFollowers,
            youtubeFollowers = youtubeFollowers,
            instagramFollowers = instagramFollowers,
            twitchLive = twitchProfile?.isLive == true,
            kickLive = kickProfile?.isLive == true,
            youtubeLive = youtubeProfile?.isLive == true,
            instagramLive = instagramProfile?.isLive == true,
            viewerShareTwitch = viewerShareTwitch.coerceIn(0f, 1f),
            viewerShareKick = viewerShareKick.coerceIn(0f, 1f),
            viewerShareYouTube = viewerShareYouTube.coerceIn(0f, 1f),
            viewerShareInstagram = viewerShareInstagram.coerceIn(0f, 1f),
            followerShareTwitch = followerShareTwitch.coerceIn(0f, 1f),
            followerShareKick = followerShareKick.coerceIn(0f, 1f),
            followerShareYouTube = followerShareYouTube.coerceIn(0f, 1f),
            followerShareInstagram = followerShareInstagram.coerceIn(0f, 1f),
            followerDelta = followerDelta,
            snapshotCount = filteredSnapshots.size,
            lastSyncedAt = lastSynced,
        )
    }

    private fun calculateAvgViewers(snapshots: List<StreamSnapshotRecord>): Int {
        if (snapshots.isEmpty()) return 0
        val activeSessions = snapshots.filter { it.viewers > 0 }
        val pool = activeSessions.ifEmpty { snapshots }
        return pool.map { it.viewers }.average().roundToInt()
    }

    private fun calculateFollowerDelta(snapshots: List<StreamSnapshotRecord>): Int {
        if (snapshots.size < 2) return 0
        val newest = snapshots.first().followers
        val oldest = snapshots.last().followers
        return newest - oldest
    }
}

object MetricFormatters {
    private val spanishLocale = Locale.forLanguageTag("es-ES")
    private val integerFormat = ThreadLocal.withInitial { NumberFormat.getIntegerInstance(spanishLocale) }
    private val timeFormat = ThreadLocal.withInitial { SimpleDateFormat("HH:mm", spanishLocale) }
    private val dateTimeFormat = ThreadLocal.withInitial { SimpleDateFormat("d MMM · HH:mm", spanishLocale) }
    private val shortDateFormat = ThreadLocal.withInitial { SimpleDateFormat("d/M", spanishLocale) }

    fun formatCompact(value: Int): String = formatCompactLong(value.toLong())

    fun formatCompactLong(value: Long): String {
        return when {
            value >= 1_000_000_000L -> String.format(spanishLocale, "%.1fB", value / 1_000_000_000.0)
            value >= 1_000_000L -> String.format(spanishLocale, "%.1fM", value / 1_000_000.0)
            value >= 10_000L -> String.format(spanishLocale, "%.1fK", value / 1_000.0)
            value >= 1_000L -> String.format(spanishLocale, "%.2fK", value / 1_000.0)
            else -> value.toString()
        }
    }

    fun formatFull(value: Int): String = integerFormat.get()?.format(value) ?: value.toString()

    fun formatDelta(value: Int): String {
        val formatted = formatCompact(kotlin.math.abs(value))
        return when {
            value > 0 -> "+$formatted"
            value < 0 -> "-$formatted"
            else -> "0"
        }
    }

    fun formatDateTime(timestampMs: Long): String {
        if (timestampMs <= 0L) return "Sin sincronizar"
        return dateTimeFormat.get()?.format(Date(timestampMs)).orEmpty()
    }

    fun formatTime(timestampMs: Long): String {
        if (timestampMs <= 0L) return "--:--"
        return timeFormat.get()?.format(Date(timestampMs)).orEmpty()
    }

    fun formatShortDate(timestampMs: Long): String =
        shortDateFormat.get()?.format(Date(timestampMs)).orEmpty()

    fun formatRelativeSync(timestampMs: Long, nowMs: Long = System.currentTimeMillis()): String {
        if (timestampMs <= 0L) return "Sin sincronizar"
        val diffSec = ((nowMs - timestampMs) / 1000L).coerceAtLeast(0L)
        return when {
            diffSec < 60L -> "Hace un momento"
            diffSec < 3600L -> "Hace ${diffSec / 60L} min"
            diffSec < 86400L -> "Hace ${diffSec / 3600L} h"
            else -> formatDateTime(timestampMs)
        }
    }
}
