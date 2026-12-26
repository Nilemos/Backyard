package com.example.backyard.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.backyard.domain.model.Track
import com.example.backyard.domain.player.PlayerController
import com.example.backyard.domain.usecase.GetTracksUseCase
import com.example.backyard.domain.usecase.ObserveFavoriteIdsUseCase
import com.example.backyard.domain.usecase.ObserveMusicFolderPathUseCase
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
class HomeViewModel @Inject constructor(
    private val getTracks: GetTracksUseCase,
    private val playerController: PlayerController,
    observeFavoriteIds: ObserveFavoriteIdsUseCase,
    private val toggleFavorite: ToggleFavoriteUseCase,
    observeMusicFolderPath: ObserveMusicFolderPathUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    val currentTrackId: StateFlow<Long?> = playerController.state
        .map { state -> state.currentTrack?.id }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = playerController.state.value.currentTrack?.id,
        )
    val favoriteIds: StateFlow<Set<Long>> = observeFavoriteIds()
    val musicFolderPath: StateFlow<String?> = observeMusicFolderPath()

    private var allTracks: List<Track> = emptyList()
    private var hasLoadedTracks: Boolean = false
    private var loadedFolderPath: String? = null

    fun loadTracks(folderPath: String? = null) {
        if (_uiState.value.isLoading) return
        if (hasLoadedTracks && loadedFolderPath == folderPath) return
        _uiState.update { it.copy(isLoading = true, loadFailed = false) }
        viewModelScope.launch {
            val result = runCatching { getTracks() }
            result.fold(
                onSuccess = { tracks ->
                    allTracks = tracks
                    hasLoadedTracks = true
                    loadedFolderPath = folderPath
                    _uiState.update { it.copy(isLoading = false, loadFailed = false) }
                    applyFilter()
                },
                onFailure = {
                    _uiState.update { it.copy(isLoading = false, loadFailed = true) }
                },
            )
        }
    }

    fun onQueryChange(query: String) {
        _uiState.update { it.copy(query = query) }
        applyFilter()
    }

    fun onToggleSort() {
        _uiState.update { it.copy(sortDescending = !it.sortDescending) }
        applyFilter()
    }

    fun onTrackClick(index: Int) {
        playerController.playQueue(_uiState.value.tracks, index)
    }

    fun onFavoriteClick(trackId: Long) {
        viewModelScope.launch {
            toggleFavorite(trackId)
        }
    }

    private fun applyFilter() {
        val state = _uiState.value
        val query = state.query.trim()
        val filtered = if (query.isEmpty()) {
            allTracks
        } else {
            allTracks.filter { track ->
                track.title?.contains(query, ignoreCase = true) == true ||
                    track.artist?.contains(query, ignoreCase = true) == true ||
                    track.album?.contains(query, ignoreCase = true) == true
            }
        }
        val sorted = filtered.sortedWith(
            compareBy<Track> { track -> track.title?.lowercase().orEmpty() }
                .thenBy { track -> track.artist?.lowercase().orEmpty() },
        )
        val displayed = if (state.sortDescending) sorted.reversed() else sorted
        _uiState.update { it.copy(tracks = displayed) }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
