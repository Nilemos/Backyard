package com.example.backyard.domain.repository

import com.example.backyard.domain.model.ThemeMode
import kotlinx.coroutines.flow.StateFlow

interface SettingsRepository {

    val themeMode: StateFlow<ThemeMode>

    val musicFolderPath: StateFlow<String?>

    fun setThemeMode(mode: ThemeMode)

    fun setMusicFolder(uriString: String): Boolean

    fun clearMusicFolder()
}
