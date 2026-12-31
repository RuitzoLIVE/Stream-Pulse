package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface StreamMetricsDao {
    @Query("SELECT * FROM metric_snapshots ORDER BY timestamp DESC")
    fun observeAllSnapshots(): Flow<List<MetricSnapshot>>

    @Query("SELECT * FROM channel_profiles ORDER BY platform ASC")
    fun observeChannelProfiles(): Flow<List<ChannelProfileEntity>>

    @Query("SELECT * FROM channel_profiles WHERE platform = :platform LIMIT 1")
    suspend fun getChannelProfile(platform: String): ChannelProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChannelProfile(profile: ChannelProfileEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSnapshot(snapshot: MetricSnapshot): Long

    @Query("DELETE FROM metric_snapshots WHERE id = :id")
    suspend fun deleteSnapshotById(id: Long)

    @Query("DELETE FROM metric_snapshots")
    suspend fun clearAllSnapshots()

    @Query("DELETE FROM channel_profiles WHERE platform = :platform")
    suspend fun deleteChannelProfile(platform: String)
}
