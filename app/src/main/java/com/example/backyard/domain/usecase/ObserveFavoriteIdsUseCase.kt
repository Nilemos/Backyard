package com.example.backyard.domain.usecase

import com.example.backyard.domain.repository.FavoritesRepository
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

class ObserveFavoriteIdsUseCase @Inject constructor(
    private val repository: FavoritesRepository,
) {

    operator fun invoke(): StateFlow<Set<Long>> = repository.favoriteIds
}
