package com.example.backyard.domain.usecase

import com.example.backyard.domain.repository.RecommendationRepository
import javax.inject.Inject

class RecordTrackSkipUseCase @Inject constructor(
    private val repository: RecommendationRepository,
) {

    suspend operator fun invoke(trackId: Long) {
        repository.recordSkip(trackId)
    }
}
