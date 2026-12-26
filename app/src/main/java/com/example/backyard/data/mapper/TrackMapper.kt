package com.example.backyard.data.mapper

import android.content.ContentUris
import android.provider.MediaStore
import androidx.core.net.toUri
import com.example.backyard.data.local.TrackEntity
import com.example.backyard.domain.model.Track

private const val MEDIA_UNKNOWN_VALUE = "<unknown>"
private const val ALBUM_ART_PATH = "content://media/external/audio/albumart"

fun TrackEntity.toDomain(): Track {
    val artUri = if (albumId > 0) {
        ContentUris.withAppendedId(ALBUM_ART_PATH.toUri(), albumId).toString()
    } else {
        null
    }
    return Track(
        id = id,
        title = title.sanitized(),
        artist = artist.sanitized(),
        album = album.sanitized(),
        albumId = albumId,
        durationMs = durationMs,
        uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
            .toString(),
        albumArtUri = artUri,
    )
}

private fun String?.sanitized(): String? =
    takeUnless { it.isNullOrBlank() || it == MEDIA_UNKNOWN_VALUE }