package com.example.backyard.ui.details

import com.example.backyard.domain.model.Track
import com.example.backyard.domain.player.RepeatMode

data class TrackDetailsUiState(
    val track: Track? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isShuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
)
