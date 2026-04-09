package com.example.superlighting.data.local

import android.graphics.Color
import com.example.superlighting.domain.model.EdgePreset

/**
 * Hardcoded preset data — 12 bộ màu gradient theo Figma design.
 * Sau này có thể mở rộng và lấy từ server/Room DB.
 */
object EdgePresetData {

    private val presets = listOf(
        EdgePreset(
            id = 0,
            name = "Neon",
            colors = listOf(
                Color.parseColor("#FF0000"),
                Color.parseColor("#FF0099"),
                Color.parseColor("#FF9900"),
                Color.parseColor("#00FFB3")
            )
        ),
        EdgePreset(
            id = 1,
            name = "Purple Mix",
            colors = listOf(
                Color.parseColor("#CCFF00"),
                Color.parseColor("#3300FF"),
                Color.parseColor("#FF00E6")
            )
        ),
        EdgePreset(
            id = 2,
            name = "Duo",
            colors = listOf(
                Color.parseColor("#FF0099"),
                Color.parseColor("#00FFB3")
            )
        ),
        EdgePreset(
            id = 3,
            name = "Orange",
            colors = listOf(
                Color.parseColor("#FF9900"),
                Color.parseColor("#FFD700")
            )
        ),
        EdgePreset(
            id = 4,
            name = "Fire",
            colors = listOf(
                Color.parseColor("#FF0000"),
                Color.parseColor("#FF0099"),
                Color.parseColor("#FF9900"),
                Color.parseColor("#00FFB3")
            )
        ),
        EdgePreset(
            id = 5,
            name = "Cool",
            colors = listOf(
                Color.parseColor("#FF0000"),
                Color.parseColor("#FF0099"),
                Color.parseColor("#FF9900"),
                Color.parseColor("#00FFB3")
            )
        ),
        EdgePreset(
            id = 6,
            name = "Candy",
            colors = listOf(
                Color.parseColor("#FF0000"),
                Color.parseColor("#FF0099"),
                Color.parseColor("#FF9900"),
                Color.parseColor("#00FFB3")
            )
        ),
        EdgePreset(
            id = 7,
            name = "Ocean",
            colors = listOf(
                Color.parseColor("#0033FF"),
                Color.parseColor("#00CCFF"),
                Color.parseColor("#00FFCC"),
                Color.parseColor("#0066FF")
            )
        ),
        EdgePreset(
            id = 8,
            name = "Rainbow",
            colors = listOf(
                Color.parseColor("#FF0000"),
                Color.parseColor("#00FF00"),
                Color.parseColor("#0000FF"),
                Color.parseColor("#FFFF00")
            )
        ),
        EdgePreset(
            id = 9,
            name = "Sunset",
            colors = listOf(
                Color.parseColor("#FF6B00"),
                Color.parseColor("#FF0066"),
                Color.parseColor("#FF9900"),
                Color.parseColor("#FFD700")
            )
        ),
        EdgePreset(
            id = 10,
            name = "Galaxy",
            colors = listOf(
                Color.parseColor("#6600FF"),
                Color.parseColor("#FF0066"),
                Color.parseColor("#0066FF"),
                Color.parseColor("#9933FF")
            )
        ),
        EdgePreset(
            id = 11,
            name = "Aurora",
            colors = listOf(
                Color.parseColor("#00FF66"),
                Color.parseColor("#0066FF"),
                Color.parseColor("#FF00FF"),
                Color.parseColor("#00FFFF")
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
