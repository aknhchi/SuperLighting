package com.example.superlighting.ui.home

sealed interface HomeUiEvent {
    data class SyncServiceState(val shouldRun: Boolean) : HomeUiEvent
    data object OpenPreviewEdge : HomeUiEvent
    data object OpenPreviewEdgeWallpaper : HomeUiEvent
    data object ShowLoading : HomeUiEvent
    data object DismissLoading : HomeUiEvent
    data class NavigateToPreviewWallpaper(
        val wallpaperId: Int,
        val wallpaperSource: String,
        val wallpaperThumb: String,
        val wallpaperType: Int
    ) : HomeUiEvent
}
