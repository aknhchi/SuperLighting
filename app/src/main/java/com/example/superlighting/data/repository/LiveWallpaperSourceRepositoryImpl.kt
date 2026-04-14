package com.example.superlighting.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.superlighting.domain.model.LiveWallpaperSource
import com.example.superlighting.domain.repository.LiveWallpaperSourceRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class LiveWallpaperSourceRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>
) : LiveWallpaperSourceRepository {

    companion object {
        private val KEY_LIVE_WALLPAPER_SOURCE = stringPreferencesKey("live_wallpaper_source")
        private val KEY_LIVE_WALLPAPER_TYPE = intPreferencesKey("live_wallpaper_type")
        private val KEY_LIVE_WALLPAPER_TARGET = stringPreferencesKey("live_wallpaper_target")
    }

    override fun getLiveWallpaperSource(): Flow<LiveWallpaperSource> {
        return dataStore.data.map { preferences ->
            LiveWallpaperSource(
                source = preferences[KEY_LIVE_WALLPAPER_SOURCE].orEmpty(),
                remoteType = preferences[KEY_LIVE_WALLPAPER_TYPE] ?: LiveWallpaperSource.REMOTE_TYPE_IMAGE,
                target = preferences[KEY_LIVE_WALLPAPER_TARGET] ?: LiveWallpaperSource.TARGET_BOTH
            )
        }
    }

    override suspend fun saveLiveWallpaperSource(source: String, remoteType: Int, target: String) {
        dataStore.edit { preferences ->
            preferences[KEY_LIVE_WALLPAPER_SOURCE] = source
            preferences[KEY_LIVE_WALLPAPER_TYPE] = remoteType
            preferences[KEY_LIVE_WALLPAPER_TARGET] = target
        }
    }
}