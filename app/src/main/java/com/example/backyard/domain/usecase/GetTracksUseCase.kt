package com.example.backyard.domain.usecase

import com.example.backyard.domain.model.Track
import com.example.backyard.domain.repository.TrackRepository
import javax.inject.Inject

class GetTracksUseCase @Inject constructor(
    private val repository: TrackRepository,
) {

    fun getCachedTracks(): List<Track>? = repository.getCachedTracks()

    suspend operator fun invoke(): List<Track> = repository.getTracks()
}