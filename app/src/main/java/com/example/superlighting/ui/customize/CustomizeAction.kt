package com.example.superlighting.ui.customize

import com.example.superlighting.domain.model.ColorMode
import com.example.superlighting.domain.model.NotchType
import com.example.superlighting.engine.AnimDirection

sealed interface CustomizeAction {
    data class SelectColorMode(val mode: ColorMode) : CustomizeAction
    data class SelectColorPreset(val index: Int) : CustomizeAction
    data class AddCustomColor(val color: Int) : CustomizeAction
    data class RemoveCustomColor(val index: Int) : CustomizeAction

    data class ChangeAnimSpeed(val value: Float) : CustomizeAction
    data class ChangeBorderSize(val value: Float) : CustomizeAction
    data class ChangeEdgeInset(val value: Float) : CustomizeAction
    data class ChangeOuterRadius(val value: Float) : CustomizeAction
    data class ChangeInnerRadius(val value: Float) : CustomizeAction

    data class SelectAnimDirection(val direction: AnimDirection) : CustomizeAction

    data class SelectBorderStyleCategory(val category: String) : CustomizeAction
    data class SelectBorderStyle(val id: Int) : CustomizeAction
    data class ToggleBorderStyle(val enabled: Boolean) : CustomizeAction

    data class ToggleNotch(val enabled: Boolean) : CustomizeAction
    data class SelectNotchType(val type: NotchType) : CustomizeAction
    data class ChangeNotchWidthTop(val value: Float) : CustomizeAction
    data class ChangeNotchWidthBottom(val value: Float) : CustomizeAction
    data class ChangeNotchHeight(val value: Float) : CustomizeAction
    data class ChangeNotchRadiusTop(val value: Float) : CustomizeAction
    data class ChangeNotchRadiusBottom(val value: Float) : CustomizeAction
    // Hole / Infinity actions
    data class SelectHoleShape(val shape: String) : CustomizeAction
    data class ChangeHolePosH(val value: Float) : CustomizeAction
    data class ChangeHolePosV(val value: Float) : CustomizeAction
    data class ChangeHoleRadius(val value: Float) : CustomizeAction
    data class ChangeHoleWidth(val value: Float) : CustomizeAction
    data class ChangeHoleLength(val value: Float) : CustomizeAction
    data class ChangeHoleCorner(val value: Float) : CustomizeAction

    // Infinity actions
    data class SelectInfinityShape(val shape: String) : CustomizeAction
    data class ChangeInfinityWidth(val value: Float) : CustomizeAction
    data class ChangeInfinityHeight(val value: Float) : CustomizeAction
    data class ChangeInfinityRadiusTop(val value: Float) : CustomizeAction
    data class ChangeInfinityRadiusBottom(val value: Float) : CustomizeAction

    data class SelectBackground(val id: Int) : CustomizeAction
    data class ToggleBackgroundEnabled(val enabled: Boolean) : CustomizeAction
    data object OpenGallery : CustomizeAction
    data object OpenBackgroundLibrary : CustomizeAction
}
