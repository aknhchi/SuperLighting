package com.example.superlighting.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.videoWallpaperDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "video_wallpaper_prefs"
)

@Singleton
class VideoWallpaperDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {

    companion object {
        private val KEY_VIDEO_PATH = stringPreferencesKey("video_wallpaper_path")
    }

    val videoPathFlow: Flow<String?> = context.videoWallpaperDataStore.data.map { preferences ->
        preferences[KEY_VIDEO_PATH]
    }

    suspend fun saveVideoPath(path: String) {
        context.videoWallpaperDataStore.edit { preferences ->
            preferences[KEY_VIDEO_PATH] = path
        }
    }
}
