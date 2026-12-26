package com.example.backyard.domain.repository

import kotlinx.coroutines.flow.StateFlow

interface FavoritesRepository {

    val favoriteIds: StateFlow<Set<Long>>

    fun toggleFavorite(trackId: Long)
}
