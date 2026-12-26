package com.example.backyard.ui.details

import com.example.backyard.domain.model.Track

data class AlbumDetailsUiState(
    val isLoading: Boolean = false,
    val albumTitle: String? = null,
    val albumArtist: String? = null,
    val albumArtUri: String? = null,
    val totalDurationMs: Long = 0L,
    val tracks: List<Track> = emptyList(),
    val loadFailed: Boolean = false,
)
