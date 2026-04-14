package com.example.superlighting.domain.repository

import com.example.superlighting.domain.model.LiveWallpaperSource
import kotlinx.coroutines.flow.Flow

interface LiveWallpaperSourceRepository {
    fun getLiveWallpaperSource(): Flow<LiveWallpaperSource>
    suspend fun saveLiveWallpaperSource(source: String, remoteType: Int, target: String)
}