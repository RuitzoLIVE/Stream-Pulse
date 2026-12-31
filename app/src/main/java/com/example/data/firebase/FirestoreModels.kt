package com.example.data.firebase

import androidx.annotation.Keep
import com.example.data.local.ChannelProfileEntity
import com.example.data.local.MetricSnapshot
import com.example.domain.PlatformType
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class FirestoreChannelProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val platform: String = "",
    val username: String = "",
    val displayName: String = "",
    val avatarUrl: String = "",
    val currentViewers: Long = 0L,
    val followers: Long = 0L,
    val live: Boolean = false,
    val streamTitle: String = "",
    val category: String = "",
    val lastSyncedAt: Long = 0L,
    val lastError: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toEntity(): ChannelProfileEntity = ChannelProfileEntity(
        platform = PlatformType.fromKey(platform.ifBlank { id }).key,
        username = username,
        displayName = displayName,
        avatarUrl = avatarUrl,
        currentViewers = currentViewers.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt(),
        followers = followers.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt(),
        isLive = live,
        streamTitle = streamTitle,
        category = category,
        lastSyncedAt = lastSyncedAt.coerceAtLeast(0L),
        lastError = lastError,
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreMetricSnapshot(
    @DocumentId val id: String = "",
    val userId: String = "",
    val platform: String = "",
    val channelName: String = "",
    val viewers: Long = 0L,
    val followers: Long = 0L,
    val live: Boolean = false,
    val streamTitle: String = "",
    val category: String = "",
    val source: String = MetricSnapshot.SOURCE_MANUAL,
    val timestamp: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    fun toDomainSnapshot(): StreamSnapshotRecord = StreamSnapshotRecord(
        id = id,
        platform = PlatformType.fromKey(platform).key,
        channelName = channelName,
        viewers = viewers.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt(),
        followers = followers.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt(),
        isLive = live,
        streamTitle = streamTitle,
        category = category,
        source = if (source == MetricSnapshot.SOURCE_API) MetricSnapshot.SOURCE_API else MetricSnapshot.SOURCE_MANUAL,
        timestamp = if (timestamp > 0L) timestamp else (createdAt?.toDate()?.time ?: 0L),
    )
}

data class StreamSnapshotRecord(
    val id: String,
    val platform: String,
    val channelName: String,
    val viewers: Int,
    val followers: Int,
    val isLive: Boolean,
    val streamTitle: String = "",
    val category: String = "",
    val source: String = MetricSnapshot.SOURCE_MANUAL,
    val timestamp: Long = System.currentTimeMillis(),
) {
    companion object {
        const val SOURCE_API = MetricSnapshot.SOURCE_API
        const val SOURCE_MANUAL = MetricSnapshot.SOURCE_MANUAL
    }
}
