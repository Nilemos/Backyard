package com.example.backyard.domain.usecase

import com.example.backyard.domain.model.ThemeMode
import com.example.backyard.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

class ObserveThemeModeUseCase @Inject constructor(
    private val repository: SettingsRepository,
) {

    operator fun invoke(): StateFlow<ThemeMode> = repository.themeMode
}
