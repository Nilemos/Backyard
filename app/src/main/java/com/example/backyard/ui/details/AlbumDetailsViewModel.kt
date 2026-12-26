package com.example.backyard.ui.details

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.backyard.domain.player.PlayerController
import com.example.backyard.domain.player.PlayerState
import com.example.backyard.domain.usecase.GetTracksUseCase
import com.example.backyard.domain.usecase.ObserveFavoriteIdsUseCase
import com.example.backyard.domain.usecase.ToggleFavoriteUseCase
import com.example.backyard.ui.navigation.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AlbumDetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getTracks: GetTracksUseCase,
    private val playerController: PlayerController,
    observeFavoriteIds: ObserveFavoriteIdsUseCase,
    private val toggleFavorite: ToggleFavoriteUseCase,
) : ViewModel() {

    private val albumId: Long = requireNotNull(savedStateHandle[Routes.ALBUM_ID_ARG])

    private val _uiState = MutableStateFlow(AlbumDetailsUiState())
    val uiState: StateFlow<AlbumDetailsUiState> = _uiState.asStateFlow()

    val playerState: StateFlow<PlayerState> = playerController.state
    val favoriteIds: StateFlow<Set<Long>> = observeFavoriteIds()

    fun loadAlbum() {
        if (_uiState.value.isLoading) return
        _uiState.update { it.copy(isLoading = true, loadFailed = false) }
        viewModelScope.launch {
            val result = runCatching {
                getTracks().filter { track -> track.albumId == albumId }
            }
            _uiState.update { state ->
                result.fold(
                    onSuccess = { tracks ->
                        state.copy(
                            isLoading = false,
                            albumTitle = tracks.firstOrNull()?.album,
                            albumArtist = tracks.firstNotNullOfOrNull { track -> track.artist },
                            albumArtUri = tracks.firstOrNull()?.albumArtUri,
                            totalDurationMs = tracks.sumOf { track -> track.durationMs },
                            tracks = tracks,
                            loadFailed = false,
                        )
                    },
                    onFailure = { state.copy(isLoading = false, loadFailed = true) },
                )
            }
        }
    }

    fun onTrackClick(index: Int) {
        playerController.playQueue(_uiState.value.tracks, index)
    }

    fun onFavoriteClick(trackId: Long) {
        viewModelScope.launch {
            toggleFavorite(trackId)
        }
    }
}
