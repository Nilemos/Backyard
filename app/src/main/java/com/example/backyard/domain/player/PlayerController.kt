package com.example.backyard.domain.player

import com.example.backyard.domain.model.Track
import kotlinx.coroutines.flow.StateFlow

interface PlayerController {

    val state: StateFlow<PlayerState>

    fun playQueue(tracks: List<Track>, startIndex: Int)

    fun playQueueItem(trackId: Long)

    fun togglePlayPause()

    fun seekTo(positionMs: Long)

    fun skipToNext()

    fun skipToPrevious()

    fun toggleShuffle()

    fun cycleRepeatMode()
}
