package com.example.superlighting.ui.gallerypicker

sealed interface GalleryPickerUiEvent {
    data object Close : GalleryPickerUiEvent
}
