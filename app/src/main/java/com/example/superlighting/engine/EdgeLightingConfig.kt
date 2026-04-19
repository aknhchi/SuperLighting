package com.example.superlighting.engine

import android.graphics.Color

/**
 * Domain model cho cấu hình Edge Lighting.
 * Chứa toàn bộ thông số render: màu sắc, độ rộng viền, tốc độ, hướng, notch, border style, background.
 */
data class EdgeLightingConfig(
    val colorPresetIndex: Int = 0,
    val colors: List<Int> = DEFAULT_COLORS,
    val borderWidth: Float = DEFAULT_BORDER_WIDTH,
    val edgeInset: Float = DEFAULT_EDGE_INSET,
    val animationDuration: Long = DEFAULT_ANIMATION_DURATION,
    val innerCornerRadius: Float = DEFAULT_INNER_CORNER_RADIUS,
    val outerCornerRadius: Float = DEFAULT_OUTER_CORNER_RADIUS,
    val animDirection: AnimDirection = AnimDirection.CLOCKWISE,
    // Notch config
    val notchEnabled: Boolean = false,
    val notchType: String = NOTCH_TYPE_FULL,
    val notchWidthTop: Float = DEFAULT_NOTCH_WIDTH,
    val notchWidthBottom: Float = DEFAULT_NOTCH_WIDTH,
    val notchHeight: Float = DEFAULT_NOTCH_HEIGHT,
    val notchRadiusTop: Float = DEFAULT_NOTCH_RADIUS,
    val notchRadiusBottom: Float = DEFAULT_NOTCH_RADIUS,
    // Hole / Infinity config
    // Hole config
    val holeShape: String = HOLE_SHAPE_CIRCLE,
    val holePosH: Float = DEFAULT_HOLE_POS,     // 0..1 tỉ lệ ngang
    val holePosV: Float = 0f,                    // 0..1 tỉ lệ dọc (cho Infinity cũ, giờ có thể bỏ hoặc giữ cho tương thích)
    val holeRadius: Float = DEFAULT_HOLE_RADIUS,
    val holeWidth: Float = DEFAULT_HOLE_WIDTH,
    val holeLength: Float = DEFAULT_HOLE_LENGTH,
    val holeCorner: Float = DEFAULT_HOLE_CORNER,
    // Infinity config
    val infinityShape: String = INFINITY_SHAPE_U,
    val infinityWidth: Float = DEFAULT_INFINITY_WIDTH,
    val infinityHeight: Float = DEFAULT_INFINITY_HEIGHT,
    val infinityRadiusTop: Float = DEFAULT_INFINITY_RADIUS_TOP,
    val infinityRadiusBottom: Float = DEFAULT_INFINITY_RADIUS_BOTTOM,
    // Border style
    val borderStyleCategory: String = "animal",
    val borderStyleId: Int = 0,
    val borderStyleDrawableResId: Int = 0,
    // Background
    val backgroundId: Int = BACKGROUND_NONE_ID,
    val backgroundUri: String = "",
    // Feature toggles
    val isAllAppsEnabled: Boolean = false,
    val isCallerIdEnabled: Boolean = false,
    val isNotificationEnabled: Boolean = false,
    val isHomeScreenEnabled: Boolean = false,
    // Display settings
    val notificationSourceMode: String = DEFAULT_NOTIFICATION_SOURCE_MODE,
    val notificationSelectedPackages: List<String> = emptyList(),
    val notificationDisplayDurationSec: Int = DEFAULT_NOTIFICATION_DURATION_SEC,
    val notificationHideContent: Boolean = false,
    val showWhileCharging: Boolean = false,
    val disableBelowBatteryEnabled: Boolean = false,
    val disableBelowBatteryPercent: Int = DEFAULT_BATTERY_THRESHOLD_PERCENT,
    val quietHoursEnabled: Boolean = false,
    val quietHoursStartMinutes: Int = DEFAULT_QUIET_HOURS_START_MINUTES,
    val quietHoursEndMinutes: Int = DEFAULT_QUIET_HOURS_END_MINUTES
) {
    val hasBackground: Boolean
        get() = backgroundId > 0 || (backgroundId == BACKGROUND_CUSTOM_ID && backgroundUri.isNotBlank())

    companion object {
        const val DEFAULT_BORDER_WIDTH = 10f   // dp
        const val DEFAULT_EDGE_INSET = 0f     // dp
        const val DEFAULT_ANIMATION_DURATION = 5000L
        const val DEFAULT_INNER_CORNER_RADIUS = 12f  // dp
        const val DEFAULT_OUTER_CORNER_RADIUS = 40f  // dp

        const val MIN_BORDER_WIDTH = 2f
        const val MAX_BORDER_WIDTH = 30f
        const val MIN_EDGE_INSET = 0f
        const val MAX_EDGE_INSET = 60f
        const val MIN_ANIMATION_DURATION = 500L
        const val MAX_ANIMATION_DURATION = 10000L
        const val MIN_CORNER_RADIUS = 0f
        const val MAX_CORNER_RADIUS = 100f

        // Notch defaults
        const val DEFAULT_NOTCH_WIDTH = 100f
        const val DEFAULT_NOTCH_HEIGHT = 30f
        const val DEFAULT_NOTCH_RADIUS = 10f
        const val MIN_NOTCH_WIDTH = 20f
        const val MAX_NOTCH_WIDTH = 200f
        const val MIN_NOTCH_HEIGHT = 10f
        const val MAX_NOTCH_HEIGHT = 60f
        const val MIN_NOTCH_RADIUS = 0f
        const val MAX_NOTCH_RADIUS = 30f

        // Notch type constants
        const val NOTCH_TYPE_FULL = "FULL"
        const val NOTCH_TYPE_NOTCH = "NOTCH"
        const val NOTCH_TYPE_HOLE = "HOLE"
        const val NOTCH_TYPE_INFINITY = "INFINITY"

        // Hole shape constants
        const val HOLE_SHAPE_CIRCLE = "CIRCLE"
        const val HOLE_SHAPE_ROUND = "ROUND"

        // Hole defaults & ranges
        const val DEFAULT_HOLE_POS = 0.5f
        const val DEFAULT_HOLE_RADIUS = 12f
        const val DEFAULT_HOLE_WIDTH = 30f
        const val DEFAULT_HOLE_LENGTH = 16f
        const val DEFAULT_HOLE_CORNER = 4f
        const val MIN_HOLE_POS = 0f
        const val MAX_HOLE_POS = 1f
        const val MIN_HOLE_RADIUS = 1f
        const val MAX_HOLE_RADIUS = 220f
        const val MIN_HOLE_WIDTH = 2f
        const val MAX_HOLE_WIDTH = 260f
        const val MIN_HOLE_LENGTH = 2f
        const val MAX_HOLE_LENGTH = 420f
        const val MIN_HOLE_CORNER = 0f
        const val MAX_HOLE_CORNER = 160f

        // Infinity shape constants
        const val INFINITY_SHAPE_U = "U"
        const val INFINITY_SHAPE_V = "V"

        // Infinity defaults & ranges
        const val DEFAULT_INFINITY_WIDTH = 100f
        const val DEFAULT_INFINITY_HEIGHT = 40f
        const val DEFAULT_INFINITY_RADIUS_TOP = 10f
        const val DEFAULT_INFINITY_RADIUS_BOTTOM = 5f
        
        const val MIN_INFINITY_WIDTH = 30f // ~2 holes
        const val MAX_INFINITY_WIDTH = 300f // ~full screen width
        const val MIN_INFINITY_HEIGHT = 20f 
        const val MAX_INFINITY_HEIGHT = 100f
        const val MIN_INFINITY_RADIUS_TOP = 0f // square
        const val MAX_INFINITY_RADIUS_TOP = 20f // curve
        const val MIN_INFINITY_RADIUS_BOTTOM = 0f // point (V)
        const val MAX_INFINITY_RADIUS_BOTTOM = 15f // circle

        // Background constants
        const val BACKGROUND_NONE_ID = -1
        const val BACKGROUND_CUSTOM_ID = -2

        // Notification source modes
        const val NOTIFICATION_SOURCE_ALL = "ALL"
        const val NOTIFICATION_SOURCE_SELECTED_APPS = "SELECTED_APPS"
        const val DEFAULT_NOTIFICATION_SOURCE_MODE = NOTIFICATION_SOURCE_ALL

        // Notification duration
        const val MIN_NOTIFICATION_DURATION_SEC = 1
        const val MAX_NOTIFICATION_DURATION_SEC = 10
        const val DEFAULT_NOTIFICATION_DURATION_SEC = 3

        // Battery and quiet hours defaults
        const val MIN_BATTERY_THRESHOLD_PERCENT = 1
        const val MAX_BATTERY_THRESHOLD_PERCENT = 100
        const val DEFAULT_BATTERY_THRESHOLD_PERCENT = 80
        const val DEFAULT_QUIET_HOURS_START_MINUTES = 21 * 60 + 30
        const val DEFAULT_QUIET_HOURS_END_MINUTES = 9 * 60 + 30

        val DEFAULT_COLORS = listOf(
            Color.parseColor("#FF0080"),  // Hồng neon
            Color.parseColor("#8000FF"),  // Tím
            Color.parseColor("#0080FF"),  // Xanh dương
            Color.parseColor("#00FF80")   // Xanh lá neon
        )

        const val COLOR_PRESET_CUSTOM = 1000
    }
}
