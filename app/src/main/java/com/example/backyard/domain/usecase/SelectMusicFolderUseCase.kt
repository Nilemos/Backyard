package com.example.backyard.domain.usecase

import com.example.backyard.domain.repository.SettingsRepository
import javax.inject.Inject

class SelectMusicFolderUseCase @Inject constructor(
    private val repository: SettingsRepository,
) {

    operator fun invoke(uriString: String): Boolean =
        repository.setMusicFolder(uriString)
}
