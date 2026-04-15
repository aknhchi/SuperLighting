package com.example.superlighting.ui.edgewallpaperlibrary

sealed interface EdgeWallpaperLibraryUiEvent {
    data object Close : EdgeWallpaperLibraryUiEvent
    data object OpenPreviewEdgeWallpaper : EdgeWallpaperLibraryUiEvent
}
