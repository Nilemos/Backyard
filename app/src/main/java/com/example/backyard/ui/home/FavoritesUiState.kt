package com.example.backyard.ui.home

import com.example.backyard.domain.model.Track

data class FavoritesUiState(
    val isLoading: Boolean = false,
    val tracks: List<Track> = emptyList(),
    val loadFailed: Boolean = false,
)
