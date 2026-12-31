package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.local.ChannelProfileEntity
import com.example.data.local.MetricSnapshot
import com.example.domain.PlatformType
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreStreamRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireAuthorizedUid(expectedUserId: String): String {
        val uid = auth.currentUser?.uid
            ?: error("Debes iniciar sesión con Google para guardar tus datos.")
        check(uid == expectedUserId) { "La sesión activa cambió; operación cancelada." }
        return uid
    }

    private fun channelsCollection(userId: String) =
        db.collection("users").document(userId).collection("channels")

    private fun snapshotsCollection(userId: String) =
        db.collection("users").document(userId).collection("snapshots")

    fun observeChannels(userId: String): Flow<List<ChannelProfileEntity>> =
        channelsCollection(userId)
            .snapshots()
            .map { querySnapshot ->
                querySnapshot.toObjects(
                    FirestoreChannelProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                ).map { it.toEntity() }
            }

    fun observeSnapshots(userId: String): Flow<List<StreamSnapshotRecord>> =
        snapshotsCollection(userId)
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .snapshots()
            .map { querySnapshot ->
                querySnapshot.toObjects(
                    FirestoreMetricSnapshot::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                ).map { it.toDomainSnapshot() }
            }

    suspend fun getChannel(userId: String, platformKey: String): Result<ChannelProfileEntity?> =
        try {
            val uid = requireAuthorizedUid(userId)
            val normalizedPlatform = PlatformType.fromKey(platformKey).key
            val snapshot = channelsCollection(uid).document(normalizedPlatform).get().await()
            val entity = if (snapshot.exists()) {
                snapshot.toObject(
                    FirestoreChannelProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )?.toEntity()
            } else {
                null
            }
            Result.success(entity)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "users/$userId/channels/$platformKey")
            Result.failure(e)
        }

    suspend fun upsertChannel(userId: String, profile: ChannelProfileEntity): Result<Unit> =
        try {
            val uid = requireAuthorizedUid(userId)
            val platformKey = PlatformType.fromKey(profile.platform).key
            val docRef = channelsCollection(uid).document(platformKey)

            val boundedUsername = profile.username.trim().take(64)
            val boundedDisplayName = profile.displayName.trim().take(80)
            val boundedAvatarUrl = profile.avatarUrl.trim().take(512)
            val boundedViewers = profile.currentViewers.coerceIn(0, 100_000_000).toLong()
            val boundedFollowers = profile.followers.coerceIn(0, 500_000_000).toLong()
            val boundedTitle = profile.streamTitle.trim().take(300)
            val boundedCategory = profile.category.trim().take(120)
            val boundedSyncedAt = profile.lastSyncedAt.coerceIn(0L, 9_999_999_999_999L)
            val boundedError = profile.lastError.trim().take(500)

            val existingDoc = docRef.get().await()
            if (existingDoc.exists()) {
                val updates = mapOf(
                    "username" to boundedUsername,
                    "displayName" to boundedDisplayName,
                    "avatarUrl" to boundedAvatarUrl,
                    "currentViewers" to boundedViewers,
                    "followers" to boundedFollowers,
                    "live" to profile.isLive,
                    "streamTitle" to boundedTitle,
                    "category" to boundedCategory,
                    "lastSyncedAt" to boundedSyncedAt,
                    "lastError" to boundedError,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.update(updates).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "platform" to platformKey,
                    "username" to boundedUsername,
                    "displayName" to boundedDisplayName,
                    "avatarUrl" to boundedAvatarUrl,
                    "currentViewers" to boundedViewers,
                    "followers" to boundedFollowers,
                    "live" to profile.isLive,
                    "streamTitle" to boundedTitle,
                    "category" to boundedCategory,
                    "lastSyncedAt" to boundedSyncedAt,
                    "lastError" to boundedError,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$userId/channels/${profile.platform}")
            Result.failure(e)
        }

    suspend fun deleteChannel(userId: String, platformKey: String): Result<Unit> =
        try {
            val uid = requireAuthorizedUid(userId)
            val normalizedPlatform = PlatformType.fromKey(platformKey).key
            channelsCollection(uid).document(normalizedPlatform).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$userId/channels/$platformKey")
            Result.failure(e)
        }

    suspend fun addSnapshot(
        userId: String,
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
            val uid = requireAuthorizedUid(userId)
            val docRef = snapshotsCollection(uid).document()
            val safeChannelName = channelName.trim().ifBlank { platform.displayName }.take(80)
            val safeSource = if (source == MetricSnapshot.SOURCE_API) {
                MetricSnapshot.SOURCE_API
            } else {
                MetricSnapshot.SOURCE_MANUAL
            }
            val payload = mapOf(
                "userId" to uid,
                "platform" to platform.key,
                "channelName" to safeChannelName,
                "viewers" to viewers.coerceIn(0, 100_000_000).toLong(),
                "followers" to followers.coerceIn(0, 500_000_000).toLong(),
                "live" to isLive,
                "streamTitle" to streamTitle.trim().take(300),
                "category" to category.trim().take(120),
                "source" to safeSource,
                "timestamp" to timestampMs.coerceIn(0L, 9_999_999_999_999L),
                "createdAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$userId/snapshots")
            Result.failure(e)
        }

    suspend fun deleteSnapshot(userId: String, snapshotId: String): Result<Unit> =
        try {
            val uid = requireAuthorizedUid(userId)
            require(snapshotId.isNotBlank()) { "El ID de la medición no puede estar vacío." }
            snapshotsCollection(uid).document(snapshotId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$userId/snapshots/$snapshotId")
            Result.failure(e)
        }

    suspend fun clearAllSnapshots(userId: String): Result<Unit> =
        try {
            val uid = requireAuthorizedUid(userId)
            val docs = snapshotsCollection(uid).get().await().documents
            docs.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$userId/snapshots")
            Result.failure(e)
        }
}
