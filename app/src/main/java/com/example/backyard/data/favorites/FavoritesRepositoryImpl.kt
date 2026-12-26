package com.example.backyard.data.favorites

import com.example.backyard.data.recommendation.feedback.LegacyFavoritesMigrator
import com.example.backyard.data.recommendation.local.RecommendationDao
import com.example.backyard.domain.repository.FavoritesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FavoritesRepositoryImpl @Inject constructor(
    private val recommendationDao: RecommendationDao,
    private val legacyFavoritesMigrator: LegacyFavoritesMigrator,
) : FavoritesRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val toggleMutex = Mutex()

    private val _favoriteIds = MutableStateFlow<Set<Long>>(emptySet())
    override val favoriteIds: StateFlow<Set<Long>> = _favoriteIds.asStateFlow()

    init {
        scope.launch {
            legacyFavoritesMigrator.ensureMigrated()
            recommendationDao.observeLikedTrackIds().collect { ids ->
                _favoriteIds.value = ids.toSet()
            }
        }
    }

    override suspend fun toggleFavorite(trackId: Long) {
        legacyFavoritesMigrator.ensureMigrated()
        toggleMutex.withLock {
            val currentlyLiked = recommendationDao.getFeedback(trackId)?.isLiked ?: false
            val newLiked = !currentlyLiked
            recommendationDao.setLiked(
                trackId = trackId,
                liked = newLiked,
                updatedAt = System.currentTimeMillis(),
            )
            _favoriteIds.update { ids ->
                if (newLiked) ids + trackId else ids - trackId
            }
        }
    }
}
