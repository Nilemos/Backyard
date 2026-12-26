package com.example.backyard.ui.settings

import com.example.backyard.domain.model.ThemeMode

data class SettingsUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val musicFolderPath: String? = null,
)
