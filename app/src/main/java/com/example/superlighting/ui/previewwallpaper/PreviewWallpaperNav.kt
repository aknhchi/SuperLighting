package com.example.superlighting.ui.previewwallpaper

import android.os.Bundle
import com.example.superlighting.ui.wallpaper.model.WallpaperTabType

object PreviewWallpaperNav {
    const val ARG_WALLPAPER_ID = "wallpaper_id"
    const val ARG_WALLPAPER_SOURCE = "wallpaper_source"
    const val ARG_WALLPAPER_THUMB = "wallpaper_thumb"
    const val ARG_WALLPAPER_TYPE = "wallpaper_type"

    fun bundle(
        wallpaperId: Int,
        wallpaperSource: String,
        wallpaperThumb: String,
        wallpaperType: Int
    ): Bundle {
        return Bundle().apply {
            putInt(ARG_WALLPAPER_ID, wallpaperId)
            putString(ARG_WALLPAPER_SOURCE, wallpaperSource)
            putString(ARG_WALLPAPER_THUMB, wallpaperThumb)
            putInt(ARG_WALLPAPER_TYPE, wallpaperType)
        }
    }

    fun resolveType(type: Int): Int {
        return when (type) {
            WallpaperTabType.LIVE -> WallpaperTabType.LIVE
            else -> WallpaperTabType.IMAGE
        }
    }
}
