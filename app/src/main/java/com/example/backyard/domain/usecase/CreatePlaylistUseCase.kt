package com.example.backyard.domain.usecase

import com.example.backyard.domain.model.Playlist
import com.example.backyard.domain.repository.PlaylistRepository
import javax.inject.Inject

class CreatePlaylistUseCase @Inject constructor(
    private val repository: PlaylistRepository,
) {

    operator fun invoke(name: String, trackIds: List<Long> = emptyList()): Playlist =
        repository.createPlaylist(name, trackIds)
}