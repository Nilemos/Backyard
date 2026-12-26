package com.example.backyard.domain.usecase

import com.example.backyard.domain.model.Track
import com.example.backyard.domain.repository.TrackRepository
import javax.inject.Inject

class GetTrackByIdUseCase @Inject constructor(
    private val repository: TrackRepository,
) {

    suspend operator fun invoke(id: Long): Track? = repository.getTrackById(id)
}