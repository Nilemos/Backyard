package com.example.backyard.domain.usecase

import com.example.backyard.domain.model.Playlist
import com.example.backyard.domain.repository.PlaylistRepository
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

class ObservePlaylistsUseCase @Inject constructor(
    private val repository: PlaylistRepository,
) {

    operator fun invoke(): StateFlow<List<Playlist>> = repository.playlists
}