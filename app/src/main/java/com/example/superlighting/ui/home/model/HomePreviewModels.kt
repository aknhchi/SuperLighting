package com.example.superlighting.ui.home.model

import androidx.annotation.DrawableRes
import com.example.superlighting.domain.model.BackgroundItem

enum class HomeSectionType {
    THEME_EDGE,
    EDGE_LIGHT_WALLPAPER,
    LIVE_WALLPAPER
}

data class HomePreviewItemUi(
    val itemId: Long,
    val sectionType: HomeSectionType,
    val presetId: Int = 0,
    val presetColors: List<Int>,
    val borderStyleCategory: String = "animal",
    val borderStyleId: Int = 0,
    @DrawableRes val borderStyleResId: Int = 0,
    val background: BackgroundItem? = null,
    val isLive: Boolean = false
) {
    val backgroundThumb: String
        get() = background?.displayThumb.orEmpty()
}

data class HomePreviewSectionsUiState(
    val isLoading: Boolean = true,
    val themeEdgeItems: List<HomePreviewItemUi> = emptyList(),
    val edgeWallpaperItems: List<HomePreviewItemUi> = emptyList(),
    val liveWallpaperItems: List<HomePreviewItemUi> = emptyList()
)
