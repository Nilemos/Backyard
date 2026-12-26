package com.example.backyard.data.recommendation.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        TrackEmbeddingEntity::class,
        TrackFeedbackEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class RecommendationDatabase : RoomDatabase() {
    abstract fun recommendationDao(): RecommendationDao
}
