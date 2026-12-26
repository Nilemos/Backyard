package com.example.backyard.domain.usecase

import com.example.backyard.domain.repository.PlaylistRepository
import javax.inject.Inject

class RenamePlaylistUseCase @Inject constructor(
    private val repository: PlaylistRepository,
) {

    operator fun invoke(playlistId: Long, name: String) {
        repository.renamePlaylist(playlistId, name)
    }
}