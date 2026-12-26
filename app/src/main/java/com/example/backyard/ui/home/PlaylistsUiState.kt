package com.example.backyard.ui.home

import com.example.backyard.domain.model.Playlist

data class PlaylistsUiState(
    val isTracksLoaded: Boolean = false,
    val playlists: List<PlaylistUiItem> = emptyList(),
)

data class PlaylistUiItem(
    val playlist: Playlist,
    val trackCount: Int,
    val totalDurationMs: Long,
)