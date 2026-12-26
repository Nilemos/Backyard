package com.example.backyard.ui.recommendation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.backyard.domain.player.PlayerController
import com.example.backyard.domain.usecase.GetRecommendationsUseCase
import com.example.backyard.domain.usecase.ObserveFavoriteIdsUseCase
import com.example.backyard.domain.usecase.ObserveRecommendationIndexStatusUseCase
import com.example.backyard.domain.usecase.RecordTrackSkipUseCase
import com.example.backyard.domain.usecase.ToggleFavoriteUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject

@HiltViewModel
class RecommendationsViewModel @Inject constructor(
    private val getRecommendations: GetRecommendationsUseCase,
    observeIndexStatus: ObserveRecommendationIndexStatusUseCase,
    private val recordTrackSkip: RecordTrackSkipUseCase,
    observeFavoriteIds: ObserveFavoriteIdsUseCase,
    private val toggleFavorite: ToggleFavoriteUseCase,
    private val playerController: PlayerController,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RecommendationsUiState())
    val uiState: StateFlow<RecommendationsUiState> = _uiState.asStateFlow()

    val favoriteIds: StateFlow<Set<Long>> = observeFavoriteIds()
    val currentTrackId: StateFlow<Long?> = playerController.state
        .map { state -> state.currentTrack?.id }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = playerController.state.value.currentTrack?.id,
        )

    private val loadMutex = Mutex()
    private var loadJob: Job? = null
    private var hasLoadedOnce = false

    init {
        viewModelScope.launch {
            observeIndexStatus().collect { status ->
                _uiState.update { state ->
                    if (state.isLoading || state.isRefreshing) {
                        state.copy(
                            processed = status.processed,
                            total = status.total,
                        )
                    } else {
                        state
                    }
                }
            }
        }
    }

    fun loadRecommendations() {
        if (hasLoadedOnce || loadJob?.isActive == true) return
        loadJob = viewModelScope.launch {
            loadMutex.withLock {
                performLoad(showLoading = true)
            }
        }
    }

    fun refreshRecommendations() {
        if (loadJob?.isActive == true) return
        val showFullLoading = !hasLoadedOnce && _uiState.value.tracks.isEmpty()
        if (!showFullLoading) {
            _uiState.update { state ->
                state.copy(isRefreshing = true, hasError = false)
            }
        }
        loadJob = viewModelScope.launch {
            loadMutex.withLock {
                performLoad(showLoading = showFullLoading)
            }
        }
    }

    fun onTrackClick(index: Int) {
        val tracks = _uiState.value.tracks
        if (tracks.isEmpty()) return
        playerController.playQueue(tracks, index.coerceIn(tracks.indices))
    }

    fun onFavoriteClick(trackId: Long) {
        viewModelScope.launch {
            try {
                toggleFavorite(trackId)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                return@launch
            }
            loadMutex.withLock {
                performLoad(showLoading = false)
            }
        }
    }

    fun onSkipClick(trackId: Long) {
        _uiState.update { state ->
            state.copy(tracks = state.tracks.filterNot { track -> track.id == trackId })
        }
        viewModelScope.launch {
            try {
                recordTrackSkip(trackId)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                return@launch
            }
            loadMutex.withLock {
                performLoad(showLoading = false)
            }
        }
    }

    private suspend fun performLoad(showLoading: Boolean) {
        if (showLoading) {
            _uiState.update { state ->
                state.copy(
                    isLoading = true,
                    isRefreshing = false,
                    tracks = emptyList(),
                    processed = 0,
                    total = 0,
                    hasError = false,
                )
            }
        }

        try {
            val recommendations = getRecommendations(
                limit = DEFAULT_RECOMMENDATIONS_LIMIT,
                excludeTrackId = currentTrackId.value,
            )
            hasLoadedOnce = true
            _uiState.update { state ->
                state.copy(
                    isLoading = false,
                    isRefreshing = false,
                    tracks = recommendations,
                    hasError = false,
                )
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            if (showLoading) {
                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        isRefreshing = false,
                        tracks = emptyList(),
                        hasError = true,
                    )
                }
            } else {
                _uiState.update { state ->
                    state.copy(isRefreshing = false)
                }
            }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
        const val DEFAULT_RECOMMENDATIONS_LIMIT = 30
    }
}
