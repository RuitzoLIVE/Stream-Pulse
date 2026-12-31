package com.example.data

import com.example.data.firebase.FirestoreStreamRepository
import com.example.data.firebase.StreamSnapshotRecord
import com.example.data.local.ChannelProfileEntity
import com.example.data.local.MetricSnapshot
import com.example.data.local.StreamMetricsDao
import com.example.domain.PlatformType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface StreamMetricsStore {
    val isCloudBacked: Boolean
    val allSnapshots: Flow<List<StreamSnapshotRecord>>
    val channelProfiles: Flow<List<ChannelProfileEntity>>

    suspend fun getChannel(platformKey: String): ChannelProfileEntity?
    suspend fun upsertChannel(profile: ChannelProfileEntity): Result<Unit>
    suspend fun deleteChannel(platformKey: String): Result<Unit>
    suspend fun addSnapshot(
        platform: PlatformType,
        channelName: String,
        viewers: Int,
        followers: Int,
        isLive: Boolean,
        streamTitle: String,
        category: String,
        source: String,
        timestampMs: Long,
    ): Result<String>

    suspend fun deleteSnapshot(id: String): Result<Unit>
    suspend fun clearAllSnapshots(): Result<Unit>
}

class FirestoreMetricsStore(
    private val firestoreRepository: FirestoreStreamRepository,
    private val userId: String,
) : StreamMetricsStore {
    override val isCloudBacked: Boolean = true
    override val allSnapshots: Flow<List<StreamSnapshotRecord>> =
        firestoreRepository.observeSnapshots(userId)
    override val channelProfiles: Flow<List<ChannelProfileEntity>> =
        firestoreRepository.observeChannels(userId)

    override suspend fun getChannel(platformKey: String): ChannelProfileEntity? =
        firestoreRepository.getChannel(userId, platformKey).getOrNull()

    override suspend fun upsertChannel(profile: ChannelProfileEntity): Result<Unit> =
        firestoreRepository.upsertChannel(userId, profile)

    override suspend fun deleteChannel(platformKey: String): Result<Unit> =
        firestoreRepository.deleteChannel(userId, platformKey)

    override suspend fun addSnapshot(
        platform: PlatformType,
        channelName: String,
        viewers: Int,
        followers: Int,
        isLive: Boolean,
        streamTitle: String,
        category: String,
        source: String,
        timestampMs: Long,
    ): Result<String> = firestoreRepository.addSnapshot(
        userId = userId,
        platform = platform,
        channelName = channelName,
        viewers = viewers,
        followers = followers,
        isLive = isLive,
        streamTitle = streamTitle,
        category = category,
        source = source,
        timestampMs = timestampMs,
    )

    override suspend fun deleteSnapshot(id: String): Result<Unit> =
        firestoreRepository.deleteSnapshot(userId, id)

    override suspend fun clearAllSnapshots(): Result<Unit> =
        firestoreRepository.clearAllSnapshots(userId)
}

class LocalRoomMetricsStore(
    private val dao: StreamMetricsDao,
) : StreamMetricsStore {
    override val isCloudBacked: Boolean = false

    override val allSnapshots: Flow<List<StreamSnapshotRecord>> =
        dao.observeAllSnapshots().map { items ->
            items.map { entity ->
                StreamSnapshotRecord(
                    id = entity.id.toString(),
                    platform = entity.platform,
                    channelName = entity.channelName,
                    viewers = entity.viewers,
                    followers = entity.followers,
                    isLive = entity.isLive,
                    streamTitle = entity.streamTitle,
                    category = entity.category,
                    source = entity.source,
                    timestamp = entity.timestamp,
                )
            }
        }

    override val channelProfiles: Flow<List<ChannelProfileEntity>> =
        dao.observeChannelProfiles()

    override suspend fun getChannel(platformKey: String): ChannelProfileEntity? =
        dao.getChannelProfile(platformKey)

    override suspend fun upsertChannel(profile: ChannelProfileEntity): Result<Unit> =
        try {
            dao.upsertChannelProfile(profile)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }

    override suspend fun deleteChannel(platformKey: String): Result<Unit> =
        try {
            dao.deleteChannelProfile(platformKey)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }

    override suspend fun addSnapshot(
        platform: PlatformType,
        channelName: String,
        viewers: Int,
        followers: Int,
        isLive: Boolean,
        streamTitle: String,
        category: String,
        source: String,
        timestampMs: Long,
    ): Result<String> =
        try {
            val insertedId = dao.insertSnapshot(
                MetricSnapshot(
                    platform = platform.key,
                    channelName = channelName,
                    viewers = viewers,
                    followers = followers,
                    isLive = isLive,
                    streamTitle = streamTitle,
                    category = category,
                    source = source,
                    timestamp = timestampMs,
                )
            )
            Result.success(insertedId.toString())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }

    override suspend fun deleteSnapshot(id: String): Result<Unit> =
        try {
            val numericId = id.toLongOrNull()
                ?: return Result.failure(IllegalArgumentException("ID de medición inválido."))
            dao.deleteSnapshotById(numericId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }

    override suspend fun clearAllSnapshots(): Result<Unit> =
        try {
            dao.clearAllSnapshots()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
}
