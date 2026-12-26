package com.example.backyard.data.recommendation.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface RecommendationDao {

    @Query("SELECT * FROM track_embeddings WHERE model_version = :modelVersion")
    suspend fun getEmbeddings(modelVersion: Int): List<TrackEmbeddingEntity>

    @Query("SELECT track_id FROM track_embeddings WHERE model_version = :modelVersion")
    suspend fun getIndexedTrackIds(modelVersion: Int): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEmbedding(entity: TrackEmbeddingEntity)

    @Query("SELECT * FROM track_feedback")
    suspend fun getAllFeedback(): List<TrackFeedbackEntity>

    @Query("SELECT * FROM track_feedback WHERE track_id = :trackId LIMIT 1")
    suspend fun getFeedback(trackId: Long): TrackFeedbackEntity?

    @Query("SELECT track_id FROM track_feedback WHERE is_liked = 1")
    fun observeLikedTrackIds(): Flow<List<Long>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFeedback(entity: TrackFeedbackEntity)

    @Transaction
    suspend fun setLiked(trackId: Long, liked: Boolean, updatedAt: Long) {
        val current = getFeedback(trackId)
        upsertFeedback(
            current?.copy(
                isLiked = liked,
                skipCount = if (liked) 0 else current.skipCount,
                updatedAt = updatedAt,
            ) ?: TrackFeedbackEntity(
                trackId = trackId,
                isLiked = liked,
                skipCount = 0,
                updatedAt = updatedAt,
            ),
        )
    }

    @Transaction
    suspend fun recordSkip(trackId: Long, updatedAt: Long) {
        val current = getFeedback(trackId)
        upsertFeedback(
            current?.copy(
                skipCount = current.skipCount + 1,
                updatedAt = updatedAt,
            ) ?: TrackFeedbackEntity(
                trackId = trackId,
                isLiked = false,
                skipCount = 1,
                updatedAt = updatedAt,
            ),
        )
    }
}
