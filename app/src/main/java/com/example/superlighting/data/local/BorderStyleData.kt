package com.example.superlighting.data.local

import com.example.superlighting.domain.model.BorderStyleItem

/**
 * Hardcoded border style items — placeholder dữ liệu cho Customize screen.
 * Sử dụng Android built-in drawables làm placeholder.
 */
object BorderStyleData {

    private val categories = mapOf(
        "icon" to generatePlaceholderItems("Icon", 18),
        "animal" to generatePlaceholderItems("Animal", 18),
        "text" to generatePlaceholderItems("Text", 12),
        "trending" to generatePlaceholderItems("Trending", 15)
    )

    fun getCategories(): List<String> = listOf("Icon", "Animal", "Text", "Trending")

    fun getItemsByCategory(category: String): List<BorderStyleItem> {
        return categories[category.lowercase()] ?: emptyList()
    }

    private fun generatePlaceholderItems(prefix: String, count: Int): List<BorderStyleItem> {
        return (0 until count).map { index ->
            BorderStyleItem(
                id = index,
                iconResId = android.R.drawable.ic_menu_gallery,
                name = "$prefix ${index + 1}"
            )
        }
    }
}
