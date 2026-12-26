package com.example.backyard.data.recommendation.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "track_feedback")
data class TrackFeedbackEntity(
    @PrimaryKey
    @ColumnInfo(name = "track_id")
    val trackId: Long,
    @ColumnInfo(name = "is_liked")
    val isLiked: Boolean = false,
    @ColumnInfo(name = "skip_count")
    val skipCount: Int = 0,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = 0L,
)
