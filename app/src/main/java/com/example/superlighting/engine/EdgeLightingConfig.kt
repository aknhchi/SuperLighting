package com.example.superlighting.engine

import android.graphics.Color

/**
 * Domain model cho cấu hình Edge Lighting.
 * Chứa toàn bộ thông số render: màu sắc, độ rộng viền, tốc độ, hướng...
 */
data class EdgeLightingConfig(
    val colorPresetIndex: Int = 0,
    val colors: List<Int> = DEFAULT_COLORS,
    val borderWidth: Float = DEFAULT_BORDER_WIDTH,
    val animationDuration: Long = DEFAULT_ANIMATION_DURATION,
    val cornerRadius: Float = DEFAULT_CORNER_RADIUS,
    val animDirection: AnimDirection = AnimDirection.CLOCKWISE,
    val isAllAppsEnabled: Boolean = false,
    val isCallerIdEnabled: Boolean = false,
    val isNotificationEnabled: Boolean = false,
    val isLockScreenEnabled: Boolean = false
) {
    companion object {
        const val DEFAULT_BORDER_WIDTH = 8f   // dp
        const val DEFAULT_ANIMATION_DURATION = 3000L  // ms per 360° rotation
        const val DEFAULT_CORNER_RADIUS = 40f  // dp

        const val MIN_BORDER_WIDTH = 2f
        const val MAX_BORDER_WIDTH = 20f
        const val MIN_ANIMATION_DURATION = 1000L
        const val MAX_ANIMATION_DURATION = 8000L

        val DEFAULT_COLORS = listOf(
            Color.parseColor("#FF0080"),  // Hồng neon
            Color.parseColor("#8000FF"),  // Tím
            Color.parseColor("#0080FF"),  // Xanh dương
            Color.parseColor("#00FF80")   // Xanh lá neon
        )
    }
}
