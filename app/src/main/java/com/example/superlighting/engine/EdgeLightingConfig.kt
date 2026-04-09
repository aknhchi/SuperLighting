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
    val animationDuration: Long = DEFAULT_ANIMATION_DURATION,
    val cornerRadius: Float = DEFAULT_CORNER_RADIUS,
    val cornerRadiusBottom: Float = DEFAULT_CORNER_RADIUS,
    val animDirection: AnimDirection = AnimDirection.CLOCKWISE,
    // Notch config
    val notchEnabled: Boolean = false,
    val notchType: String = NOTCH_TYPE_FULL,
    val notchWidthTop: Float = DEFAULT_NOTCH_WIDTH,
    val notchWidthBottom: Float = DEFAULT_NOTCH_WIDTH,
    val notchHeight: Float = DEFAULT_NOTCH_HEIGHT,
    val notchRadiusTop: Float = DEFAULT_NOTCH_RADIUS,
    val notchRadiusBottom: Float = DEFAULT_NOTCH_RADIUS,
    // Border style
    val borderStyleCategory: String = "icon",
    val borderStyleId: Int = 0,
    // Background
    val backgroundId: Int = BACKGROUND_NONE_ID,
    val backgroundUri: String = "",
    // Feature toggles
    val isAllAppsEnabled: Boolean = false,
    val isCallerIdEnabled: Boolean = false,
    val isNotificationEnabled: Boolean = false,
    val isHomeScreenEnabled: Boolean = false
) {
    val hasBackground: Boolean
        get() = backgroundId > 0 || (backgroundId == BACKGROUND_CUSTOM_ID && backgroundUri.isNotBlank())

    companion object {
        const val DEFAULT_BORDER_WIDTH = 8f   // dp
        const val DEFAULT_ANIMATION_DURATION = 3000L
        const val DEFAULT_CORNER_RADIUS = 40f  // dp

        const val MIN_BORDER_WIDTH = 2f
        const val MAX_BORDER_WIDTH = 20f
        const val MIN_ANIMATION_DURATION = 1000L
        const val MAX_ANIMATION_DURATION = 8000L
        const val MIN_CORNER_RADIUS = 0f
        const val MAX_CORNER_RADIUS = 80f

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

        // Background constants
        const val BACKGROUND_NONE_ID = -1
        const val BACKGROUND_CUSTOM_ID = -2

        val DEFAULT_COLORS = listOf(
            Color.parseColor("#FF0080"),  // Hồng neon
            Color.parseColor("#8000FF"),  // Tím
            Color.parseColor("#0080FF"),  // Xanh dương
            Color.parseColor("#00FF80")   // Xanh lá neon
        )
    }
}
