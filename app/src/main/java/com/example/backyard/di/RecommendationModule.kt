package com.example.backyard.di

import android.content.Context
import androidx.room.Room
import com.example.backyard.data.recommendation.local.RecommendationDao
import com.example.backyard.data.recommendation.local.RecommendationDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RecommendationModule {

    @Provides
    @Singleton
    fun provideRecommendationDatabase(
        @ApplicationContext context: Context,
    ): RecommendationDatabase = Room.databaseBuilder(
        context.applicationContext,
        RecommendationDatabase::class.java,
        "backyard_recommendations.db",
    ).build()

    @Provides
    fun provideRecommendationDao(
        database: RecommendationDatabase,
    ): RecommendationDao = database.recommendationDao()
}
