package com.example.superlighting.ui.preview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.superlighting.domain.model.EdgeLightingMode
import com.example.superlighting.domain.model.asProfileConfig
import com.example.superlighting.ui.preview.model.PreviewModeSelection
import com.example.superlighting.domain.repository.EdgeConfigRepository
import com.example.superlighting.engine.EdgeLightingConfig
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PreviewEdgeUiState(
    val config: EdgeLightingConfig = EdgeLightingConfig(),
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
    data object ApplyCompleted : PreviewEdgeUiEvent
}

@HiltViewModel
class PreviewEdgeViewModel @Inject constructor(
    private val repository: EdgeConfigRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(PreviewEdgeUiState())
    val uiState: StateFlow<PreviewEdgeUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<PreviewEdgeUiEvent>()
    val events: SharedFlow<PreviewEdgeUiEvent> = _events.asSharedFlow()

    private var modeSelectionDirty = false

    init {
        observePreviewData()
    }

    fun onModeSelectionChanged(selection: PreviewModeSelection) {
        modeSelectionDirty = true
        _uiState.update { state ->
            state.copy(modeSelection = selection.normalized())
        }
    }

    fun apply(selectionOverride: PreviewModeSelection? = null) {
        val currentState = _uiState.value
        if (currentState.isApplying) return

        viewModelScope.launch {
            _uiState.update { it.copy(isApplying = true) }
            try {
                val normalizedSelection = (selectionOverride ?: currentState.modeSelection).normalized()
                _uiState.update { state -> state.copy(modeSelection = normalizedSelection) }
                applyModeSelection(normalizedSelection)

                val currentConfig = _uiState.value.config
                val shouldRunService =
                    currentConfig.isAllAppsEnabled ||
                        currentConfig.isCallerIdEnabled ||
                        currentConfig.isNotificationEnabled ||
                        currentConfig.isHomeScreenEnabled ||
                        normalizedSelection.overApps ||
                        normalizedSelection.callerId ||
                        normalizedSelection.notify ||
                        normalizedSelection.homeScreen
                _events.emit(PreviewEdgeUiEvent.SyncServiceState(shouldRunService))
                _events.emit(PreviewEdgeUiEvent.ApplyCompleted)
            } finally {
                _uiState.update { it.copy(isApplying = false) }
                modeSelectionDirty = false
            }
        }
    }

    private fun observePreviewData() {
        viewModelScope.launch {
            repository.getEdgeConfig().collect { config ->
                _uiState.update { state ->
                    val nextSelection = if (modeSelectionDirty) {
                        state.modeSelection
                    } else {
                        PreviewModeSelection.fromConfig(config)
                    }

                    state.copy(
                        config = config,
                        modeSelection = nextSelection.normalized()
                    )
                }
            }
        }
    }

    private suspend fun applyModeSelection(selection: PreviewModeSelection) {
        val normalized = selection.normalized()
        if (!normalized.hasAnyMode) {
            return
        }

        val profileConfig = _uiState.value.config.asProfileConfig()
        if (normalized.overApps) {
            repository.saveModeProfile(EdgeLightingMode.ALL_APPS, profileConfig)
            repository.setAllAppsEnabled(true)
        }
        if (normalized.callerId) {
            repository.saveModeProfile(EdgeLightingMode.CALLER_ID, profileConfig)
            repository.setCallerIdEnabled(true)
        }
        if (normalized.homeScreen) {
            repository.saveModeProfile(EdgeLightingMode.HOME_SCREEN, profileConfig)
            repository.setHomeScreenEnabled(true)
        }
        if (normalized.notify) {
            repository.saveModeProfile(EdgeLightingMode.NOTIFICATION, profileConfig)
            repository.setNotificationEnabled(true)
        }
    }
}
