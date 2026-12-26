package com.example.backyard.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.backyard.domain.usecase.GetAlbumsUseCase
import com.example.backyard.domain.usecase.ObserveMusicFolderPathUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AlbumsViewModel @Inject constructor(
    private val getAlbums: GetAlbumsUseCase,
    observeMusicFolderPath: ObserveMusicFolderPathUseCase,
) : ViewModel() {

    val musicFolderPath: StateFlow<String?> = observeMusicFolderPath()
    private val cachedAlbums = getAlbums.getCachedAlbums()
    private val _uiState = MutableStateFlow(
        AlbumsUiState(
            isLoading = cachedAlbums == null,
            albums = cachedAlbums.orEmpty(),
        ),
    )
    val uiState: StateFlow<AlbumsUiState> = _uiState.asStateFlow()

    private var hasLoadedAlbums = cachedAlbums != null
    private var loadedFolderPath: String? =
        if (cachedAlbums != null) musicFolderPath.value else null
    private var isLoadInProgress = false

    fun loadAlbums(folderPath: String? = null) {
        if (isLoadInProgress) return
        if (hasLoadedAlbums && loadedFolderPath == folderPath) return
        isLoadInProgress = true
        _uiState.update { it.copy(isLoading = true, loadFailed = false) }
        viewModelScope.launch {
            val result = runCatching { getAlbums() }
            _uiState.update { state ->
                result.fold(
                    onSuccess = { albums ->
                        hasLoadedAlbums = true
                        loadedFolderPath = folderPath
                        state.copy(isLoading = false, albums = albums, loadFailed = false)
                    },
                    onFailure = { state.copy(isLoading = false, loadFailed = true) },
                )
            }
            isLoadInProgress = false
        }
    }
}
