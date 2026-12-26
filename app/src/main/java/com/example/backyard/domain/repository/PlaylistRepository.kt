package com.example.backyard.domain.repository

import com.example.backyard.domain.model.Playlist
import kotlinx.coroutines.flow.StateFlow

interface PlaylistRepository {

    val playlists: StateFlow<List<Playlist>>

    fun createPlaylist(name: String, trackIds: List<Long> = emptyList()): Playlist

    fun renamePlaylist(playlistId: Long, name: String)

    fun deletePlaylist(playlistId: Long)

    fun toggleTrackInPlaylist(playlistId: Long, trackId: Long)
}