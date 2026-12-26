package com.example.backyard.domain.usecase

import com.example.backyard.domain.model.Track
import com.example.backyard.domain.repository.RecommendationRepository
import javax.inject.Inject

class GetRecommendationsUseCase @Inject constructor(
    private val repository: RecommendationRepository,
) {

    suspend operator fun invoke(
        limit: Int = RecommendationRepository.DEFAULT_RECOMMENDATIONS_LIMIT,
        excludeTrackId: Long? = null,
    ): List<Track> = repository.getRecommendations(limit, excludeTrackId)
}
