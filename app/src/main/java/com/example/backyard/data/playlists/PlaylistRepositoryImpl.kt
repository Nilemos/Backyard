package com.example.backyard.data.playlists

import android.content.Context
import androidx.core.content.edit
import com.example.backyard.domain.model.Playlist
import com.example.backyard.domain.repository.PlaylistRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PlaylistRepositoryImpl @Inject constructor(
    @ApplicationContext context: Context,
) : PlaylistRepository {

    private val preferences = context.applicationContext
        .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    private val _playlists = MutableStateFlow(readPlaylists())
    override val playlists: StateFlow<List<Playlist>> = _playlists.asStateFlow()

    override fun createPlaylist(name: String, trackIds: List<Long>): Playlist {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) {
            throw IllegalArgumentException("Playlist name must not be blank")
        }
        val playlist = Playlist(
            id = generateId(),
            name = trimmedName,
            createdAt = System.currentTimeMillis(),
            trackIds = trackIds.distinct().filter { it > 0L },
        )
        savePlaylists(_playlists.value + playlist)
        return playlist
    }

    override fun renamePlaylist(playlistId: Long, name: String) {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) return
        savePlaylists(
            _playlists.value.map { playlist ->
                if (playlist.id == playlistId) {
                    playlist.copy(name = trimmedName)
                } else {
                    playlist
                }
            },
        )
    }

    override fun deletePlaylist(playlistId: Long) {
        savePlaylists(_playlists.value.filterNot { it.id == playlistId })
    }

    override fun toggleTrackInPlaylist(playlistId: Long, trackId: Long) {
        savePlaylists(
            _playlists.value.map { playlist ->
                if (playlist.id != playlistId) return@map playlist
                val trackIds = if (trackId in playlist.trackIds) {
                    playlist.trackIds - trackId
                } else {
                    playlist.trackIds + trackId
                }
                playlist.copy(trackIds = trackIds)
            },
        )
    }

    private fun generateId(): Long {
        val existingId = _playlists.value.maxOfOrNull { it.id } ?: 0L
        return maxOf(existingId, System.currentTimeMillis()) + 1
    }

    private fun readPlaylists(): List<Playlist> {
        val raw = preferences.getString(KEY_PLAYLISTS, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val objectValue = array.optJSONObject(index) ?: return@mapNotNull null
                val trackIdsArray = objectValue.optJSONArray(KEY_TRACK_IDS)
                Playlist(
                    id = objectValue.optLong(KEY_ID),
                    name = objectValue.optString(KEY_NAME),
                    createdAt = objectValue.optLong(KEY_CREATED_AT),
                    trackIds = (0 until (trackIdsArray?.length() ?: 0))
                        .mapNotNull { trackIndex -> trackIdsArray?.optLong(trackIndex) }
                        .filter { it > 0L },
                ).takeIf { it.id > 0L && it.name.isNotBlank() }
            }
        }.getOrDefault(emptyList())
    }

    private fun savePlaylists(playlists: List<Playlist>) {
        val array = JSONArray()
        playlists.forEach { playlist ->
            val trackIds = JSONArray()
            playlist.trackIds.forEach { trackId -> trackIds.put(trackId) }
            array.put(
                JSONObject()
                    .put(KEY_ID, playlist.id)
                    .put(KEY_NAME, playlist.name)
                    .put(KEY_CREATED_AT, playlist.createdAt)
                    .put(KEY_TRACK_IDS, trackIds),
            )
        }
        preferences.edit {
            putString(KEY_PLAYLISTS, array.toString())
        }
        _playlists.value = playlists
    }

    private companion object {
        const val PREFERENCES_NAME = "backyard_playlists"
        const val KEY_PLAYLISTS = "playlists"
        const val KEY_ID = "id"
        const val KEY_NAME = "name"
        const val KEY_CREATED_AT = "createdAt"
        const val KEY_TRACK_IDS = "trackIds"
    }
}