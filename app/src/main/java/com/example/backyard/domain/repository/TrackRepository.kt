package com.example.backyard.domain.repository

import com.example.backyard.domain.model.Track

interface TrackRepository {

    fun getCachedTracks(): List<Track>?

    suspend fun getTracks(): List<Track>

    suspend fun getTrackById(id: Long): Track?
}