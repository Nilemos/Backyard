package com.example.backyard.domain.repository

import com.example.backyard.domain.model.RecommendationIndexStatus
import com.example.backyard.domain.model.Track
import kotlinx.coroutines.flow.StateFlow

interface RecommendationRepository {

    val indexStatus: StateFlow<RecommendationIndexStatus>

    suspend fun getRecommendations(
        limit: Int = DEFAULT_RECOMMENDATIONS_LIMIT,
        excludeTrackId: Long? = null,
    ): List<Track>

    suspend fun recordSkip(trackId: Long)

    companion object {
        const val DEFAULT_RECOMMENDATIONS_LIMIT = 30
    }
}
