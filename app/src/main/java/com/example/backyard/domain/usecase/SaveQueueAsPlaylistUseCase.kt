package com.example.backyard.domain.usecase

import com.example.backyard.domain.model.Playlist
import com.example.backyard.domain.player.PlayerController
import com.example.backyard.domain.repository.PlaylistRepository
import javax.inject.Inject

class SaveQueueAsPlaylistUseCase @Inject constructor(
    private val playerController: PlayerController,
    private val playlistRepository: PlaylistRepository,
) {

    operator fun invoke(name: String): Playlist? {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) return null
        val trackIds = playerController.state.value.queue
            .map { track -> track.id }
            .distinct()
        if (trackIds.isEmpty()) return null
        return playlistRepository.createPlaylist(trimmedName, trackIds)
    }
}