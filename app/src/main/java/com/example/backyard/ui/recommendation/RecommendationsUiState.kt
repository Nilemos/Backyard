package com.example.backyard.ui.recommendation

import com.example.backyard.domain.model.Track

data class RecommendationsUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val tracks: List<Track> = emptyList(),
    val processed: Int = 0,
    val total: Int = 0,
    val hasError: Boolean = false,
)
