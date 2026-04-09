package com.example.superlighting.data.local

import com.example.superlighting.domain.model.BackgroundItem

/**
 * Hardcoded background items — placeholder cho Customize screen.
 * Item id = -1 là "Default Black" (không có ảnh nền).
 * Sử dụng Android built-in drawables làm placeholder.
 */
object BackgroundData {

    private val backgrounds = listOf(
        BackgroundItem(id = -1, thumbnailResId = 0, name = "Default"),
        BackgroundItem(id = 0, thumbnailResId = android.R.drawable.ic_menu_gallery, name = "Bg 1"),
        BackgroundItem(id = 1, thumbnailResId = android.R.drawable.ic_menu_gallery, name = "Bg 2"),
        BackgroundItem(id = 2, thumbnailResId = android.R.drawable.ic_menu_gallery, name = "Bg 3"),
        BackgroundItem(id = 3, thumbnailResId = android.R.drawable.ic_menu_gallery, name = "Bg 4"),
        BackgroundItem(id = 4, thumbnailResId = android.R.drawable.ic_menu_gallery, name = "Bg 5"),
        BackgroundItem(id = 5, thumbnailResId = android.R.drawable.ic_menu_gallery, name = "Bg 6")
    )

    fun getAllBackgrounds(): List<BackgroundItem> = backgrounds
}
