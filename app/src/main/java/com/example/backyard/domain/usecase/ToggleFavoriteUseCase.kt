package com.example.backyard.domain.usecase

import com.example.backyard.domain.repository.FavoritesRepository
import javax.inject.Inject

class ToggleFavoriteUseCase @Inject constructor(
    private val repository: FavoritesRepository,
) {

    suspend operator fun invoke(trackId: Long) {
        repository.toggleFavorite(trackId)
    }
}
