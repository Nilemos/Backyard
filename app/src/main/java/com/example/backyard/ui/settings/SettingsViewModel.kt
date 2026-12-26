package com.example.backyard.ui.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.backyard.domain.model.ThemeMode
import com.example.backyard.domain.usecase.ClearMusicFolderUseCase
import com.example.backyard.domain.usecase.ObserveMusicFolderPathUseCase
import com.example.backyard.domain.usecase.ObserveThemeModeUseCase
import com.example.backyard.domain.usecase.SelectMusicFolderUseCase
import com.example.backyard.domain.usecase.SetThemeModeUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    observeThemeMode: ObserveThemeModeUseCase,
    private val setThemeMode: SetThemeModeUseCase,
    observeMusicFolderPath: ObserveMusicFolderPathUseCase,
    private val selectMusicFolder: SelectMusicFolderUseCase,
    private val clearMusicFolder: ClearMusicFolderUseCase,
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = combine(
        observeThemeMode(),
        observeMusicFolderPath(),
    ) { themeMode, musicFolderPath ->
        SettingsUiState(
            themeMode = themeMode,
            musicFolderPath = musicFolderPath,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = SettingsUiState(),
    )

    fun onThemeModeSelected(mode: ThemeMode) {
        setThemeMode(mode)
    }

    fun onFolderSelected(uri: Uri) {
        selectMusicFolder(uri.toString())
    }

    fun onClearFolder() {
        clearMusicFolder()
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
