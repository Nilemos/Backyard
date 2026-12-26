package com.example.backyard.domain.repository

import kotlinx.coroutines.flow.StateFlow

interface FavoritesRepository {

    val favoriteIds: StateFlow<Set<Long>>

    suspend fun toggleFavorite(trackId: Long)
}
