package com.example.superlighting.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.superlighting.data.local.EdgePresetData
import com.example.superlighting.engine.EdgeLightingConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/** DataStore extension — single instance per application */
val Context.edgeDataStore: DataStore<Preferences> by preferencesDataStore(name = "edge_preferences")

/**
 * DataStore Preferences manager — lưu trữ cấu hình Edge Lighting.
 * An toàn thread, bất đồng bộ qua Flow — thay thế SharedPreferences theo chuẩn workflow.
 */
@Singleton
class EdgePreferencesManager @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {

    companion object {
        private val KEY_COLOR_PRESET = intPreferencesKey("color_preset_index")
        private val KEY_BORDER_WIDTH = floatPreferencesKey("border_width")
        private val KEY_ANIMATION_DURATION = longPreferencesKey("animation_duration")
        private val KEY_CORNER_RADIUS = floatPreferencesKey("corner_radius")
        private val KEY_IS_ALL_APPS_ENABLED = booleanPreferencesKey("is_all_apps_enabled")
        private val KEY_IS_CALLER_ID_ENABLED = booleanPreferencesKey("is_caller_id_enabled")
        private val KEY_IS_NOTIFICATION_ENABLED = booleanPreferencesKey("is_notification_enabled")
        private val KEY_IS_HOME_SCREEN_ENABLED = booleanPreferencesKey("is_home_screen_enabled")
    }

    /**
     * Flow phát ra EdgeLightingConfig mỗi khi user thay đổi bất kỳ setting nào.
     * Service và Fragment đều subscribe flow này để reactive update.
     */
    val edgeConfig: Flow<EdgeLightingConfig> = dataStore.data.map { prefs ->
        val presetIndex = prefs[KEY_COLOR_PRESET] ?: 0
        val colors = EdgePresetData.getPresetColors(presetIndex)

        EdgeLightingConfig(
            colorPresetIndex = presetIndex,
            colors = colors,
            borderWidth = prefs[KEY_BORDER_WIDTH] ?: EdgeLightingConfig.DEFAULT_BORDER_WIDTH,
            animationDuration = prefs[KEY_ANIMATION_DURATION] ?: EdgeLightingConfig.DEFAULT_ANIMATION_DURATION,
            cornerRadius = prefs[KEY_CORNER_RADIUS] ?: EdgeLightingConfig.DEFAULT_CORNER_RADIUS,
            isAllAppsEnabled = prefs[KEY_IS_ALL_APPS_ENABLED] ?: false,
            isCallerIdEnabled = prefs[KEY_IS_CALLER_ID_ENABLED] ?: false,
            isNotificationEnabled = prefs[KEY_IS_NOTIFICATION_ENABLED] ?: false,
            isHomeScreenEnabled = prefs[KEY_IS_HOME_SCREEN_ENABLED] ?: false
        )
    }

    suspend fun saveColorPreset(index: Int) {
        dataStore.edit { prefs ->
            prefs[KEY_COLOR_PRESET] = index
        }
    }

    suspend fun saveBorderWidth(width: Float) {
        dataStore.edit { prefs ->
            prefs[KEY_BORDER_WIDTH] = width.coerceIn(
                EdgeLightingConfig.MIN_BORDER_WIDTH,
                EdgeLightingConfig.MAX_BORDER_WIDTH
            )
        }
    }

    suspend fun saveAnimationDuration(duration: Long) {
        dataStore.edit { prefs ->
            prefs[KEY_ANIMATION_DURATION] = duration.coerceIn(
                EdgeLightingConfig.MIN_ANIMATION_DURATION,
                EdgeLightingConfig.MAX_ANIMATION_DURATION
            )
        }
    }

    suspend fun saveCornerRadius(radius: Float) {
        dataStore.edit { prefs ->
            prefs[KEY_CORNER_RADIUS] = radius
        }
    }

    suspend fun setAllAppsEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_IS_ALL_APPS_ENABLED] = enabled
            if (enabled) {
                // Tắt CallerID nếu AllApps bật (mutual exclusive theo plan)
                prefs[KEY_IS_CALLER_ID_ENABLED] = false
                prefs[KEY_IS_HOME_SCREEN_ENABLED] = false
            }
        }
    }

    suspend fun setCallerIdEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_IS_CALLER_ID_ENABLED] = enabled
            if (enabled) {
                // Tắt AllApps nếu CallerID bật
                prefs[KEY_IS_ALL_APPS_ENABLED] = false
            }
        }
    }

    suspend fun setNotificationEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_IS_NOTIFICATION_ENABLED] = enabled
        }
    }

    suspend fun setHomeScreenEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_IS_HOME_SCREEN_ENABLED] = enabled
            if (enabled) {
                prefs[KEY_IS_ALL_APPS_ENABLED] = false
            }
        }
    }
}
