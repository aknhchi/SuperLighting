package com.example.superlighting.ui.customize.adapter

import com.example.superlighting.ui.customize.CustomizeUiState

internal data class SectionUpdate(
    val position: Int,
    val payload: Any? = null
)

internal object CustomizeSectionChangeDetector {
    const val PAYLOAD_SLIDER = "SLIDER"

    fun detect(oldState: CustomizeUiState, newState: CustomizeUiState): List<SectionUpdate> {
        val updates = mutableListOf<SectionUpdate>()

        val oldConfig = oldState.config
        val newConfig = newState.config

        if (oldConfig.colorPresetIndex != newConfig.colorPresetIndex ||
            oldState.colorMode != newState.colorMode ||
            oldState.presets !== newState.presets
        ) {
            updates += SectionUpdate(position = 0)
        }

        if (oldConfig.borderWidth != newConfig.borderWidth ||
            oldConfig.edgeInset != newConfig.edgeInset ||
            oldConfig.innerCornerRadius != newConfig.innerCornerRadius ||
            oldConfig.outerCornerRadius != newConfig.outerCornerRadius ||
            oldConfig.animationDuration != newConfig.animationDuration
        ) {
            updates += SectionUpdate(position = 1, payload = PAYLOAD_SLIDER)
        }

        if (oldConfig.animDirection != newConfig.animDirection) {
            updates += SectionUpdate(position = 2)
        }

        if (oldState.selectedBorderStyleCategory != newState.selectedBorderStyleCategory ||
            oldState.borderStyleItems !== newState.borderStyleItems ||
            oldConfig.borderStyleId != newConfig.borderStyleId ||
            oldConfig.borderStyleDrawableResId != newConfig.borderStyleDrawableResId ||
            oldConfig.borderStyleCategory != newConfig.borderStyleCategory
        ) {
            updates += SectionUpdate(position = 3)
        }

        if (oldConfig.notchEnabled != newConfig.notchEnabled ||
            oldConfig.notchType != newConfig.notchType ||
            oldConfig.notchWidthTop != newConfig.notchWidthTop ||
            oldConfig.notchWidthBottom != newConfig.notchWidthBottom ||
            oldConfig.notchHeight != newConfig.notchHeight ||
            oldConfig.notchRadiusTop != newConfig.notchRadiusTop ||
            oldConfig.notchRadiusBottom != newConfig.notchRadiusBottom ||
            oldConfig.holeShape != newConfig.holeShape ||
            oldConfig.holePosH != newConfig.holePosH ||
            oldConfig.holePosV != newConfig.holePosV ||
            oldConfig.holeRadius != newConfig.holeRadius ||
            oldConfig.holeWidth != newConfig.holeWidth ||
            oldConfig.holeLength != newConfig.holeLength ||
            oldConfig.holeCorner != newConfig.holeCorner ||
            oldConfig.infinityShape != newConfig.infinityShape ||
            oldConfig.infinityWidth != newConfig.infinityWidth ||
            oldConfig.infinityHeight != newConfig.infinityHeight ||
            oldConfig.infinityRadiusTop != newConfig.infinityRadiusTop ||
            oldConfig.infinityRadiusBottom != newConfig.infinityRadiusBottom
        ) {
            updates += SectionUpdate(position = 4)
        }

        if (oldConfig.backgroundId != newConfig.backgroundId ||
            oldConfig.backgroundUri != newConfig.backgroundUri ||
            oldState.backgroundItems !== newState.backgroundItems ||
            oldState.isBackgroundLoading != newState.isBackgroundLoading
        ) {
            updates += SectionUpdate(position = 5)
        }

        return updates
    }
}
