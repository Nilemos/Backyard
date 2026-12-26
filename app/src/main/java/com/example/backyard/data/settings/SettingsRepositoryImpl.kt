package com.example.backyard.data.settings

import android.content.Context
import androidx.core.content.edit
import androidx.core.net.toUri
import com.example.backyard.domain.model.ThemeMode
import com.example.backyard.domain.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    @ApplicationContext context: Context,
) : SettingsRepository {

    private val appContext = context.applicationContext
    private val preferences = appContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    private val folderPathResolver = FolderPathResolver(appContext)

    private val _themeMode = MutableStateFlow(readThemeMode())
    override val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _musicFolderPath = MutableStateFlow(
        preferences.getString(KEY_MUSIC_FOLDER_PATH, null),
    )
    override val musicFolderPath: StateFlow<String?> = _musicFolderPath.asStateFlow()

    override fun setThemeMode(mode: ThemeMode) {
        preferences.edit {
            putString(KEY_THEME_MODE, mode.name)
        }
        _themeMode.value = mode
    }

    override fun setMusicFolder(uriString: String): Boolean {
        val uri = runCatching { uriString.toUri() }.getOrNull() ?: return false
        val folderPath = folderPathResolver.resolve(uri) ?: return false
        folderPathResolver.takeReadPermission(uri)
        preferences.edit {
            putString(KEY_MUSIC_FOLDER_URI, uri.toString())
            putString(KEY_MUSIC_FOLDER_PATH, folderPath)
        }
        _musicFolderPath.value = folderPath
        return true
    }

    override fun clearMusicFolder() {
        preferences.edit {
            remove(KEY_MUSIC_FOLDER_URI)
            remove(KEY_MUSIC_FOLDER_PATH)
        }
        _musicFolderPath.value = null
    }

    private fun readThemeMode(): ThemeMode {
        val stored = preferences.getString(KEY_THEME_MODE, null)
        return ThemeMode.entries.firstOrNull { mode -> mode.name == stored } ?: ThemeMode.SYSTEM
    }

    private companion object {
        const val PREFERENCES_NAME = "backyard_settings"
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_MUSIC_FOLDER_URI = "music_folder_uri"
        const val KEY_MUSIC_FOLDER_PATH = "music_folder_path"
    }
}
