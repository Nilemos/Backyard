package com.example.backyard.ui.components

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.backyard.domain.player.PlayerController
import com.example.backyard.domain.player.PlayerState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MiniPlayerViewModel @Inject constructor(
    private val playerController: PlayerController,
) : ViewModel() {

    val playerState: StateFlow<PlayerState> = playerController.state
        .map { state -> state.copy(positionMs = 0L, durationMs = 0L) }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = playerController.state.value.copy(positionMs = 0L, durationMs = 0L),
        )

    fun onPlayPauseClick() {
        playerController.togglePlayPause()
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
