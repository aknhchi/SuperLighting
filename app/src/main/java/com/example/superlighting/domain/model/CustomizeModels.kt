package com.example.superlighting.domain.model

import androidx.annotation.DrawableRes

enum class ColorMode {
    ONE_COLOR,
    TWO_COLOR,
    THREE_COLOR,
    FOUR_COLOR,
    CUSTOM
}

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

data class BorderStyleItem(
    val id: Int,
    @DrawableRes val iconResId: Int,
    val name: String
)

enum class BackgroundItemType {
    GALLERY,
    REMOTE,
    MORE
}

data class BackgroundItem(
    val id: Int,
    val name: String,
    @DrawableRes val thumbnailResId: Int = 0,
    val thumbnailUrl: String = "",
    val imageUrl: String = "",
    val categoryId: Int = -1,
    val remoteType: Int = 1,
    val views: Int = 0,
    val priority: Int = 0,
    val itemType: BackgroundItemType = BackgroundItemType.REMOTE,
    val badgeText: String = ""
) {
    val displayThumb: String
        get() = thumbnailUrl.ifBlank { imageUrl }
}
