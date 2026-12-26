package com.example.backyard.ui.details

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.backyard.domain.model.Track
import com.example.backyard.domain.player.PlayerController
import com.example.backyard.domain.player.PlayerState
import com.example.backyard.domain.usecase.DeletePlaylistUseCase
import com.example.backyard.domain.usecase.GetTracksUseCase
import com.example.backyard.domain.usecase.ObserveFavoriteIdsUseCase
import com.example.backyard.domain.usecase.ObservePlaylistsUseCase
import com.example.backyard.domain.usecase.RenamePlaylistUseCase
import com.example.backyard.domain.usecase.ToggleFavoriteUseCase
import com.example.backyard.domain.usecase.ToggleTrackInPlaylistUseCase
import com.example.backyard.ui.navigation.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PlaylistDetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observePlaylists: ObservePlaylistsUseCase,
    private val getTracks: GetTracksUseCase,
    private val renamePlaylist: RenamePlaylistUseCase,
    private val deletePlaylist: DeletePlaylistUseCase,
    private val toggleTrackInPlaylist: ToggleTrackInPlaylistUseCase,
    observeFavoriteIds: ObserveFavoriteIdsUseCase,
    private val toggleFavorite: ToggleFavoriteUseCase,
    private val playerController: PlayerController,
) : ViewModel() {

    private val playlistId: Long = requireNotNull(savedStateHandle[Routes.PLAYLIST_ID_ARG])

    private val libraryTracks = MutableStateFlow<List<Track>?>(null)
    private val isLoadingTracks = MutableStateFlow(false)
    private val loadFailed = MutableStateFlow(false)

    val playerState: StateFlow<PlayerState> = playerController.state

    val favoriteIds: StateFlow<Set<Long>> = observeFavoriteIds()

    val uiState: StateFlow<PlaylistDetailsUiState> = combine(
        observePlaylists(),
        libraryTracks,
        isLoadingTracks,
        loadFailed,
    ) { playlists, tracks, loading, failed ->
        val playlist = playlists.firstOrNull { it.id == playlistId }
        val tracksById = tracks.orEmpty().associateBy { it.id }
        PlaylistDetailsUiState(
            isLoading = loading,
            loadFailed = failed,
            isTracksLoaded = tracks != null,
            playlist = playlist,
            tracks = playlist?.trackIds?.mapNotNull { tracksById[it] } ?: emptyList(),
            libraryTracks = tracks.orEmpty(),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = PlaylistDetailsUiState(),
    )

    fun loadTracks() {
        if (isLoadingTracks.value || libraryTracks.value != null) return
        isLoadingTracks.value = true
        loadFailed.value = false
        viewModelScope.launch {
            runCatching { getTracks() }
                .onSuccess { tracks -> libraryTracks.value = tracks }
                .onFailure { loadFailed.value = true }
            isLoadingTracks.value = false
        }
    }

    fun onTrackClick(index: Int) {
        playerController.playQueue(uiState.value.tracks, index)
    }

    fun onToggleTrack(trackId: Long) {
        toggleTrackInPlaylist(playlistId, trackId)
    }

    fun onToggleFavorite(trackId: Long) {
        viewModelScope.launch {
            toggleFavorite(trackId)
        }
    }

    fun onRenamePlaylist(name: String) {
        renamePlaylist(playlistId, name)
    }

    fun onDeletePlaylist() {
        deletePlaylist(playlistId)
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}