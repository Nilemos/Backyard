package com.example.backyard.di

import com.example.backyard.data.favorites.FavoritesRepositoryImpl
import com.example.backyard.data.playlists.PlaylistRepositoryImpl
import com.example.backyard.data.recommendation.RecommendationRepositoryImpl
import com.example.backyard.data.repository.TrackRepositoryImpl
import com.example.backyard.data.settings.SettingsRepositoryImpl
import com.example.backyard.domain.player.PlayerController
import com.example.backyard.domain.repository.FavoritesRepository
import com.example.backyard.domain.repository.PlaylistRepository
import com.example.backyard.domain.repository.RecommendationRepository
import com.example.backyard.domain.repository.SettingsRepository
import com.example.backyard.domain.repository.TrackRepository
import com.example.backyard.player.ExoPlayerController
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AppModule {

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository

    @Binds
    @Singleton
    abstract fun bindFavoritesRepository(impl: FavoritesRepositoryImpl): FavoritesRepository

    @Binds
    @Singleton
    abstract fun bindPlaylistRepository(impl: PlaylistRepositoryImpl): PlaylistRepository

    @Binds
    @Singleton
    abstract fun bindTrackRepository(impl: TrackRepositoryImpl): TrackRepository

    @Binds
    @Singleton
    abstract fun bindRecommendationRepository(impl: RecommendationRepositoryImpl): RecommendationRepository

    @Binds
    @Singleton
    abstract fun bindPlayerController(impl: ExoPlayerController): PlayerController
}
