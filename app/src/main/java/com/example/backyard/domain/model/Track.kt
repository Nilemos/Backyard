package com.example.backyard.domain.model

data class Track(
    val id: Long,
    val title: String?,
    val artist: String?,
    val album: String?,
    val albumId: Long,
    val durationMs: Long,
    val uri: String,
    val albumArtUri: String?,
)