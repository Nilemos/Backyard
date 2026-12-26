package com.example.backyard.ui.details

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.backyard.domain.model.Playlist
import com.example.backyard.domain.model.Track
import com.example.backyard.domain.player.PlayerController
import com.example.backyard.domain.usecase.CreatePlaylistUseCase
import com.example.backyard.domain.usecase.GetTrackByIdUseCase
import com.example.backyard.domain.usecase.ObserveFavoriteIdsUseCase
import com.example.backyard.domain.usecase.ObservePlaylistsUseCase
import com.example.backyard.domain.usecase.ToggleFavoriteUseCase
import com.example.backyard.domain.usecase.ToggleTrackInPlaylistUseCase
import com.example.backyard.ui.navigation.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TrackDetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    getTrackById: GetTrackByIdUseCase,
    private val playerController: PlayerController,
    observeFavoriteIds: ObserveFavoriteIdsUseCase,
    private val toggleFavorite: ToggleFavoriteUseCase,
    observePlaylists: ObservePlaylistsUseCase,
    private val toggleTrackInPlaylist: ToggleTrackInPlaylistUseCase,
    private val createPlaylist: CreatePlaylistUseCase,
) : ViewModel() {

    private val trackId: Long = requireNotNull(savedStateHandle[Routes.TRACK_DETAILS_ARG])

    private val trackFlow = MutableStateFlow<Track?>(null)

    val uiState: StateFlow<TrackDetailsUiState> =
        combine(trackFlow, playerController.state) { track, playerState ->
            val displayTrack = playerState.currentTrack ?: track
            TrackDetailsUiState(
                track = displayTrack,
                isPlaying = playerState.isPlaying,
                isBuffering = playerState.isBuffering,
                positionMs = playerState.positionMs,
                durationMs = playerState.durationMs.takeIf { it > 0L }
                    ?: (displayTrack?.durationMs ?: 0L),
                isShuffleEnabled = playerState.isShuffleEnabled,
                repeatMode = playerState.repeatMode,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = TrackDetailsUiState(),
        )

    val isFavorite: StateFlow<Boolean> = combine(
        uiState.map { state -> state.track?.id },
        observeFavoriteIds(),
    ) { currentTrackId, favoriteIds ->
        currentTrackId != null && currentTrackId in favoriteIds
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = false,
    )

    val playlists: StateFlow<List<Playlist>> = observePlaylists()

    val playlistIdsWithTrack: StateFlow<Set<Long>> = combine(
        uiState.map { state -> state.track?.id },
        observePlaylists(),
    ) { currentTrackId, playlists ->
        if (currentTrackId == null) {
            emptySet()
        } else {
            playlists
                .filter { playlist -> currentTrackId in playlist.trackIds }
                .map { playlist -> playlist.id }
                .toSet()
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = emptySet(),
    )

    init {
        viewModelScope.launch {
            trackFlow.value = getTrackById(trackId)
        }
    }

    fun onPlayPauseClick() {
        playerController.togglePlayPause()
    }

    fun onSeekTo(positionMs: Long) {
        playerController.seekTo(positionMs)
    }

    fun onNextClick() {
        playerController.skipToNext()
    }

    fun onPreviousClick() {
        playerController.skipToPrevious()
    }

    fun onToggleShuffleClick() {
        playerController.toggleShuffle()
    }

    fun onCycleRepeatClick() {
        playerController.cycleRepeatMode()
    }

    fun onToggleFavoriteClick() {
        uiState.value.track?.id?.let { trackId ->
            viewModelScope.launch {
                toggleFavorite(trackId)
            }
        }
    }

    fun onToggleTrackInPlaylist(playlistId: Long) {
        uiState.value.track?.id?.let { trackId ->
            toggleTrackInPlaylist(playlistId, trackId)
        }
    }

    fun onCreateAndAddToPlaylist(name: String) {
        val trackId = uiState.value.track?.id ?: return
        val playlist = createPlaylist(name)
        toggleTrackInPlaylist(playlist.id, trackId)
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
