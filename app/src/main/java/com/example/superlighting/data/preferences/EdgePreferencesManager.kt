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
import com.example.superlighting.data.local.BorderStyleData
import com.example.superlighting.domain.model.EdgeLightingMode
import com.example.superlighting.domain.model.EdgeLightingModeProfiles
import com.example.superlighting.domain.model.asProfileConfig
import com.example.superlighting.engine.AnimDirection
import com.example.superlighting.engine.EdgeLightingConfig
import com.google.gson.Gson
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
    private val gson = Gson()

    companion object {
        private val KEY_COLOR_PRESET = intPreferencesKey("color_preset_index")
        private val KEY_BORDER_WIDTH = floatPreferencesKey("border_width")
        private val KEY_EDGE_INSET = floatPreferencesKey("edge_inset")
        private val KEY_ANIMATION_DURATION = longPreferencesKey("animation_duration")
        // Keep existing key names for backward compatibility with saved user data.
        private val KEY_INNER_CORNER_RADIUS = floatPreferencesKey("corner_radius")
        private val KEY_OUTER_CORNER_RADIUS = floatPreferencesKey("corner_radius_bottom")
        private val KEY_ANIM_DIRECTION = stringPreferencesKey("anim_direction")
        private val KEY_IS_ALL_APPS_ENABLED = booleanPreferencesKey("is_all_apps_enabled")
        private val KEY_IS_CALLER_ID_ENABLED = booleanPreferencesKey("is_caller_id_enabled")
        private val KEY_IS_NOTIFICATION_ENABLED = booleanPreferencesKey("is_notification_enabled")
        private val KEY_IS_HOME_SCREEN_ENABLED = booleanPreferencesKey("is_home_screen_enabled")
        private val KEY_NOTIFICATION_SOURCE_MODE = stringPreferencesKey("notification_source_mode")
        private val KEY_NOTIFICATION_SELECTED_PACKAGES = stringPreferencesKey("notification_selected_packages")
        private val KEY_NOTIFICATION_DURATION_SEC = intPreferencesKey("notification_duration_sec")
        private val KEY_NOTIFICATION_HIDE_CONTENT = booleanPreferencesKey("notification_hide_content")
        private val KEY_SHOW_WHILE_CHARGING = booleanPreferencesKey("show_while_charging")
        private val KEY_DISABLE_BELOW_BATTERY_ENABLED = booleanPreferencesKey("disable_below_battery_enabled")
        private val KEY_DISABLE_BELOW_BATTERY_PERCENT = intPreferencesKey("disable_below_battery_percent")
        private val KEY_QUIET_HOURS_ENABLED = booleanPreferencesKey("quiet_hours_enabled")
        private val KEY_QUIET_HOURS_START_MINUTES = intPreferencesKey("quiet_hours_start_minutes")
        private val KEY_QUIET_HOURS_END_MINUTES = intPreferencesKey("quiet_hours_end_minutes")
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
        private val KEY_BORDER_STYLE_DRAWABLE_RES = intPreferencesKey("border_style_drawable_res")
        // Hole / Infinity keys
        private val KEY_HOLE_SHAPE = stringPreferencesKey("hole_shape")
        private val KEY_HOLE_POS_H = floatPreferencesKey("hole_pos_h")
        private val KEY_HOLE_POS_V = floatPreferencesKey("hole_pos_v")
        private val KEY_HOLE_RADIUS = floatPreferencesKey("hole_radius")
        private val KEY_HOLE_WIDTH = floatPreferencesKey("hole_width")
        private val KEY_HOLE_LENGTH = floatPreferencesKey("hole_length")
        private val KEY_HOLE_CORNER = floatPreferencesKey("hole_corner")
        // Infinity keys
        private val KEY_INFINITY_SHAPE = stringPreferencesKey("infinity_shape")
        private val KEY_INFINITY_WIDTH = floatPreferencesKey("infinity_width")
        private val KEY_INFINITY_HEIGHT = floatPreferencesKey("infinity_height")
        private val KEY_INFINITY_RADIUS_TOP = floatPreferencesKey("infinity_radius_top")
        private val KEY_INFINITY_RADIUS_BOTTOM = floatPreferencesKey("infinity_radius_bottom")
        // Background key
        private val KEY_BACKGROUND_ID = intPreferencesKey("background_id")
        private val KEY_BACKGROUND_URI = stringPreferencesKey("background_uri")
        // Custom colors
        private val KEY_CUSTOM_COLORS = stringPreferencesKey("custom_colors")
        // Mode profile keys
        private val KEY_PROFILE_ALL_APPS = stringPreferencesKey("profile_all_apps")
        private val KEY_PROFILE_HOME_SCREEN = stringPreferencesKey("profile_home_screen")
        private val KEY_PROFILE_CALLER_ID = stringPreferencesKey("profile_caller_id")
        private val KEY_PROFILE_NOTIFICATION = stringPreferencesKey("profile_notification")
    }

    /**
     * Flow phát ra EdgeLightingConfig mỗi khi user thay đổi bất kỳ setting nào.
     * Service và Fragment đều subscribe flow này để reactive update.
     */
    val edgeConfig: Flow<EdgeLightingConfig> = dataStore.data.map(::buildConfigFromPrefs)

    val modeProfiles: Flow<EdgeLightingModeProfiles> = dataStore.data.map { prefs ->
        val baseProfile = buildConfigFromPrefs(prefs).asProfileConfig()
        EdgeLightingModeProfiles(
            allApps = deserializeProfile(prefs[KEY_PROFILE_ALL_APPS], baseProfile),
            homeScreen = deserializeProfile(prefs[KEY_PROFILE_HOME_SCREEN], baseProfile),
            callerId = deserializeProfile(prefs[KEY_PROFILE_CALLER_ID], baseProfile),
            notification = deserializeProfile(prefs[KEY_PROFILE_NOTIFICATION], baseProfile)
        )
    }

    suspend fun saveColorPreset(index: Int) {
        dataStore.edit { prefs ->
            prefs[KEY_COLOR_PRESET] = index
        }
    }

    suspend fun saveCustomColors(colors: List<Int>) {
        dataStore.edit { prefs ->
            prefs[KEY_CUSTOM_COLORS] = colors.joinToString(",")
            prefs[KEY_COLOR_PRESET] = EdgeLightingConfig.COLOR_PRESET_CUSTOM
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

    suspend fun saveEdgeInset(inset: Float) {
        dataStore.edit { prefs ->
            prefs[KEY_EDGE_INSET] = inset.coerceIn(
                EdgeLightingConfig.MIN_EDGE_INSET,
                EdgeLightingConfig.MAX_EDGE_INSET
            )
        }
    }

    suspend fun saveInnerCornerRadius(radius: Float) {
        dataStore.edit { prefs ->
            prefs[KEY_INNER_CORNER_RADIUS] = radius.coerceIn(
                EdgeLightingConfig.MIN_CORNER_RADIUS,
                EdgeLightingConfig.MAX_CORNER_RADIUS
            )
        }
    }

    suspend fun saveOuterCornerRadius(radius: Float) {
        dataStore.edit { prefs ->
            prefs[KEY_OUTER_CORNER_RADIUS] = radius.coerceIn(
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
        val item = BorderStyleData.findItemById(id)
        dataStore.edit { prefs ->
            prefs[KEY_BORDER_STYLE_ID] = id
            prefs[KEY_BORDER_STYLE_DRAWABLE_RES] = item?.iconResId ?: 0
        }
    }

    // === Hole / Infinity ===

    suspend fun saveHoleShape(shape: String) {
        dataStore.edit { prefs -> prefs[KEY_HOLE_SHAPE] = shape }
    }

    suspend fun saveHolePosH(value: Float) {
        dataStore.edit { prefs ->
            prefs[KEY_HOLE_POS_H] = value.coerceIn(EdgeLightingConfig.MIN_HOLE_POS, EdgeLightingConfig.MAX_HOLE_POS)
        }
    }

    suspend fun saveHolePosV(value: Float) {
        dataStore.edit { prefs ->
            prefs[KEY_HOLE_POS_V] = value.coerceIn(EdgeLightingConfig.MIN_HOLE_POS, EdgeLightingConfig.MAX_HOLE_POS)
        }
    }

    suspend fun saveHoleRadius(value: Float) {
        dataStore.edit { prefs ->
            prefs[KEY_HOLE_RADIUS] = value.coerceIn(EdgeLightingConfig.MIN_HOLE_RADIUS, EdgeLightingConfig.MAX_HOLE_RADIUS)
        }
    }

    suspend fun saveHoleWidth(value: Float) {
        dataStore.edit { prefs ->
            prefs[KEY_HOLE_WIDTH] = value.coerceIn(EdgeLightingConfig.MIN_HOLE_WIDTH, EdgeLightingConfig.MAX_HOLE_WIDTH)
        }
    }

    suspend fun saveHoleLength(value: Float) {
        dataStore.edit { prefs ->
            prefs[KEY_HOLE_LENGTH] = value.coerceIn(EdgeLightingConfig.MIN_HOLE_LENGTH, EdgeLightingConfig.MAX_HOLE_LENGTH)
        }
    }

    suspend fun saveHoleCorner(value: Float) {
        dataStore.edit { prefs ->
            prefs[KEY_HOLE_CORNER] = value.coerceIn(EdgeLightingConfig.MIN_HOLE_CORNER, EdgeLightingConfig.MAX_HOLE_CORNER)
        }
    }

    // === Infinity ===

    suspend fun saveInfinityShape(shape: String) {
        dataStore.edit { prefs -> prefs[KEY_INFINITY_SHAPE] = shape }
    }

    suspend fun saveInfinityWidth(value: Float) {
        dataStore.edit { prefs ->
            prefs[KEY_INFINITY_WIDTH] = value.coerceIn(EdgeLightingConfig.MIN_INFINITY_WIDTH, EdgeLightingConfig.MAX_INFINITY_WIDTH)
        }
    }

    suspend fun saveInfinityHeight(value: Float) {
        dataStore.edit { prefs ->
            prefs[KEY_INFINITY_HEIGHT] = value.coerceIn(EdgeLightingConfig.MIN_INFINITY_HEIGHT, EdgeLightingConfig.MAX_INFINITY_HEIGHT)
        }
    }

    suspend fun saveInfinityRadiusTop(value: Float) {
        dataStore.edit { prefs ->
            prefs[KEY_INFINITY_RADIUS_TOP] = value.coerceIn(EdgeLightingConfig.MIN_INFINITY_RADIUS_TOP, EdgeLightingConfig.MAX_INFINITY_RADIUS_TOP)
        }
    }

    suspend fun saveInfinityRadiusBottom(value: Float) {
        dataStore.edit { prefs ->
            prefs[KEY_INFINITY_RADIUS_BOTTOM] = value.coerceIn(EdgeLightingConfig.MIN_INFINITY_RADIUS_BOTTOM, EdgeLightingConfig.MAX_INFINITY_RADIUS_BOTTOM)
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
                // "All apps" is exclusive with Caller ID and Home screen modes.
                prefs[KEY_IS_CALLER_ID_ENABLED] = false
                prefs[KEY_IS_HOME_SCREEN_ENABLED] = false
            }
        }
    }

    suspend fun setCallerIdEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_IS_CALLER_ID_ENABLED] = enabled
            if (enabled) {
                // Caller ID can coexist with Home screen, but not with "All apps".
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
                // Home screen can coexist with Caller ID, but not with "All apps".
                prefs[KEY_IS_ALL_APPS_ENABLED] = false
            }
        }
    }

    suspend fun saveNotificationSourceMode(mode: String) {
        dataStore.edit { prefs ->
            prefs[KEY_NOTIFICATION_SOURCE_MODE] = when (mode) {
                EdgeLightingConfig.NOTIFICATION_SOURCE_SELECTED_APPS -> {
                    EdgeLightingConfig.NOTIFICATION_SOURCE_SELECTED_APPS
                }
                else -> EdgeLightingConfig.NOTIFICATION_SOURCE_ALL
            }
        }
    }

    suspend fun saveNotificationSelectedPackages(packages: List<String>) {
        dataStore.edit { prefs ->
            prefs[KEY_NOTIFICATION_SELECTED_PACKAGES] = packages
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .distinct()
                .joinToString(",")
        }
    }

    suspend fun saveNotificationDisplayDurationSec(seconds: Int) {
        dataStore.edit { prefs ->
            prefs[KEY_NOTIFICATION_DURATION_SEC] = seconds.coerceIn(
                EdgeLightingConfig.MIN_NOTIFICATION_DURATION_SEC,
                EdgeLightingConfig.MAX_NOTIFICATION_DURATION_SEC
            )
        }
    }

    suspend fun saveNotificationHideContent(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_NOTIFICATION_HIDE_CONTENT] = enabled
        }
    }

    suspend fun saveShowWhileCharging(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_SHOW_WHILE_CHARGING] = enabled
        }
    }

    suspend fun saveDisableBelowBatteryEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_DISABLE_BELOW_BATTERY_ENABLED] = enabled
        }
    }

    suspend fun saveDisableBelowBatteryPercent(percent: Int) {
        dataStore.edit { prefs ->
            prefs[KEY_DISABLE_BELOW_BATTERY_PERCENT] = percent.coerceIn(
                EdgeLightingConfig.MIN_BATTERY_THRESHOLD_PERCENT,
                EdgeLightingConfig.MAX_BATTERY_THRESHOLD_PERCENT
            )
        }
    }

    suspend fun saveQuietHoursEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_QUIET_HOURS_ENABLED] = enabled
        }
    }

    suspend fun saveQuietHoursStartMinutes(minutes: Int) {
        dataStore.edit { prefs ->
            prefs[KEY_QUIET_HOURS_START_MINUTES] = normalizeMinutesOfDay(minutes)
        }
    }

    suspend fun saveQuietHoursEndMinutes(minutes: Int) {
        dataStore.edit { prefs ->
            prefs[KEY_QUIET_HOURS_END_MINUTES] = normalizeMinutesOfDay(minutes)
        }
    }

    suspend fun saveModeProfile(mode: EdgeLightingMode, config: EdgeLightingConfig) {
        dataStore.edit { prefs ->
            prefs[profileKeyForMode(mode)] = gson.toJson(config.asProfileConfig())
        }
    }

    private fun buildConfigFromPrefs(prefs: Preferences): EdgeLightingConfig {
        val presetIndex = prefs[KEY_COLOR_PRESET] ?: 0
        val customColorsString = prefs[KEY_CUSTOM_COLORS] ?: ""
        val customColors = customColorsString.split(",").mapNotNull { it.toIntOrNull() }
        val selectedPackages = prefs[KEY_NOTIFICATION_SELECTED_PACKAGES]
            .orEmpty()
            .split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
        val colors = if (
            presetIndex == EdgeLightingConfig.COLOR_PRESET_CUSTOM &&
            customColors.isNotEmpty()
        ) {
            customColors
        } else {
            EdgePresetData.getPresetColors(presetIndex)
        }
        val directionName = prefs[KEY_ANIM_DIRECTION] ?: AnimDirection.CLOCKWISE.name

        return EdgeLightingConfig(
            colorPresetIndex = presetIndex,
            colors = colors,
            borderWidth = prefs[KEY_BORDER_WIDTH] ?: EdgeLightingConfig.DEFAULT_BORDER_WIDTH,
            edgeInset = prefs[KEY_EDGE_INSET] ?: EdgeLightingConfig.DEFAULT_EDGE_INSET,
            animationDuration = prefs[KEY_ANIMATION_DURATION] ?: EdgeLightingConfig.DEFAULT_ANIMATION_DURATION,
            innerCornerRadius = prefs[KEY_INNER_CORNER_RADIUS] ?: EdgeLightingConfig.DEFAULT_INNER_CORNER_RADIUS,
            outerCornerRadius = prefs[KEY_OUTER_CORNER_RADIUS] ?: EdgeLightingConfig.DEFAULT_OUTER_CORNER_RADIUS,
            animDirection = runCatching { AnimDirection.valueOf(directionName) }
                .getOrDefault(AnimDirection.CLOCKWISE),
            notchEnabled = prefs[KEY_NOTCH_ENABLED] ?: false,
            notchType = prefs[KEY_NOTCH_TYPE] ?: EdgeLightingConfig.NOTCH_TYPE_FULL,
            notchWidthTop = prefs[KEY_NOTCH_WIDTH_TOP] ?: EdgeLightingConfig.DEFAULT_NOTCH_WIDTH,
            notchWidthBottom = prefs[KEY_NOTCH_WIDTH_BOTTOM] ?: EdgeLightingConfig.DEFAULT_NOTCH_WIDTH,
            notchHeight = prefs[KEY_NOTCH_HEIGHT] ?: EdgeLightingConfig.DEFAULT_NOTCH_HEIGHT,
            notchRadiusTop = prefs[KEY_NOTCH_RADIUS_TOP] ?: EdgeLightingConfig.DEFAULT_NOTCH_RADIUS,
            notchRadiusBottom = prefs[KEY_NOTCH_RADIUS_BOTTOM] ?: EdgeLightingConfig.DEFAULT_NOTCH_RADIUS,
            borderStyleCategory = prefs[KEY_BORDER_STYLE_CATEGORY] ?: "animal",
            borderStyleId = prefs[KEY_BORDER_STYLE_ID] ?: 0,
            borderStyleDrawableResId = prefs[KEY_BORDER_STYLE_DRAWABLE_RES] ?: 0,
            holeShape = prefs[KEY_HOLE_SHAPE] ?: EdgeLightingConfig.HOLE_SHAPE_CIRCLE,
            holePosH = prefs[KEY_HOLE_POS_H] ?: EdgeLightingConfig.DEFAULT_HOLE_POS,
            holePosV = prefs[KEY_HOLE_POS_V] ?: 0f,
            holeRadius = prefs[KEY_HOLE_RADIUS] ?: EdgeLightingConfig.DEFAULT_HOLE_RADIUS,
            holeWidth = prefs[KEY_HOLE_WIDTH] ?: EdgeLightingConfig.DEFAULT_HOLE_WIDTH,
            holeLength = prefs[KEY_HOLE_LENGTH] ?: EdgeLightingConfig.DEFAULT_HOLE_LENGTH,
            holeCorner = prefs[KEY_HOLE_CORNER] ?: EdgeLightingConfig.DEFAULT_HOLE_CORNER,
            infinityShape = prefs[KEY_INFINITY_SHAPE] ?: EdgeLightingConfig.INFINITY_SHAPE_U,
            infinityWidth = prefs[KEY_INFINITY_WIDTH] ?: EdgeLightingConfig.DEFAULT_INFINITY_WIDTH,
            infinityHeight = prefs[KEY_INFINITY_HEIGHT] ?: EdgeLightingConfig.DEFAULT_INFINITY_HEIGHT,
            infinityRadiusTop = prefs[KEY_INFINITY_RADIUS_TOP] ?: EdgeLightingConfig.DEFAULT_INFINITY_RADIUS_TOP,
            infinityRadiusBottom = prefs[KEY_INFINITY_RADIUS_BOTTOM] ?: EdgeLightingConfig.DEFAULT_INFINITY_RADIUS_BOTTOM,
            backgroundId = prefs[KEY_BACKGROUND_ID] ?: EdgeLightingConfig.BACKGROUND_NONE_ID,
            backgroundUri = prefs[KEY_BACKGROUND_URI].orEmpty(),
            isAllAppsEnabled = prefs[KEY_IS_ALL_APPS_ENABLED] ?: false,
            isCallerIdEnabled = prefs[KEY_IS_CALLER_ID_ENABLED] ?: false,
            isNotificationEnabled = prefs[KEY_IS_NOTIFICATION_ENABLED] ?: false,
            isHomeScreenEnabled = prefs[KEY_IS_HOME_SCREEN_ENABLED] ?: false,
            notificationSourceMode = when (prefs[KEY_NOTIFICATION_SOURCE_MODE]) {
                EdgeLightingConfig.NOTIFICATION_SOURCE_SELECTED_APPS -> {
                    EdgeLightingConfig.NOTIFICATION_SOURCE_SELECTED_APPS
                }
                else -> EdgeLightingConfig.NOTIFICATION_SOURCE_ALL
            },
            notificationSelectedPackages = selectedPackages,
            notificationDisplayDurationSec = (prefs[KEY_NOTIFICATION_DURATION_SEC]
                ?: EdgeLightingConfig.DEFAULT_NOTIFICATION_DURATION_SEC).coerceIn(
                EdgeLightingConfig.MIN_NOTIFICATION_DURATION_SEC,
                EdgeLightingConfig.MAX_NOTIFICATION_DURATION_SEC
            ),
            notificationHideContent = prefs[KEY_NOTIFICATION_HIDE_CONTENT] ?: false,
            showWhileCharging = prefs[KEY_SHOW_WHILE_CHARGING] ?: false,
            disableBelowBatteryEnabled = prefs[KEY_DISABLE_BELOW_BATTERY_ENABLED] ?: false,
            disableBelowBatteryPercent = (prefs[KEY_DISABLE_BELOW_BATTERY_PERCENT]
                ?: EdgeLightingConfig.DEFAULT_BATTERY_THRESHOLD_PERCENT).coerceIn(
                EdgeLightingConfig.MIN_BATTERY_THRESHOLD_PERCENT,
                EdgeLightingConfig.MAX_BATTERY_THRESHOLD_PERCENT
            ),
            quietHoursEnabled = prefs[KEY_QUIET_HOURS_ENABLED] ?: false,
            quietHoursStartMinutes = normalizeMinutesOfDay(
                prefs[KEY_QUIET_HOURS_START_MINUTES]
                    ?: EdgeLightingConfig.DEFAULT_QUIET_HOURS_START_MINUTES
            ),
            quietHoursEndMinutes = normalizeMinutesOfDay(
                prefs[KEY_QUIET_HOURS_END_MINUTES]
                    ?: EdgeLightingConfig.DEFAULT_QUIET_HOURS_END_MINUTES
            )
        )
    }

    private fun normalizeMinutesOfDay(minutes: Int): Int {
        val oneDay = 24 * 60
        return ((minutes % oneDay) + oneDay) % oneDay
    }

    private fun deserializeProfile(raw: String?, fallback: EdgeLightingConfig): EdgeLightingConfig {
        if (raw.isNullOrBlank()) return fallback
        return runCatching {
            gson.fromJson(raw, EdgeLightingConfig::class.java) ?: fallback
        }.getOrDefault(fallback).asProfileConfig()
    }

    private fun profileKeyForMode(mode: EdgeLightingMode): Preferences.Key<String> {
        return when (mode) {
            EdgeLightingMode.ALL_APPS -> KEY_PROFILE_ALL_APPS
            EdgeLightingMode.HOME_SCREEN -> KEY_PROFILE_HOME_SCREEN
            EdgeLightingMode.CALLER_ID -> KEY_PROFILE_CALLER_ID
            EdgeLightingMode.NOTIFICATION -> KEY_PROFILE_NOTIFICATION
        }
    }
}
