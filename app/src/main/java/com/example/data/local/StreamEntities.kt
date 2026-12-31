package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "metric_snapshots")
data class MetricSnapshot(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val platform: String,
    val channelName: String,
    val viewers: Int,
    val followers: Int,
    val isLive: Boolean,
    val streamTitle: String = "",
    val category: String = "",
    val source: String = SOURCE_MANUAL,
    val timestamp: Long = System.currentTimeMillis(),
) {
    companion object {
        const val SOURCE_API = "API"
        const val SOURCE_MANUAL = "MANUAL"
    }
}

@Entity(tableName = "channel_profiles")
data class ChannelProfileEntity(
    @PrimaryKey val platform: String,
    val username: String,
    val displayName: String = "",
    val avatarUrl: String = "",
    val currentViewers: Int = 0,
    val followers: Int = 0,
    val isLive: Boolean = false,
    val streamTitle: String = "",
    val category: String = "",
    val lastSyncedAt: Long = 0L,
    val lastError: String = "",
)
