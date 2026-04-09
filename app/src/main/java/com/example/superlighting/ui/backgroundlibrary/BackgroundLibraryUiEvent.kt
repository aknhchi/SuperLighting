package com.example.superlighting.ui.backgroundlibrary

sealed interface BackgroundLibraryUiEvent {
    data object Close : BackgroundLibraryUiEvent
}
