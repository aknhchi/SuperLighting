package com.example.superlighting.domain.model

import androidx.annotation.DrawableRes

/**
 * Chế độ chọn màu cho Border Color section.
 */
enum class ColorMode {
    ONE_COLOR, TWO_COLOR, THREE_COLOR, FOUR_COLOR, CUSTOM
}

/**
 * Loại notch hiển thị.
 */
enum class NotchType(val key: String) {
    FULL("FULL"),
    NOTCH("NOTCH"),
    HOLE("HOLE"),
    INFINITY("INFINITY");

    companion object {
        fun fromKey(key: String): NotchType =
            entries.firstOrNull { it.key == key } ?: FULL
    }
}

/**
 * Item border style trong grid.
 */
data class BorderStyleItem(
    val id: Int,
    @DrawableRes val iconResId: Int,
    val name: String
)

/**
 * Item background.
 */
data class BackgroundItem(
    val id: Int,
    @DrawableRes val thumbnailResId: Int,
    val name: String
)
