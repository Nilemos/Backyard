package com.example.backyard.data.recommendation.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "track_embeddings")
class TrackEmbeddingEntity(
    @PrimaryKey
    @ColumnInfo(name = "track_id")
    val trackId: Long,
    @ColumnInfo(name = "embedding")
    val embedding: ByteArray,
    @ColumnInfo(name = "model_version")
    val modelVersion: Int,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
)
