package com.example.superlighting.ui.preview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.superlighting.domain.model.BackgroundItem
import com.example.superlighting.domain.repository.DeviceWallpaperManager
import com.example.superlighting.domain.repository.EdgeConfigRepository
import com.example.superlighting.domain.repository.WallpaperTarget
import com.example.superlighting.engine.EdgeLightingConfig
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PreviewEdgeUiState(
    val config: EdgeLightingConfig = EdgeLightingConfig(),
    val selectedBackgroundSource: String = "",
    val modeSelection: PreviewModeSelection = PreviewModeSelection(
        enabled = false,
        overApps = false,
        callerId = false,
        notify = false,
        homeScreen = false
    ),
    val isApplying: Boolean = false
)

sealed interface PreviewEdgeUiEvent {
    data class SyncServiceState(val shouldRun: Boolean) : PreviewEdgeUiEvent
    data class ApplyCompleted(val wallpaperApplied: Boolean) : PreviewEdgeUiEvent
    data object WallpaperApplyFailed : PreviewEdgeUiEvent
}

@HiltViewModel
class PreviewEdgeViewModel @Inject constructor(
    private val repository: EdgeConfigRepository,
    private val wallpaperManager: DeviceWallpaperManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(PreviewEdgeUiState())
    val uiState: StateFlow<PreviewEdgeUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<PreviewEdgeUiEvent>()
    val events: SharedFlow<PreviewEdgeUiEvent> = _events.asSharedFlow()

    private var modeSelectionDirty = false

    init {
        observePreviewData()
        viewModelScope.launch {
            repository.syncBackgrounds()
        }
    }

    fun onModeSelectionChanged(selection: PreviewModeSelection) {
        modeSelectionDirty = true
        _uiState.update { state ->
            state.copy(modeSelection = selection.normalized())
        }
    }

    fun apply(
        wallpaperTarget: WallpaperTarget?,
        selectionOverride: PreviewModeSelection? = null
    ) {
        val currentState = _uiState.value
        if (currentState.isApplying) return

        viewModelScope.launch {
            _uiState.update { it.copy(isApplying = true) }
            try {
                val normalizedSelection = (selectionOverride ?: currentState.modeSelection).normalized()
                _uiState.update { state -> state.copy(modeSelection = normalizedSelection) }
                applyModeSelection(normalizedSelection)

                val shouldRunService = normalizedSelection.enabled && normalizedSelection.hasAnyMode
                _events.emit(PreviewEdgeUiEvent.SyncServiceState(shouldRunService))

                val shouldApplyWallpaper = currentState.config.hasBackground
                if (!shouldApplyWallpaper) {
                    _events.emit(PreviewEdgeUiEvent.ApplyCompleted(wallpaperApplied = false))
                    return@launch
                }

                val source = currentState.selectedBackgroundSource
                val target = wallpaperTarget

                val success = if (source.isBlank() || target == null) {
                    false
                } else {
                    wallpaperManager.setWallpaper(source, target)
                }

                if (success) {
                    _events.emit(PreviewEdgeUiEvent.ApplyCompleted(wallpaperApplied = true))
                } else {
                    _events.emit(PreviewEdgeUiEvent.WallpaperApplyFailed)
                }
            } finally {
                _uiState.update { it.copy(isApplying = false) }
                modeSelectionDirty = false
            }
        }
    }

    private fun observePreviewData() {
        viewModelScope.launch {
            combine(
                repository.getEdgeConfig(),
                repository.getBackgrounds()
            ) { config, backgrounds ->
                config to resolveBackgroundSource(config, backgrounds)
            }.collect { (config, source) ->
                _uiState.update { state ->
                    val nextSelection = if (modeSelectionDirty) {
                        state.modeSelection
                    } else {
                        PreviewModeSelection.fromConfig(config)
                    }

                    state.copy(
                        config = config,
                        selectedBackgroundSource = source,
                        modeSelection = nextSelection.normalized()
                    )
                }
            }
        }
    }

    private fun resolveBackgroundSource(
        config: EdgeLightingConfig,
        backgrounds: List<BackgroundItem>
    ): String {
        if (config.backgroundId == EdgeLightingConfig.BACKGROUND_CUSTOM_ID) {
            return config.backgroundUri
        }

        return backgrounds.firstOrNull { it.id == config.backgroundId }?.imageUrl.orEmpty()
    }

    private suspend fun applyModeSelection(selection: PreviewModeSelection) {
        val normalized = selection.normalized()
        if (!normalized.enabled) {
            repository.setAllAppsEnabled(false)
            repository.setCallerIdEnabled(false)
            repository.setNotificationEnabled(false)
            repository.setHomeScreenEnabled(false)
            return
        }

        if (normalized.overApps) {
            repository.setAllAppsEnabled(true)
            repository.setCallerIdEnabled(false)
            repository.setHomeScreenEnabled(false)
        } else {
            repository.setAllAppsEnabled(false)
            repository.setCallerIdEnabled(normalized.callerId)
            repository.setHomeScreenEnabled(normalized.homeScreen)
        }

        repository.setNotificationEnabled(normalized.notify)
    }
}
