package com.example.backyard.domain.usecase

import com.example.backyard.domain.model.RecommendationIndexStatus
import com.example.backyard.domain.repository.RecommendationRepository
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

class ObserveRecommendationIndexStatusUseCase @Inject constructor(
    private val repository: RecommendationRepository,
) {

    operator fun invoke(): StateFlow<RecommendationIndexStatus> = repository.indexStatus
}
