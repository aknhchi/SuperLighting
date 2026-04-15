package com.example.superlighting.ui.home

sealed interface HomeUiEvent {
    data class SyncServiceState(val shouldRun: Boolean) : HomeUiEvent
    data object OpenPreviewEdge : HomeUiEvent
    data object OpenPreviewEdgeWallpaper : HomeUiEvent
}
