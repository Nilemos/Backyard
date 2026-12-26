package com.example.backyard.ui.home

import com.example.backyard.domain.model.Album

data class AlbumsUiState(
    val isLoading: Boolean = false,
    val albums: List<Album> = emptyList(),
    val loadFailed: Boolean = false,
)
