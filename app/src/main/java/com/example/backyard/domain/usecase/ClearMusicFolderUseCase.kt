package com.example.backyard.domain.usecase

import com.example.backyard.domain.repository.SettingsRepository
import javax.inject.Inject

class ClearMusicFolderUseCase @Inject constructor(
    private val repository: SettingsRepository,
) {

    operator fun invoke() {
        repository.clearMusicFolder()
    }
}
