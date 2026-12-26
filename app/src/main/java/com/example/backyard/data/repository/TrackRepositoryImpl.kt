package com.example.backyard.data.repository

import com.example.backyard.data.local.MediaStoreTrackDataSource
import com.example.backyard.data.mapper.toDomain
import com.example.backyard.domain.model.Track
import com.example.backyard.domain.repository.SettingsRepository
import com.example.backyard.domain.repository.TrackRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TrackRepositoryImpl @Inject constructor(
    private val dataSource: MediaStoreTrackDataSource,
    private val settingsRepository: SettingsRepository,
) : TrackRepository {

    private data class CachedTracks(
        val folderPath: String?,
        val tracks: List<Track>,
    )

    @Volatile
    private var cache: CachedTracks? = null

    override fun getCachedTracks(): List<Track>? {
        val folderPath = settingsRepository.musicFolderPath.value
        return cache?.takeIf { it.folderPath == folderPath }?.tracks
    }

    override suspend fun getTracks(): List<Track> {
        val folderPath = settingsRepository.musicFolderPath.value
        cache?.takeIf { it.folderPath == folderPath }?.let { return it.tracks }
        val tracks = dataSource.loadTracks(folderPath).map { it.toDomain() }
        cache = CachedTracks(folderPath, tracks)
        return tracks
    }

    override suspend fun getTrackById(id: Long): Track? =
        getTracks().firstOrNull { it.id == id }
}
