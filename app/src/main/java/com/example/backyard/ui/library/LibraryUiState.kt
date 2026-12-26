package com.example.backyard.ui.library

import com.example.backyard.domain.model.Track

data class LibraryUiState(
    val isLoading: Boolean = false,
    val tracks: List<Track> = emptyList(),
    val loadFailed: Boolean = false,
)