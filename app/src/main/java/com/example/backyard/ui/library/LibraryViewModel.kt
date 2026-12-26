package com.example.backyard.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.backyard.domain.player.PlayerController
import com.example.backyard.domain.usecase.GetTracksUseCase
import com.example.backyard.domain.usecase.ObserveFavoriteIdsUseCase
import com.example.backyard.domain.usecase.ToggleFavoriteUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val getTracks: GetTracksUseCase,
    private val playerController: PlayerController,
    observeFavoriteIds: ObserveFavoriteIdsUseCase,
    private val toggleFavorite: ToggleFavoriteUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LibraryUiState())
    val uiState: StateFlow<LibraryUiState> = _uiState.asStateFlow()

    val currentTrackId: StateFlow<Long?> = playerController.state
        .map { state -> state.currentTrack?.id }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = playerController.state.value.currentTrack?.id,
        )
    val favoriteIds: StateFlow<Set<Long>> = observeFavoriteIds()

    fun loadTracks() {
        if (_uiState.value.isLoading) return
        _uiState.update { it.copy(isLoading = true, loadFailed = false) }
        viewModelScope.launch {
            val result = runCatching { getTracks() }
            _uiState.update { state ->
                result.fold(
                    onSuccess = { tracks ->
                        state.copy(isLoading = false, tracks = tracks, loadFailed = false)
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

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
