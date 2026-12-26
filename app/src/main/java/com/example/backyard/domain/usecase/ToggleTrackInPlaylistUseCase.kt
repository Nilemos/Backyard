package com.example.backyard.domain.usecase

import com.example.backyard.domain.repository.PlaylistRepository
import javax.inject.Inject

class ToggleTrackInPlaylistUseCase @Inject constructor(
    private val repository: PlaylistRepository,
) {

    operator fun invoke(playlistId: Long, trackId: Long) {
        repository.toggleTrackInPlaylist(playlistId, trackId)
    }
}