package com.example.backyard.ui.home

import com.example.backyard.domain.model.Track

data class HomeUiState(
    val isLoading: Boolean = false,
    val tracks: List<Track> = emptyList(),
    val query: String = "",
    val sortDescending: Boolean = false,
    val loadFailed: Boolean = false,
)
