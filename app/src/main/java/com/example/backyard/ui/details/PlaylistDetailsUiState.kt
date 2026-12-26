package com.example.backyard.ui.details

import com.example.backyard.domain.model.Playlist
import com.example.backyard.domain.model.Track

data class PlaylistDetailsUiState(
    val isLoading: Boolean = false,
    val loadFailed: Boolean = false,
    val isTracksLoaded: Boolean = false,
    val playlist: Playlist? = null,
    val tracks: List<Track> = emptyList(),
    val libraryTracks: List<Track> = emptyList(),
)