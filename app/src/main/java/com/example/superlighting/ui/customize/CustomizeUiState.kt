package com.example.superlighting.ui.customize

import com.example.superlighting.domain.model.BackgroundItem
import com.example.superlighting.domain.model.BorderStyleItem
import com.example.superlighting.domain.model.ColorMode
import com.example.superlighting.domain.model.EdgePreset
import com.example.superlighting.engine.EdgeLightingConfig
import com.example.superlighting.data.local.BorderStyleData

data class CustomizeUiState(
    val config: EdgeLightingConfig = EdgeLightingConfig(),
    val colorMode: ColorMode = ColorMode.FOUR_COLOR,
    val presets: List<EdgePreset> = emptyList(),
    val customColors: List<Int> = emptyList(),
    val borderStyleCategories: List<String> = BorderStyleData.getCategories(),
    val selectedBorderStyleCategory: String = "Animal",
    val borderStyleItems: List<BorderStyleItem> = emptyList(),
    val backgroundItems: List<BackgroundItem> = emptyList(),
    val isBackgroundLoading: Boolean = true
)
