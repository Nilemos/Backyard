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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class FavoritesViewModel @Inject constructor(
    private val getTracks: GetTracksUseCase,
    private val playerController: PlayerController,
    private val observeFavoriteIds: ObserveFavoriteIdsUseCase,
    private val toggleFavorite: ToggleFavoriteUseCase,
    observeMusicFolderPath: ObserveMusicFolderPathUseCase,
) : ViewModel() {

    val musicFolderPath: StateFlow<String?> = observeMusicFolderPath()
    val currentTrackId: StateFlow<Long?> = playerController.state
        .map { state -> state.currentTrack?.id }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = playerController.state.value.currentTrack?.id,
        )

    private val favoriteIds = observeFavoriteIds()
    private val cachedTracks = getTracks.getCachedTracks()
    private val allTracks = MutableStateFlow(cachedTracks.orEmpty())
    private val isLoading = MutableStateFlow(cachedTracks == null)
    private val loadFailed = MutableStateFlow(false)
    private var hasLoadedTracks = cachedTracks != null
    private var loadedFolderPath: String? =
        if (cachedTracks != null) musicFolderPath.value else null
    private var isLoadInProgress = false

    val uiState: StateFlow<FavoritesUiState> = combine(
        allTracks,
        favoriteIds,
        isLoading,
        loadFailed,
    ) { tracks, favoriteIds, loading, failed ->
        FavoritesUiState(
            isLoading = loading,
            tracks = tracks.filter { track -> track.id in favoriteIds },
            loadFailed = failed,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = FavoritesUiState(
            isLoading = cachedTracks == null,
            tracks = cachedTracks.orEmpty().filter { track -> track.id in favoriteIds.value },
            loadFailed = false,
        ),
    )

    fun loadTracks(folderPath: String? = null) {
        if (isLoadInProgress) return
        if (hasLoadedTracks && loadedFolderPath == folderPath) return
        isLoadInProgress = true
        isLoading.value = true
        loadFailed.value = false
        viewModelScope.launch {
            val result = runCatching { getTracks() }
            result.fold(
                onSuccess = { tracks ->
                    allTracks.value = tracks
                    hasLoadedTracks = true
                    loadedFolderPath = folderPath
                    loadFailed.value = false
                },
                onFailure = {
                    loadFailed.value = true
                },
            )
            isLoading.value = false
            isLoadInProgress = false
        }
    }

    fun onTrackClick(index: Int) {
        playerController.playQueue(uiState.value.tracks, index)
    }

    fun onToggleFavorite(trackId: Long) {
        toggleFavorite(trackId)
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
