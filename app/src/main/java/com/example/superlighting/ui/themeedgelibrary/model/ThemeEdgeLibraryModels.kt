package com.example.superlighting.ui.themeedgelibrary.model

import androidx.annotation.DrawableRes

data class ThemeEdgeLibraryItemUi(
    val itemId: Long,
    val presetId: Int,
    val colors: List<Int>,
    val borderStyleId: Int,
    @DrawableRes val borderStyleResId: Int,
    val borderStyleCategory: String
)

data class ThemeEdgeLibraryUiState(
    val isLoading: Boolean = true,
    val items: List<ThemeEdgeLibraryItemUi> = emptyList(),
    val selectedItemId: Long? = null
)
