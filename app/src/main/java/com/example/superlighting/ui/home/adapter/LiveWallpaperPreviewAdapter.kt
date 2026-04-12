package com.example.superlighting.ui.home.adapter

import com.example.superlighting.ui.home.model.HomePreviewItemUi

class LiveWallpaperPreviewAdapter(
    onItemClick: (HomePreviewItemUi) -> Unit
) : BaseHomePreviewAdapter(
    onItemClick = onItemClick,
    showEdgeLighting = false,
    showBorderStyle = false,
    showLiveBadge = true,
    showDimOverlay = false
)
