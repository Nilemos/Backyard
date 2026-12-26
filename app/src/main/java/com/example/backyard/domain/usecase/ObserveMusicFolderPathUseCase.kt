package com.example.backyard.domain.usecase

import com.example.backyard.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

class ObserveMusicFolderPathUseCase @Inject constructor(
    private val repository: SettingsRepository,
) {

    operator fun invoke(): StateFlow<String?> = repository.musicFolderPath
}
