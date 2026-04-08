package com.example.superlighting.data.local

import android.graphics.Color
import com.example.superlighting.domain.model.EdgePreset

/**
 * Hardcoded preset data — 4 bộ màu gradient để test MVP.
 * Sau này có thể mở rộng lên 48 preset và lấy từ server/Room DB.
 */
object EdgePresetData {

    private val presets = listOf(
        EdgePreset(
            id = 0,
            name = "Neon",
            colors = listOf(
                Color.parseColor("#FF0080"),  // Hồng neon
                Color.parseColor("#8000FF"),  // Tím
                Color.parseColor("#0080FF"),  // Xanh dương
                Color.parseColor("#00FF80")   // Xanh lá neon
            )
        ),
        EdgePreset(
            id = 1,
            name = "Fire",
            colors = listOf(
                Color.parseColor("#FF0000"),  // Đỏ
                Color.parseColor("#FF6600"),  // Cam
                Color.parseColor("#FFCC00"),  // Vàng
                Color.parseColor("#FF3300")   // Đỏ cam
            )
        ),
        EdgePreset(
            id = 2,
            name = "Ocean",
            colors = listOf(
                Color.parseColor("#0033FF"),  // Xanh đậm
                Color.parseColor("#00CCFF"),  // Xanh nhạt
                Color.parseColor("#00FFCC"),  // Cyan
                Color.parseColor("#0066FF")   // Xanh biển
            )
        ),
        EdgePreset(
            id = 3,
            name = "Rainbow",
            colors = listOf(
                Color.parseColor("#FF0000"),  // Đỏ
                Color.parseColor("#00FF00"),  // Xanh lá
                Color.parseColor("#0000FF"),  // Xanh dương
                Color.parseColor("#FFFF00")   // Vàng
            )
        )
    )

    fun getAllPresets(): List<EdgePreset> = presets

    fun getPresetColors(index: Int): List<Int> {
        return presets.getOrNull(index)?.colors ?: presets.first().colors
    }

    fun getPreset(index: Int): EdgePreset {
        return presets.getOrNull(index) ?: presets.first()
    }
}
