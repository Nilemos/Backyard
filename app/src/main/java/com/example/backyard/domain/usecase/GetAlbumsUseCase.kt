package com.example.backyard.domain.usecase

import com.example.backyard.domain.model.Album
import com.example.backyard.domain.model.Track
import com.example.backyard.domain.repository.TrackRepository
import javax.inject.Inject

class GetAlbumsUseCase @Inject constructor(
    private val repository: TrackRepository,
) {

    fun getCachedAlbums(): List<Album>? =
        repository.getCachedTracks()?.toAlbums()

    suspend operator fun invoke(): List<Album> =
        repository.getTracks().toAlbums()

    private fun List<Track>.toAlbums(): List<Album> =
        filter { track -> track.albumId > 0 && !track.album.isNullOrBlank() }
            .groupBy { track -> track.albumId }
            .map { (albumId, tracks) ->
                Album(
                    id = albumId,
                    title = tracks.first().album,
                    artist = tracks.firstNotNullOfOrNull { track -> track.artist },
                    trackCount = tracks.size,
                    totalDurationMs = tracks.sumOf { track -> track.durationMs },
                    albumArtUri = tracks.first().albumArtUri,
                )
            }
            .sortedWith(
                compareBy<Album> { album -> album.title?.lowercase() }
                    .thenBy { album -> album.artist?.lowercase() },
            )
}
