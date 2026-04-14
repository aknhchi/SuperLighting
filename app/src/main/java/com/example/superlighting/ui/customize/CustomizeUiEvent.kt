package com.example.superlighting.ui.customize

sealed interface CustomizeUiEvent {
    data object OpenGalleryPicker : CustomizeUiEvent
    data object OpenBackgroundLibrary : CustomizeUiEvent
    data class OpenPreview(val hasBackground: Boolean) : CustomizeUiEvent
}
