package com.example.backyard.data.local

data class TrackEntity(
    val id: Long,
    val title: String?,
    val artist: String?,
    val album: String?,
    val durationMs: Long,
    val albumId: Long,
)