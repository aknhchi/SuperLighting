package com.example.superlighting.ui.home.adapter

import com.example.superlighting.ui.home.model.HomePreviewItemUi

class ThemeEdgePreviewAdapter(
    onItemClick: (HomePreviewItemUi) -> Unit
) : BaseHomePreviewAdapter(
    onItemClick = onItemClick,
    showEdgeLighting = true,
    showBorderStyle = true,
    showLiveBadge = false,
    showDimOverlay = false
)
