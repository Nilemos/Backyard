package com.example.backyard.ui.queue

import androidx.lifecycle.ViewModel
import com.example.backyard.domain.model.Playlist
import com.example.backyard.domain.player.PlayerController
import com.example.backyard.domain.player.PlayerState
import com.example.backyard.domain.usecase.ObserveFavoriteIdsUseCase
import com.example.backyard.domain.usecase.SaveQueueAsPlaylistUseCase
import com.example.backyard.domain.usecase.ToggleFavoriteUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class QueueViewModel @Inject constructor(
    private val playerController: PlayerController,
    observeFavoriteIds: ObserveFavoriteIdsUseCase,
    private val toggleFavorite: ToggleFavoriteUseCase,
    private val saveQueueAsPlaylist: SaveQueueAsPlaylistUseCase,
) : ViewModel() {

    val playerState: StateFlow<PlayerState> = playerController.state

    val favoriteIds: StateFlow<Set<Long>> = observeFavoriteIds()

    fun onTrackClick(trackId: Long) {
        playerController.playQueueItem(trackId)
    }

    fun onToggleFavorite(trackId: Long) {
        toggleFavorite(trackId)
    }

    fun onSaveAsPlaylist(name: String): Playlist? = saveQueueAsPlaylist(name)
}