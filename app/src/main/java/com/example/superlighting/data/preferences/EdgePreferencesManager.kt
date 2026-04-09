package com.example.superlighting.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.superlighting.data.local.EdgePresetData
import com.example.superlighting.engine.AnimDirection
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
        private val KEY_CORNER_RADIUS_BOTTOM = floatPreferencesKey("corner_radius_bottom")
        private val KEY_ANIM_DIRECTION = stringPreferencesKey("anim_direction")
        private val KEY_IS_ALL_APPS_ENABLED = booleanPreferencesKey("is_all_apps_enabled")
        private val KEY_IS_CALLER_ID_ENABLED = booleanPreferencesKey("is_caller_id_enabled")
        private val KEY_IS_NOTIFICATION_ENABLED = booleanPreferencesKey("is_notification_enabled")
        private val KEY_IS_HOME_SCREEN_ENABLED = booleanPreferencesKey("is_home_screen_enabled")
        // Notch keys
        private val KEY_NOTCH_ENABLED = booleanPreferencesKey("notch_enabled")
        private val KEY_NOTCH_TYPE = stringPreferencesKey("notch_type")
        private val KEY_NOTCH_WIDTH_TOP = floatPreferencesKey("notch_width_top")
        private val KEY_NOTCH_WIDTH_BOTTOM = floatPreferencesKey("notch_width_bottom")
        private val KEY_NOTCH_HEIGHT = floatPreferencesKey("notch_height")
        private val KEY_NOTCH_RADIUS_TOP = floatPreferencesKey("notch_radius_top")
        private val KEY_NOTCH_RADIUS_BOTTOM = floatPreferencesKey("notch_radius_bottom")
        // Border style keys
        private val KEY_BORDER_STYLE_CATEGORY = stringPreferencesKey("border_style_category")
        private val KEY_BORDER_STYLE_ID = intPreferencesKey("border_style_id")
        // Background key
        private val KEY_BACKGROUND_ID = intPreferencesKey("background_id")
        private val KEY_BACKGROUND_URI = stringPreferencesKey("background_uri")
    }

    /**
     * Flow phát ra EdgeLightingConfig mỗi khi user thay đổi bất kỳ setting nào.
     * Service và Fragment đều subscribe flow này để reactive update.
     */
    val edgeConfig: Flow<EdgeLightingConfig> = dataStore.data.map { prefs ->
        val presetIndex = prefs[KEY_COLOR_PRESET] ?: 0
        val colors = EdgePresetData.getPresetColors(presetIndex)
        val directionName = prefs[KEY_ANIM_DIRECTION] ?: AnimDirection.CLOCKWISE.name

        EdgeLightingConfig(
            colorPresetIndex = presetIndex,
            colors = colors,
            borderWidth = prefs[KEY_BORDER_WIDTH] ?: EdgeLightingConfig.DEFAULT_BORDER_WIDTH,
            animationDuration = prefs[KEY_ANIMATION_DURATION] ?: EdgeLightingConfig.DEFAULT_ANIMATION_DURATION,
            cornerRadius = prefs[KEY_CORNER_RADIUS] ?: EdgeLightingConfig.DEFAULT_CORNER_RADIUS,
            cornerRadiusBottom = prefs[KEY_CORNER_RADIUS_BOTTOM] ?: EdgeLightingConfig.DEFAULT_CORNER_RADIUS,
            animDirection = runCatching { AnimDirection.valueOf(directionName) }
                .getOrDefault(AnimDirection.CLOCKWISE),
            notchEnabled = prefs[KEY_NOTCH_ENABLED] ?: false,
            notchType = prefs[KEY_NOTCH_TYPE] ?: EdgeLightingConfig.NOTCH_TYPE_FULL,
            notchWidthTop = prefs[KEY_NOTCH_WIDTH_TOP] ?: EdgeLightingConfig.DEFAULT_NOTCH_WIDTH,
            notchWidthBottom = prefs[KEY_NOTCH_WIDTH_BOTTOM] ?: EdgeLightingConfig.DEFAULT_NOTCH_WIDTH,
            notchHeight = prefs[KEY_NOTCH_HEIGHT] ?: EdgeLightingConfig.DEFAULT_NOTCH_HEIGHT,
            notchRadiusTop = prefs[KEY_NOTCH_RADIUS_TOP] ?: EdgeLightingConfig.DEFAULT_NOTCH_RADIUS,
            notchRadiusBottom = prefs[KEY_NOTCH_RADIUS_BOTTOM] ?: EdgeLightingConfig.DEFAULT_NOTCH_RADIUS,
            borderStyleCategory = prefs[KEY_BORDER_STYLE_CATEGORY] ?: "icon",
            borderStyleId = prefs[KEY_BORDER_STYLE_ID] ?: 0,
            backgroundId = prefs[KEY_BACKGROUND_ID] ?: EdgeLightingConfig.BACKGROUND_NONE_ID,
            backgroundUri = prefs[KEY_BACKGROUND_URI].orEmpty(),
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
            prefs[KEY_CORNER_RADIUS] = radius.coerceIn(
                EdgeLightingConfig.MIN_CORNER_RADIUS,
                EdgeLightingConfig.MAX_CORNER_RADIUS
            )
        }
    }

    suspend fun saveCornerRadiusBottom(radius: Float) {
        dataStore.edit { prefs ->
            prefs[KEY_CORNER_RADIUS_BOTTOM] = radius.coerceIn(
                EdgeLightingConfig.MIN_CORNER_RADIUS,
                EdgeLightingConfig.MAX_CORNER_RADIUS
            )
        }
    }

    suspend fun saveAnimDirection(direction: AnimDirection) {
        dataStore.edit { prefs ->
            prefs[KEY_ANIM_DIRECTION] = direction.name
        }
    }

    // === Notch ===

    suspend fun saveNotchEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_NOTCH_ENABLED] = enabled
        }
    }

    suspend fun saveNotchType(type: String) {
        dataStore.edit { prefs ->
            prefs[KEY_NOTCH_TYPE] = type
        }
    }

    suspend fun saveNotchWidthTop(value: Float) {
        dataStore.edit { prefs ->
            prefs[KEY_NOTCH_WIDTH_TOP] = value.coerceIn(
                EdgeLightingConfig.MIN_NOTCH_WIDTH,
                EdgeLightingConfig.MAX_NOTCH_WIDTH
            )
        }
    }

    suspend fun saveNotchWidthBottom(value: Float) {
        dataStore.edit { prefs ->
            prefs[KEY_NOTCH_WIDTH_BOTTOM] = value.coerceIn(
                EdgeLightingConfig.MIN_NOTCH_WIDTH,
                EdgeLightingConfig.MAX_NOTCH_WIDTH
            )
        }
    }

    suspend fun saveNotchHeight(value: Float) {
        dataStore.edit { prefs ->
            prefs[KEY_NOTCH_HEIGHT] = value.coerceIn(
                EdgeLightingConfig.MIN_NOTCH_HEIGHT,
                EdgeLightingConfig.MAX_NOTCH_HEIGHT
            )
        }
    }

    suspend fun saveNotchRadiusTop(value: Float) {
        dataStore.edit { prefs ->
            prefs[KEY_NOTCH_RADIUS_TOP] = value.coerceIn(
                EdgeLightingConfig.MIN_NOTCH_RADIUS,
                EdgeLightingConfig.MAX_NOTCH_RADIUS
            )
        }
    }

    suspend fun saveNotchRadiusBottom(value: Float) {
        dataStore.edit { prefs ->
            prefs[KEY_NOTCH_RADIUS_BOTTOM] = value.coerceIn(
                EdgeLightingConfig.MIN_NOTCH_RADIUS,
                EdgeLightingConfig.MAX_NOTCH_RADIUS
            )
        }
    }

    // === Border Style ===

    suspend fun saveBorderStyleCategory(category: String) {
        dataStore.edit { prefs ->
            prefs[KEY_BORDER_STYLE_CATEGORY] = category
        }
    }

    suspend fun saveBorderStyleId(id: Int) {
        dataStore.edit { prefs ->
            prefs[KEY_BORDER_STYLE_ID] = id
        }
    }

    // === Background ===

    suspend fun saveBackgroundId(id: Int) {
        dataStore.edit { prefs ->
            prefs[KEY_BACKGROUND_ID] = id
            if (id != EdgeLightingConfig.BACKGROUND_CUSTOM_ID) {
                prefs[KEY_BACKGROUND_URI] = ""
            }
        }
    }

    suspend fun saveCustomBackground(uri: String) {
        dataStore.edit { prefs ->
            prefs[KEY_BACKGROUND_ID] = EdgeLightingConfig.BACKGROUND_CUSTOM_ID
            prefs[KEY_BACKGROUND_URI] = uri
        }
    }

    // === Feature Toggles ===

    suspend fun setAllAppsEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_IS_ALL_APPS_ENABLED] = enabled
            if (enabled) {
                prefs[KEY_IS_CALLER_ID_ENABLED] = false
                prefs[KEY_IS_HOME_SCREEN_ENABLED] = false
            }
        }
    }

    suspend fun setCallerIdEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_IS_CALLER_ID_ENABLED] = enabled
            if (enabled) {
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
