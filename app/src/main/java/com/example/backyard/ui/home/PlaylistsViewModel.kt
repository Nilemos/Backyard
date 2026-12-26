package com.example.backyard.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.backyard.domain.model.Playlist
import com.example.backyard.domain.model.Track
import com.example.backyard.domain.usecase.CreatePlaylistUseCase
import com.example.backyard.domain.usecase.DeletePlaylistUseCase
import com.example.backyard.domain.usecase.GetTracksUseCase
import com.example.backyard.domain.usecase.ObserveMusicFolderPathUseCase
import com.example.backyard.domain.usecase.ObservePlaylistsUseCase
import com.example.backyard.domain.usecase.RenamePlaylistUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PlaylistsViewModel @Inject constructor(
    observePlaylists: ObservePlaylistsUseCase,
    private val getTracks: GetTracksUseCase,
    private val createPlaylist: CreatePlaylistUseCase,
    private val renamePlaylist: RenamePlaylistUseCase,
    private val deletePlaylist: DeletePlaylistUseCase,
    observeMusicFolderPath: ObserveMusicFolderPathUseCase,
) : ViewModel() {

    val musicFolderPath: StateFlow<String?> = observeMusicFolderPath()
    private val playlists = observePlaylists()
    private val cachedTracks = getTracks.getCachedTracks()
    private val libraryTracks = MutableStateFlow(cachedTracks)
    private var loadedFolderPath: String? =
        if (cachedTracks != null) musicFolderPath.value else null
    private var isLoadingTracks = false

    val uiState: StateFlow<PlaylistsUiState> = combine(
        playlists,
        libraryTracks,
    ) { playlists, tracks ->
        buildUiState(playlists, tracks)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = buildUiState(playlists.value, cachedTracks),
    )

    private fun buildUiState(
        playlists: List<Playlist>,
        tracks: List<Track>?,
    ): PlaylistsUiState {
        val tracksById = tracks.orEmpty().associateBy { it.id }
        return PlaylistsUiState(
            isTracksLoaded = tracks != null,
            playlists = playlists
                .sortedWith(compareBy { playlist -> playlist.name.lowercase() })
                .map { playlist ->
                    val playlistTracks = playlist.trackIds.mapNotNull { tracksById[it] }
                    PlaylistUiItem(
                        playlist = playlist,
                        trackCount = playlistTracks.size,
                        totalDurationMs = playlistTracks.sumOf { it.durationMs },
                    )
                },
        )
    }

    fun loadTracks(folderPath: String? = null) {
        if (isLoadingTracks) return
        if (libraryTracks.value != null && loadedFolderPath == folderPath) return
        isLoadingTracks = true
        viewModelScope.launch {
            val tracks = runCatching { getTracks() }.getOrNull()
            if (tracks != null) {
                libraryTracks.value = tracks
                loadedFolderPath = folderPath
            }
            isLoadingTracks = false
        }
    }

    fun onCreatePlaylist(name: String) {
        createPlaylist(name)
    }

    fun onRenamePlaylist(playlistId: Long, name: String) {
        renamePlaylist(playlistId, name)
    }

    fun onDeletePlaylist(playlistId: Long) {
        deletePlaylist(playlistId)
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}