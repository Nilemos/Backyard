package com.example.backyard.domain.usecase

import com.example.backyard.domain.model.ThemeMode
import com.example.backyard.domain.repository.SettingsRepository
import javax.inject.Inject

class SetThemeModeUseCase @Inject constructor(
    private val repository: SettingsRepository,
) {

    operator fun invoke(mode: ThemeMode) {
        repository.setThemeMode(mode)
    }
}
