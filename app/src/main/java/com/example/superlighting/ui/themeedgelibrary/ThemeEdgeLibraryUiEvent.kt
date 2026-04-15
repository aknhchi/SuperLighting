package com.example.superlighting.ui.themeedgelibrary

sealed interface ThemeEdgeLibraryUiEvent {
    data object Close : ThemeEdgeLibraryUiEvent
    data object OpenPreviewEdge : ThemeEdgeLibraryUiEvent
}
